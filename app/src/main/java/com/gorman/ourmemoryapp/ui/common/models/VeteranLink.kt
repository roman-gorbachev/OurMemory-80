package com.gorman.ourmemoryapp.ui.common.models

object VeteranLink {
    const val BASE_URL = "https://chatroom-85fb8.web.app/veteran"
    const val PROMO_BASE_URL = "https://ourmemory-promo.web.app/veteran"
    val ACCEPTED_BASE_URLS = listOf(BASE_URL, PROMO_BASE_URL)
    private const val QUERY_START = '?'
    private const val PATH_SEPARATOR = '/'

    fun forId(veteranId: String) = "$BASE_URL$PATH_SEPARATOR$veteranId"

    fun parseVeteranId(rawValue: String): String? {
        val trimmed = rawValue.trim()
        val matchedPrefix = ACCEPTED_BASE_URLS
            .map { "$it$PATH_SEPARATOR" }
            .firstOrNull { trimmed.startsWith(it) }
            ?: return null
        return trimmed
            .removePrefix(matchedPrefix)
            .substringBefore(QUERY_START)
            .trimEnd(PATH_SEPARATOR)
            .takeIf { it.isNotBlank() && PATH_SEPARATOR !in it }
    }
}
