package com.popsta.watchit.domain.model

data class MediaIdentity(
    val tmdbId: Int,
    val tmdbType: String,
    val imdbId: String? = null,
    val anilistId: Int? = null,
    val malId: Int? = null,
    val title: String,
    val originalTitle: String? = null,
    val season: Int = 1,
    val episode: Int = 1,
    val year: Int? = null,
    /** ISO 639-1 code from TMDB; null where it is not at hand. */
    val originalLanguage: String? = null
) {
    val cacheKey: String
        get() = "$tmdbType:$tmdbId:$season:$episode"
}
