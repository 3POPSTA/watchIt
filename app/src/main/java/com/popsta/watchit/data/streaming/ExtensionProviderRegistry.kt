package com.popsta.watchit.data.streaming

import com.popsta.watchit.data.extensions.BundledExtensionCatalog
import com.popsta.watchit.data.streaming.anime.AnikotoProvider
import com.popsta.watchit.data.streaming.anime.AnimeEpisodeMapper
import com.popsta.watchit.data.streaming.anime.AnimeGGProvider
import com.popsta.watchit.data.streaming.anime.AnimePaheProvider
import com.popsta.watchit.data.streaming.anime.AnimeSiteSpec
import com.popsta.watchit.data.streaming.anime.AnipmBetaProvider
import com.popsta.watchit.data.streaming.anime.AnipmDefaultProvider
import com.popsta.watchit.data.streaming.anime.CloudflareClearance
import com.popsta.watchit.data.streaming.anime.FourAnimoProvider
import com.popsta.watchit.data.streaming.anime.MegaplayExtractor
import com.popsta.watchit.data.streaming.anime.ReAnimeProvider
import com.popsta.watchit.data.streaming.hosters.HosterExtractors
import com.popsta.watchit.data.streaming.providers.SiteSearchProvider
import com.popsta.watchit.data.streaming.providers.SiteSearchSpec
import com.popsta.watchit.data.streaming.providers.StremioAddonProvider
import com.popsta.watchit.data.streaming.providers.VidkingDirectApi
import com.popsta.watchit.data.streaming.providers.VidkingDirectProvider
import com.popsta.watchit.data.streaming.providers.VidkingServerSpec
import com.popsta.watchit.data.streaming.providers.WebEmbedProvider
import com.popsta.watchit.data.streaming.providers.WebEmbedResolver
import com.popsta.watchit.data.streaming.providers.WebEmbedSpec
import com.popsta.watchit.domain.model.ExtensionEngineType
import com.popsta.watchit.domain.model.ExtensionManifest
import com.popsta.watchit.domain.model.MarketplaceExtension
import com.popsta.watchit.domain.model.MediaIdentity
import com.popsta.watchit.domain.model.SourceOrigin
import com.popsta.watchit.domain.model.StreamAudio
import com.popsta.watchit.domain.model.VideoServer
import com.popsta.watchit.domain.repository.ExtensionRepository
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

/** A provider that knows which marketplace extension it came from. */
class ExtensionStreamProvider(
    val extensionKey: String,
    private val delegate: StreamProvider,
    override val priority: Int,
    /** The extension's manifest version; a different one may find different streams. */
    val versionCode: Int = 0,
    /** Stamped on every server this provider finds, so the player can say where it came from. */
    val origin: SourceOrigin? = null,
    /** The language the extension says it is in ("Hindi"), or "Multi". */
    val language: String? = null
) : StreamProvider {
    override val id: String = delegate.id
    override val displayName: String = delegate.displayName
    override val isEnabled: Boolean = delegate.isEnabled
    override val isFallback: Boolean = delegate.isFallback

    override suspend fun resolve(identity: MediaIdentity): Result<List<VideoServer>> {
        // Every installed source passes through here, so this is where a stream URL with a
        // local scheme is refused (see isRemoteMediaUrl).
        val result = delegate.resolve(identity).map { servers -> servers.withRemoteUrlsOnly().map(::withLanguage) }
        val stamp = origin ?: return result
        return result.map { servers -> servers.map { it.copy(origin = stamp) } }
    }

    /** A server that says nothing about its audio speaks the language its source is made for. */
    private fun withLanguage(server: VideoServer): VideoServer {
        val saysNothing = SpokenLanguage.codes(server).isEmpty() &&
            (server.audio == StreamAudio.UNKNOWN || server.audio == StreamAudio.DUB)
        val own = SpokenLanguage.code(language)
        return if (saysNothing && own != null) server.copy(languages = listOf(own)) else server
    }
}

/**
 * Builds runtime stream providers from installed extension manifests.
 *
 * This is the seam that makes the marketplace real: adding a source is a data change in a
 * repository index, not a new `@Provides` in a Dagger module.
 */
