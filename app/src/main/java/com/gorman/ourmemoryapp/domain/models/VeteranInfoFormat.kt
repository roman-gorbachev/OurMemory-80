package com.gorman.ourmemoryapp.domain.models

object VeteranInfoFormat {
    fun isMedia(entry: String): Boolean = runCatching {
        val uri = java.net.URI(entry.substringBefore(DESCRIPTION_SEPARATOR).trim())
        uri.scheme?.lowercase() in setOf("http", "https") && !uri.host.isNullOrBlank()
    }.getOrDefault(false)

    const val DESCRIPTION_SEPARATOR = "|"
}
