package com.popsta.watchit.data.streaming

import com.popsta.watchit.domain.model.StreamAudio
import com.popsta.watchit.domain.model.VideoServer
import java.util.Locale

/** Which language a server speaks, as far as its source says, and how well that suits the viewer. */
internal object SpokenLanguage {
    /** It says it has the wanted language, or plays the original and that is the wanted language. */
    const val WANTED = 0
    /** Several tracks or a dub that names no language: probably. */
    const val LIKELY = 1
    /** The original voices, or nothing said about them. */
    const val ORIGINAL = 2
    /** Dubbed in some other language. */
    const val OTHER = 3

    /** [wanted] null means the viewer lets each video decide, and then every server fits the same. */
    fun fit(server: VideoServer, wanted: String?, original: String?): Int {
        val language = code(wanted) ?: return WANTED
        val originalCode = code(original)
        val originalIsWanted = originalCode == language
        val spoken = codes(server)
        val originalVoices = server.audio == StreamAudio.SUB || server.audio == StreamAudio.RAW
        return when {
            language in spoken -> WANTED
            spoken.isNotEmpty() -> when {
                server.audio == StreamAudio.MULTI -> LIKELY
                originalVoices || (originalCode != null && originalCode in spoken) -> ORIGINAL
                else -> OTHER
            }
            // A dub of something already in the wanted language is in another one.
            server.audio == StreamAudio.DUB -> if (originalIsWanted) OTHER else LIKELY
            originalIsWanted -> WANTED
            server.audio == StreamAudio.MULTI -> LIKELY
            else -> ORIGINAL
        }
    }

    /** ISO 639-1 codes of the languages [server] says it speaks; empty when it says nothing. */
    fun codes(server: VideoServer): Set<String> =
        (server.languages + listOfNotNull(server.audioLanguage)).mapNotNullTo(LinkedHashSet(), ::code)

    /** The ISO 639-1 code for a name ("English"), a code ("eng", "en-US") or null for anything else. */
    fun code(raw: String?): String? {
        val text = raw?.trim()?.lowercase(Locale.ROOT)?.substringBefore('-')?.takeIf { it.isNotEmpty() } ?: return null
        NAMES[text]?.let { return it }
        return when {
            // TMDB's own code for Cantonese.
            text == "cn" -> "zh"
            text.length == 2 -> text.takeIf { it in ISO }
            text.length == 3 -> ISO.firstOrNull { runCatching { Locale.forLanguageTag(it).isO3Language }.getOrNull() == text }
            else -> null
        }
    }

    /**
     * The audio languages a release name or an add-on's description lists, for example
     * "Dune.2024.1080p.Hindi.5.1-English.5.1.ESub.mkv" or a loudspeaker sign followed by "en".
     * The [title] is left out first, so "The English Patient" says nothing about its audio.
     */
    fun named(text: String, title: String = ""): List<String> {
        val afterSpeaker = SPEAKER.findAll(text).flatMap { words(it.groupValues[1]) }.mapNotNull(::code)
        val spoken = text.lowercase(Locale.ROOT).replace(SUBTITLE_NOTE, " ")
        val titleWords = words(title)
        var tokens = words(spoken)
        if (titleWords.any { it in RELEASE_WORDS }) {
            while (true) {
                val at = tokens.windowed(titleWords.size).indexOf(titleWords)
                if (at < 0) break
                tokens = tokens.take(at) + tokens.drop(at + titleWords.size)
            }
        }
        return (tokens.mapNotNull { RELEASE_WORDS[it] } + afterSpeaker).distinct()
    }

    /** What a release name says about its audio besides naming languages. */
    fun audioIn(text: String): StreamAudio {
        val low = text.lowercase(Locale.ROOT)
        return when {
            MULTI.containsMatchIn(low) -> StreamAudio.MULTI
            DUBBED.containsMatchIn(low) -> StreamAudio.DUB
            else -> StreamAudio.UNKNOWN
        }
    }

    private fun words(text: String) =
        text.lowercase(Locale.ROOT).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }

    private val SPEAKER = Regex("\uD83D\uDD0A\\s*([\\p{L}][\\p{L} ,/+&]*)")
    private val SUBTITLE_NOTE = Regex("\\b(?:eng|english|hindi|hin)[ ._-]*(?:subs?|subtitles?|subbed)\\b")
    private val MULTI = Regex("\\b(?:multi|dual)(?![ ._-]*sub)\\b")
    private val DUBBED = Regex("\\b(?:dublado|dubbed|fandub|dub)\\b")
    private val ISO = Locale.getISOLanguages().filter { it.length == 2 }.toSet()

    private val NAMES = mapOf(
        "english" to "en", "hindi" to "hi", "tamil" to "ta", "telugu" to "te", "malayalam" to "ml",
        "kannada" to "kn", "bengali" to "bn", "punjabi" to "pa", "marathi" to "mr", "urdu" to "ur",
        "korean" to "ko", "japanese" to "ja", "chinese" to "zh", "mandarin" to "zh", "cantonese" to "zh",
        "spanish" to "es", "french" to "fr", "german" to "de", "italian" to "it", "portuguese" to "pt",
        "portugu\u00EAs" to "pt", "russian" to "ru", "arabic" to "ar", "turkish" to "tr", "thai" to "th",
        "indonesian" to "id", "vietnamese" to "vi", "polish" to "pl", "ukrainian" to "uk"
    )

    /** Names, and the abbreviations release names use that are not words of their own. */
    private val RELEASE_WORDS = NAMES + mapOf(
        "eng" to "en", "hin" to "hi", "tam" to "ta", "tel" to "te", "kor" to "ko", "jpn" to "ja", "jap" to "ja", "spa" to "es"
    )
}
