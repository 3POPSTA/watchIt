package com.popsta.watchit.data.streaming

import com.popsta.watchit.domain.model.MediaIdentity
import com.popsta.watchit.domain.model.VideoServer

interface StreamProvider {
    val id: String
    val displayName: String
    val priority: Int
    val isEnabled: Boolean
    val isFallback: Boolean
        get() = false

    suspend fun resolve(identity: MediaIdentity): Result<List<VideoServer>>
}