@Singleton
class ExtensionProviderRegistry @Inject constructor(
    private val extensionRepository: ExtensionRepository,
    private val vidkingApi: VidkingDirectApi,
    private val webEmbedResolver: WebEmbedResolver,
    private val animeEpisodeMapper: AnimeEpisodeMapper,
    private val megaplayExtractor: MegaplayExtractor,
    private val cloudflareClearance: CloudflareClearance,
    private val hosterExtractors: HosterExtractors,
    @Named("StreamingClient") private val streamingClient: OkHttpClient,
    private val json: Json
) {
    private val cache = ConcurrentHashMap<String, StreamProvider>()

    /**
     * In source order. A provider's priority is its position in that order (the user's ranking
     * first, then the catalog's), which is what ranking and "search in my order" go by.
     */
    fun activeProviders(): List<ExtensionStreamProvider> {
        val repos = extensionRepository.catalog.value.repos.associateBy { it.id }
        return extensionRepository.activeExtensions()
            .mapNotNull { extension ->
                val delegate = delegateFor(extension) ?: return@mapNotNull null
                extension to delegate
            }
            .distinctBy { (_, delegate) -> delegate.id }
            .mapIndexed { position, (extension, delegate) ->
                val repoId = extension.manifest.repoId
                val repo = repos[repoId]
                ExtensionStreamProvider(
                    extensionKey = extension.key,
                    delegate = delegate,
                    priority = position,
                    versionCode = extension.manifest.versionCode,
                    language = extension.manifest.language,
                    origin = SourceOrigin(
                        extensionName = extension.manifest.name,
                        repoName = repo?.name.orEmpty(),
                        isOfficial = repo?.isBuiltIn ?: (repoId == BundledExtensionCatalog.OFFICIAL_REPO_ID)
                    )
                )
            }
    }

    fun recordOutcome(provider: ExtensionStreamProvider, success: Boolean) {
        extensionRepository.recordOutcome(provider.extensionKey, success)
    }

    private fun delegateFor(extension: MarketplaceExtension): StreamProvider? {
        val manifest = extension.manifest
        val engine = manifest.engine
        if (!engine.isRunnable) return null

        val cacheKey = "${manifest.key}@${manifest.versionCode}@${engine.type.key}@${engine.endpoint}" +
            "@${engine.movieUrl}@${engine.tvUrl}"
        cache[cacheKey]?.let { return it }

        val delegate: StreamProvider = when (engine.type) {
            ExtensionEngineType.VIDKING_DIRECT -> VidkingDirectProvider(
                api = vidkingApi,
                spec = VidkingServerSpec(
                    id = manifest.id,
                    name = manifest.name,
                    endpoint = engine.endpoint,
                    priority = engine.priority,
                    language = engine.language,
                    qualityFilter = engine.qualityFilter
                )
            )
            ExtensionEngineType.VIDKING_WEBVIEW -> WebEmbedProvider(
                resolver = webEmbedResolver,
                spec = WebEmbedSpec.VIDKING_FALLBACK
            )
            ExtensionEngineType.WEB_EMBED -> WebEmbedProvider(
                resolver = webEmbedResolver,
                spec = WebEmbedSpec(
                    id = "web-${manifest.id}",
                    name = manifest.name,
                    movieUrl = engine.movieUrl,
                    tvUrl = engine.tvUrl,
                    priority = engine.priority,
                    isFallback = manifest.isFallback
                )
            )
            ExtensionEngineType.SITE_SEARCH -> SiteSearchProvider(
                resolver = webEmbedResolver,
                client = streamingClient,
                spec = SiteSearchSpec(
                    id = "site-${manifest.id}",
                    name = manifest.name,
                    searchUrl = engine.searchUrl.orEmpty(),
                    priority = engine.priority,
                    isFallback = manifest.isFallback
                )
            )
            ExtensionEngineType.ANIKOTO -> AnikotoProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json,
                megaplay = megaplayExtractor,
                hosters = hosterExtractors
            )
            ExtensionEngineType.REANIME -> ReAnimeProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                megaplay = megaplayExtractor
            )
            ExtensionEngineType.ANIMEPAHE -> AnimePaheProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json,
                clearance = cloudflareClearance
            )
            ExtensionEngineType.FOURANIMO -> FourAnimoProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json
            )
            ExtensionEngineType.ANIMEGG -> AnimeGGProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient
            )
            ExtensionEngineType.ANIPM -> AnipmBetaProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json
            )
            ExtensionEngineType.ANIPM_DEFAULT -> AnipmDefaultProvider(
                spec = animeSiteSpec(manifest),
                mapper = animeEpisodeMapper,
                client = streamingClient,
                json = json,
                webEmbed = webEmbedResolver
            )
            ExtensionEngineType.STREMIO -> StremioAddonProvider(
                id = "stremio-${manifest.id}",
                displayName = manifest.name,
                priority = engine.priority,
                isFallback = manifest.isFallback,
                baseUrl = engine.endpoint.removeSuffix("/manifest.json").trimEnd('/'),
                client = streamingClient,
                json = json
            )
            ExtensionEngineType.UNSUPPORTED -> return null
        }

        cache[cacheKey] = delegate
        return delegate
    }

    private fun animeSiteSpec(manifest: ExtensionManifest) = AnimeSiteSpec(
        id = manifest.id,
        name = manifest.name,
        baseUrl = manifest.engine.endpoint,
        priority = manifest.engine.priority
    )
}
