package com.popsta.watchit.data.streaming

import android.content.SharedPreferences
import android.util.Log
import com.popsta.watchit.data.playback.StreamDataGuard
import com.popsta.watchit.data.settings.AppSettingsStore
import com.popsta.watchit.data.settings.PlayerPreferences
import com.popsta.watchit.data.settings.SourceSearchMode
import com.popsta.watchit.domain.model.MediaIdentity
import com.popsta.watchit.domain.model.ServerResolution
import com.popsta.watchit.domain.model.VideoServer
import com.popsta.watchit.domain.repository.StreamingRepository
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request

@Singleton
class StreamingRepositoryImpl @Inject constructor(
    private val providerRegistry: ExtensionProviderRegistry,
    private val idMappingService: IdMappingService,
    @Named("StreamingClient") private val client: OkHttpClient,
    private val preferences: SharedPreferences,
    private val appSettings: AppSettingsStore,
    private val streamCache: ResolvedStreamCache,
    private val dataGuard: StreamDataGuard,
    private val playerPreferences: PlayerPreferences
) : StreamingRepository {
    private val consecutiveFailures = ConcurrentHashMap<String, Int>()

    /** When a provider's breaker last opened; it is retried once [BREAKER_COOLDOWN_MS] has passed. */
    private val breakerOpenedAt = ConcurrentHashMap<String, Long>()

    /**
     * Provider work runs here rather than inside the flow, so a provider stuck in a blocking HTTP
     * call can't hold the flow open past its deadline; it is cancelled when it stops mattering.
     */
    private val providerScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * By default every installed provider runs at once and servers are sent as each one answers,
     * so playback can start on the first. Fallback providers join when direct ones have found
     * nothing, either once all of them are done or after [FALLBACK_HEAD_START_MS], whichever comes
     * first. With [SourceSearchMode.IN_ORDER] providers run one at a time in the user's order and
     * the search stops at the first that finds something ("Find more" then searches the rest).
     *
     * With [preferLastWorking] the source that last played this title ([rememberWorkingSource],
     * kept per movie and per show across its episodes) is asked first, on its own. If it has a
     * stream at the quality cap the search ends there. If its best is below the cap (or of unknown
     * quality) its streams are sent straight away and the search above runs as usual for the rest;
     * with no streams, or no answer within [REMEMBERED_HEAD_START_MS], the search runs as usual too.
     * A title no source has played yet gets the normal search.
     *
     * Sources made for another language are asked last, when nothing else suits or on "Find more".
     * Streams in the wanted audio language ([wantedAudio]) rank first. While others are all there
     * is, they are held back for [LANGUAGE_HEAD_START_MS], so that a quick source in another
     * language does not start playing just before one that suits. Not in the user's own order,
     * where the order decides.
     *
     * That automatic search (and only that one) answers from [ResolvedStreamCache] when the same
     * sources found streams for this episode a few minutes ago.
     */
    override fun resolveServers(
        identity: MediaIdentity,
        includeFallbacks: Boolean,
        preferLastWorking: Boolean
    ): Flow<ServerResolution> = channelFlow {
        val installedProviders = withContext(Dispatchers.IO) { providerRegistry.activeProviders() }
        val providerPriorities = installedProviders.associate { it.id to it.priority }
        val inOrder = appSettings.current.sourceSearchMode == SourceSearchMode.IN_ORDER
        val cacheable = preferLastWorking && !includeFallbacks
        val wantedAudio = wantedAudio(identity)
        val languageFit = { server: VideoServer -> SpokenLanguage.fit(server, wantedAudio, identity.originalLanguage) }
        val sources = sourcesFingerprint(installedProviders, inOrder)
        if (cacheable) {
            streamCache.get(identity, sources)?.let { cached ->
                // Ranked again: the user may have picked a different server since.
                send(
                    cached.copy(
                        servers = ServerRanker.mergeAndRank(
                            existing = emptyList(),
                            incoming = cached.servers,
                            providerPriorities = providerPriorities,
                            preferredServerId = preferences.getString(preferenceKey(identity), null),
                            providerFirst = inOrder,
                            qualityCapHeight = appSettings.current.streamMaxHeight,
                            languageFit = languageFit
                        )
                    )
                )
                return@channelFlow
            }
        }

        suspend fun publish(resolution: ServerResolution) {
            if (cacheable) streamCache.put(identity, sources, resolution)
            send(resolution)
        }

        val installedEnabled = installedProviders.filter { it.isEnabled }
        // Never let the breaker leave nothing to try: then everything gets another go.
        val enabledProviders = installedEnabled.filterNot { isBreakerOpen(it.id) }.ifEmpty { installedEnabled }
        // Not when everything is being searched on purpose ("Find more", failover).
        val remembered = if (preferLastWorking && !includeFallbacks) {
            lastWorkingSourceId(identity)?.let { id -> enabledProviders.firstOrNull { it.id == id } }
        } else {
            null
        }
        val otherProviders = if (remembered == null) {
            enabledProviders
        } else {
            enabledProviders.filterNot { it.id == remembered.id }
        }
        // Sources made for a language nobody asked for go last: they share the few hidden browsers
        // with the web players, and kept those waiting for as long as a search lasts.
        val (foreignProviders, suitableProviders) = otherProviders.partition { provider ->
            val language = SpokenLanguage.code(provider.language)
            language != null && wantedAudio != null && language != SpokenLanguage.code(wantedAudio) &&
                language != SpokenLanguage.code(identity.originalLanguage)
        }
        val directProviders = if (includeFallbacks) {
            suitableProviders
        } else {
            suitableProviders.filterNot(ExtensionStreamProvider::isFallback)
        }
        val fallbackProviders = if (includeFallbacks) {
            emptyList()
        } else {
            suitableProviders.filter(ExtensionStreamProvider::isFallback)
        }
        val firstStageProviders = directProviders.ifEmpty { fallbackProviders }.ifEmpty { foreignProviders }
        val deferredFallbackProviders = fallbackProviders.takeIf { directProviders.isNotEmpty() }.orEmpty()
        // Shown straight away, before the id lookup, so the screen says sources are being searched.
        send(
            ServerResolution(
                totalProviders = when {
                    inOrder -> enabledProviders.size
                    remembered != null -> 1
                    else -> firstStageProviders.size
                }
            )
        )
        if (remembered == null && firstStageProviders.isEmpty()) {
            publish(ServerResolution(isComplete = true))
            return@channelFlow
        }

        // Providers that only know IMDb ids need this; the rest must not wait long on TMDB for it.
        val enrichedIdentity = withTimeoutOrNull(ID_LOOKUP_TIMEOUT_MS) { idMappingService.enrich(identity) } ?: identity
        val preferredServerId = preferences.getString(preferenceKey(identity), null)

        var servers = emptyList<VideoServer>()
        val failedProviders = mutableListOf<String>()

        /** Merges [outcome] in; true when it brought streams. */
        fun absorb(outcome: ResolutionEvent.Outcome): Boolean {
            outcome.result.fold(
                onSuccess = { incoming ->
                    consecutiveFailures.remove(outcome.provider.id)
                    breakerOpenedAt.remove(outcome.provider.id)
                    providerRegistry.recordOutcome(outcome.provider, incoming.isNotEmpty())
                    if (incoming.isEmpty()) {
                        failedProviders += outcome.provider.displayName
                    } else {
                        servers = ServerRanker.mergeAndRank(
                            existing = servers,
                            incoming = incoming,
                            providerPriorities = providerPriorities,
                            preferredServerId = preferredServerId,
                            providerFirst = inOrder,
                            qualityCapHeight = appSettings.current.streamMaxHeight,
                            languageFit = languageFit
                        )
                    }
                },
                onFailure = { error ->
                    Log.w(TAG, "${outcome.provider.displayName} failed: ${error.message}")
                    recordFailure(outcome.provider.id)
                    providerRegistry.recordOutcome(outcome.provider, false)
                    failedProviders += outcome.provider.displayName
                }
            )
            return outcome.result.getOrNull().orEmpty().isNotEmpty()
        }

        // The title's own source is enough on its own only when it reaches the quality cap the
        // player will apply, which on mobile data can be the stricter data-saving one.
        fun rememberedIsEnough(): Boolean =
            ServerRanker.reachesQualityCap(servers, effectiveHeightCap()) && servers.any { languageFit(it) < SpokenLanguage.OTHER }

        if (inOrder && !includeFallbacks) {
            // The user's order exactly, fallbacks included wherever they were placed; only the
            // source that played this title last time jumps the queue. Below the quality cap it
            // does not end the search: the first source in order with streams still does.
            val ordered = listOfNotNull(remembered) + otherProviders
            ordered.forEachIndexed { index, provider ->
                val brought = absorb(runProvider(provider, enrichedIdentity))
                val found = if (provider == remembered) brought && rememberedIsEnough() else brought
                publish(progress(servers, index + 1, ordered.size, failedProviders, isComplete = found || index == ordered.lastIndex))
                if (found) return@channelFlow
            }
            return@channelFlow
        }

        val events = Channel<ResolutionEvent>(Channel.UNLIMITED)
        var pending = 0
        var total = 0
        var fallbacksStarted = false
        var foreignStarted = firstStageProviders === foreignProviders
        var headStart: Job? = null
        var languageWaitOver = wantedAudio == null

        /** Nothing to understand yet: no streams, or only dubs in other languages. */
        fun nothingSuits() = servers.none { languageFit(it) < SpokenLanguage.OTHER }

        /** What to show for now: streams in another language wait for the wanted one for a moment. */
        fun shown(isComplete: Boolean): List<VideoServer> {
            val ready = isComplete || languageWaitOver ||
                servers.any { it.id == preferredServerId || languageFit(it) < SpokenLanguage.ORIGINAL }
            return if (ready) servers else emptyList()
        }

        // False while the remembered source is the only one that has been asked.
        var searchStarted = false

        fun start(providers: List<ExtensionStreamProvider>) {
            pending += providers.size
            total += providers.size
            providers.forEach { provider -> launch { events.send(runProvider(provider, enrichedIdentity)) } }
        }

        fun startFallbacks() {
            if (fallbacksStarted || deferredFallbackProviders.isEmpty()) return
            fallbacksStarted = true
            start(deferredFallbackProviders)
        }

        fun startForeign() {
            if (foreignStarted || foreignProviders.isEmpty()) return
            foreignStarted = true
            start(foreignProviders)
        }

        /** The full search: every direct provider at once, fallbacks after their head start. */
        fun startSearch() {
            searchStarted = true
            start(firstStageProviders)
            if (deferredFallbackProviders.isNotEmpty()) {
                headStart = launch {
                    delay(FALLBACK_HEAD_START_MS)
                    events.send(ResolutionEvent.FallbackDeadline)
                }
            }
        }

        val rememberedDeadline = if (remembered != null) {
            start(listOf(remembered))
            launch {
                delay(REMEMBERED_HEAD_START_MS)
                events.send(ResolutionEvent.RememberedDeadline)
            }
        } else {
            startSearch()
            null
        }

        val languageDeadline = launch {
            delay(LANGUAGE_HEAD_START_MS)
            events.send(ResolutionEvent.LanguageDeadline)
        }

        while (pending > 0) {
            when (val event = events.receive()) {
                // The remembered source is taking its time: stop waiting on it alone.
                ResolutionEvent.RememberedDeadline -> if (!searchStarted) {
                    startSearch()
                    send(progress(shown(false), total - pending, total, failedProviders, isComplete = false))
                }
                ResolutionEvent.LanguageDeadline -> if (!languageWaitOver) {
                    languageWaitOver = true
                    if (servers.isNotEmpty()) send(progress(servers, total - pending, total, failedProviders, isComplete = false))
                }
                ResolutionEvent.FallbackDeadline -> if (nothingSuits()) {
                    startFallbacks()
                    send(progress(shown(false), total - pending, total, failedProviders, isComplete = false))
                }
                is ResolutionEvent.Outcome -> {
                    pending--
                    absorb(event)
                    if (!searchStarted) {
                        // The remembered source answered first. At the quality cap that is the
                        // whole answer (nothing else is pending); otherwise everything else is
                        // asked, and what it found is sent now so playback can start on it.
                        rememberedDeadline?.cancel()
                        if (!rememberedIsEnough()) startSearch()
                    }
                    // Direct providers are all done and found nothing that suits: fallbacks are the last hope.
                    if (pending == 0 && nothingSuits()) startFallbacks()
                    // Then the ones in other languages; "Find more" always gets to them.
                    if (pending == 0 && (includeFallbacks || nothingSuits())) startForeign()
                    publish(progress(shown(pending == 0), total - pending, total, failedProviders, isComplete = pending == 0))
                }
            }
        }
        rememberedDeadline?.cancel()
        headStart?.cancel()
        languageDeadline.cancel()
        events.close()
    }

    /**
     * One provider's answer, or a timeout failure at [PROVIDER_TIMEOUT_MS] even if it is stuck in
     * blocking I/O (coroutine timeouts can't interrupt OkHttp's execute(), but awaiting can stop).
     * When the caller goes away this throws CancellationException, and nothing is recorded:
     * leaving a screen is not the provider's fault.
     */
    private suspend fun runProvider(provider: ExtensionStreamProvider, identity: MediaIdentity): ResolutionEvent.Outcome {
        val work = providerScope.async {
            try {
                provider.resolve(identity)
            } catch (cancelled: CancellationException) {
                // Its own internal timeout, not us cancelling it: that is a failure to report.
                if (!isActive) throw cancelled
                Result.failure(IOException("Timed out", cancelled))
            } catch (error: Throwable) {
                Result.failure(error)
            }
        }
        try {
            val result = try {
                withTimeoutOrNull(PROVIDER_TIMEOUT_MS) { work.await() }
                    ?: Result.failure(IOException("No answer within ${PROVIDER_TIMEOUT_MS / 1000} s"))
            } catch (cancelled: CancellationException) {
                // Rethrows only if the caller is really gone; otherwise every provider must
                // produce an outcome, or the resolution would wait for it forever.
                currentCoroutineContext().ensureActive()
                Result.failure(IOException("Cancelled", cancelled))
            }
            return ResolutionEvent.Outcome(provider, result)
        } finally {
            work.cancel()
        }
    }

    private fun progress(
        servers: List<VideoServer>,
        completed: Int,
        total: Int,
        failedProviders: List<String>,
        isComplete: Boolean
    ) = ServerResolution(
        servers = servers,
        completedProviders = completed,
        totalProviders = total,
        failedProviders = failedProviders.toList(),
        isComplete = isComplete
    )

    private fun recordFailure(providerId: String) {
        val failures = consecutiveFailures.merge(providerId, 1) { old, added -> old + added } ?: 1
        if (failures >= CIRCUIT_BREAKER_THRESHOLD) breakerOpenedAt[providerId] = System.currentTimeMillis()
    }

    /** Skipped after repeated failures, but only for a while: networks and sites recover. */
    private fun isBreakerOpen(providerId: String): Boolean {
        if ((consecutiveFailures[providerId] ?: 0) < CIRCUIT_BREAKER_THRESHOLD) return false
        val openedAt = breakerOpenedAt[providerId] ?: return false
        return System.currentTimeMillis() - openedAt < BREAKER_COOLDOWN_MS
    }

    override suspend fun getServers(identity: MediaIdentity): List<VideoServer> =
        resolveServers(identity).last().servers

    override suspend fun refreshServer(server: VideoServer): Result<VideoServer> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url(server.url)
                .header("Range", "bytes=0-1")
                .apply { server.headers.forEach { (name, value) -> header(name, value) } }
                .build()
            client.newCall(request).execute().use { response ->
                if (response.code != 200 && response.code != 206) {
                    throw IOException("${server.name} returned HTTP ${response.code}")
                }
            }
            server.copy(resolvedAt = System.currentTimeMillis())
        }
    }

    override fun forgetResolvedServers(identity: MediaIdentity) = streamCache.forget(identity)

    override fun clearResolvedServers() = streamCache.clear()

    /** What a cached resolution must match: the same sources, versions, order and search mode. */
    private fun sourcesFingerprint(providers: List<ExtensionStreamProvider>, inOrder: Boolean): String =
        providers.joinToString(separator = "|", postfix = if (inOrder) "#ordered" else "#all") { provider ->
            "${provider.id}@${provider.versionCode}@${provider.priority}@${provider.isEnabled}@${provider.isFallback}"
        }

    override fun rememberServer(identity: MediaIdentity, server: VideoServer) {
        preferences.edit().putString(preferenceKey(identity), server.id).apply()
    }

    override fun getRememberedServerId(identity: MediaIdentity): String? =
        preferences.getString(preferenceKey(identity), null)

    private fun preferenceKey(identity: MediaIdentity): String =
        "last_stream_server:${identity.cacheKey}"

    /**
     * Kept for the [MAX_REMEMBERED_TITLES] titles played most recently; older titles are forgotten
     * and get the normal search again.
     */
    @Synchronized
    override fun rememberWorkingSource(identity: MediaIdentity, server: VideoServer) {
        if (server.providerId.isBlank()) return
        val key = workingSourceKey(identity)
        // Oldest first; this title moves to the end.
        val order = preferences.getString(WORKING_SOURCE_ORDER_KEY, null)
            ?.split('\n')
            ?.filter { it.isNotBlank() && it != key }
            .orEmpty() + key
        val editor = preferences.edit()
            .putString(key, server.providerId)
            .putString(WORKING_SOURCE_ORDER_KEY, order.takeLast(MAX_REMEMBERED_TITLES).joinToString("\n"))
            // The old per-type and app-wide entries are no longer read.
            .remove(LEGACY_WORKING_SOURCE_KEY)
            .remove("$LEGACY_WORKING_SOURCE_KEY:movie")
            .remove("$LEGACY_WORKING_SOURCE_KEY:tv")
        order.dropLast(MAX_REMEMBERED_TITLES).forEach { forgotten -> editor.remove(forgotten) }
        editor.apply()
    }

    /**
     * The tallest rendition the player allows right now: the stricter of the quality cap and, on
     * mobile data, the data-saving cap (as PlaybackSession.heightCap does). 0 means no limit.
     */
    private fun effectiveHeightCap(): Int {
        val settings = appSettings.current
        val metered = if (dataGuard.meteredNow) settings.meteredMaxHeight else 0
        return listOf(settings.streamMaxHeight, metered).filter { it > 0 }.minOrNull() ?: 0
    }

    /** The language picked for this title, else the one in Settings; null lets each video decide. */
    private fun wantedAudio(identity: MediaIdentity): String? {
        val general = playerPreferences.audioLanguage.value ?: return null
        return preferences.getString(titleAudioKey(identity), null) ?: general
    }

    override fun rememberChosenAudio(identity: MediaIdentity, server: VideoServer) {
        val general = playerPreferences.audioLanguage.value ?: return
        val editor = preferences.edit()
        if (SpokenLanguage.fit(server, general, identity.originalLanguage) < SpokenLanguage.ORIGINAL) {
            editor.remove(titleAudioKey(identity))
        } else {
            val language = SpokenLanguage.codes(server).firstOrNull() ?: SpokenLanguage.code(identity.originalLanguage) ?: return
            editor.putString(titleAudioKey(identity), language)
        }
        editor.apply()
    }

    private fun titleAudioKey(identity: MediaIdentity): String =
        "$TITLE_AUDIO_KEY:${identity.tmdbType}:${identity.tmdbId}"

    /** The source that last played this title: the movie, or any episode of the show. */
    private fun lastWorkingSourceId(identity: MediaIdentity): String? =
        preferences.getString(workingSourceKey(identity), null)

    /** Per title, not per episode: a show keeps the source its earlier episodes played from. */
    private fun workingSourceKey(identity: MediaIdentity): String =
        "$WORKING_SOURCE_KEY:${identity.tmdbType}:${identity.tmdbId}"

    private sealed interface ResolutionEvent {
        data class Outcome(val provider: ExtensionStreamProvider, val result: Result<List<VideoServer>>) : ResolutionEvent

        /** Direct providers have had [FALLBACK_HEAD_START_MS] on their own. */
        data object FallbackDeadline : ResolutionEvent
        data object LanguageDeadline : ResolutionEvent

        /** The remembered source has had [REMEMBERED_HEAD_START_MS] on its own. */
        data object RememberedDeadline : ResolutionEvent
    }

    private companion object {
        const val TAG = "StreamingRepository"

        /** Long enough for a WebView source (native hoster pass, then up to 17 s in the WebView). */
        const val PROVIDER_TIMEOUT_MS = 25_000L
        const val ID_LOOKUP_TIMEOUT_MS = 8_000L
        const val FALLBACK_HEAD_START_MS = 3_000L
        const val LANGUAGE_HEAD_START_MS = 4_000L
        const val TITLE_AUDIO_KEY = "title_audio"

        /** How long the source that played last time is waited on before the others start too. */
        const val REMEMBERED_HEAD_START_MS = 10_000L
        const val WORKING_SOURCE_KEY = "title_working_source"
        const val LEGACY_WORKING_SOURCE_KEY = "last_working_source"

        /** The remembered titles' keys, oldest first, one per line. */
        const val WORKING_SOURCE_ORDER_KEY = "title_working_source_order"
        const val MAX_REMEMBERED_TITLES = 100
        const val CIRCUIT_BREAKER_THRESHOLD = 5
        const val BREAKER_COOLDOWN_MS = 2 * 60_000L
    }
}
