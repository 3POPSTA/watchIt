package com.popsta.watchit.data.streaming

import com.popsta.watchit.domain.model.StreamAudio
import com.popsta.watchit.domain.model.StreamQuality
import com.popsta.watchit.domain.model.VideoServer
import org.junit.Assert.assertEquals
import org.junit.Test

class SpokenLanguageTest {
    @Test
    fun readsLanguagesFromReleaseNames() {
        assertEquals(listOf("hi", "en"), SpokenLanguage.named("Dune-Part.Two.2024.1080p.WEB-DL.Hindi.5.1-English.5.1.ESub.x264.mkv", "Dune: Part Two"))
        assertEquals(listOf("en"), SpokenLanguage.named("\uD83D\uDCBE8Mbps | Breaking Bad S1E1\n1080p | \uD83D\uDD0A en"))
        assertEquals(listOf("hi"), SpokenLanguage.named("Server 2\nAudio: Hindi Eng Subs"))
        assertEquals(emptyList<String>(), SpokenLanguage.named("The.English.Patient.1996.1080p.mkv", "The English Patient"))
        assertEquals(StreamAudio.MULTI, SpokenLanguage.audioIn("Bleach (2004) S01E01 1080p BluRay Multi Audio ESub"))
        assertEquals(StreamAudio.UNKNOWN, SpokenLanguage.audioIn("Bleach S01E01 1080p Multi-Subs"))
    }

    @Test
    fun understandsNamesAndCodes() {
        assertEquals(listOf("en", "en", "en", "ja", null), listOf("English", "eng", "en-US", "jpn", "Multi").map(SpokenLanguage::code))
    }

    @Test
    fun englishComesFirstThenTheOriginalThenOtherDubs() {
        val anime = listOf(
            server("hindi", StreamAudio.UNKNOWN, languages = listOf("hi"), quality = StreamQuality.Q2160),
            server("sub", StreamAudio.SUB, "Japanese", quality = StreamQuality.Q1080),
            server("multi", StreamAudio.MULTI, quality = StreamQuality.Q1080),
            server("dub", StreamAudio.DUB, "English", quality = StreamQuality.Q720)
        )
        assertEquals(listOf("dub", "multi", "sub", "hindi"), ranked(anime, "en", "ja"))
        assertEquals("sub", ranked(anime, "ja", "ja").first())
        // Left to each video, quality decides as before.
        assertEquals("hindi", ranked(anime, null, "ja").first())
    }

    @Test
    fun anUnlabelledStreamOfAnEnglishTitleIsEnglish() {
        val film = listOf(
            server("hindi", StreamAudio.UNKNOWN, languages = listOf("hi"), quality = StreamQuality.Q2160),
            server("labelled", StreamAudio.UNKNOWN, languages = listOf("hi", "en"), quality = StreamQuality.Q720),
            server("plain", StreamAudio.UNKNOWN, quality = StreamQuality.Q1080)
        )
        assertEquals(listOf("plain", "labelled", "hindi"), ranked(film, "en", "en"))
    }

    private fun ranked(servers: List<VideoServer>, wanted: String?, original: String?) = ServerRanker.mergeAndRank(
        existing = emptyList(),
        incoming = servers,
        providerPriorities = emptyMap(),
        preferredServerId = null,
        languageFit = { SpokenLanguage.fit(it, wanted, original) }
    ).map { it.id }

    private fun server(
        id: String,
        audio: StreamAudio,
        audioLanguage: String? = null,
        languages: List<String> = emptyList(),
        quality: StreamQuality
    ) = VideoServer(
        id = id, providerId = "p", providerName = "p", name = id, url = "https://example.com/$id",
        quality = quality, audio = audio, audioLanguage = audioLanguage, languages = languages
    )
}
