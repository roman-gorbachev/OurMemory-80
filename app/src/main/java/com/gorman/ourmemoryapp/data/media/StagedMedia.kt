package com.gorman.ourmemoryapp.data.media

import com.gorman.ourmemoryapp.domain.repository.MediaRepository

internal class StagedMedia(private val media: MediaRepository) {
    private val uploaded = mutableMapOf<Triple<String, String, Boolean>, String>()

    suspend fun resolve(uri: String, folder: String, audio: Boolean = false): String {
        if (!uri.startsWith("content:") && !uri.startsWith("file:")) return uri
        return uploaded.getOrPut(Triple(folder, uri, audio)) {
            if (audio) media.uploadAudio(uri, folder) else media.uploadPhoto(uri, folder)
        }
    }
}
