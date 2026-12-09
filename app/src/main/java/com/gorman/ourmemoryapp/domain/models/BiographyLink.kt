package com.gorman.ourmemoryapp.domain.models

data class BiographyLink(
    val field: String = "",
    val text: String = "",
    val start: Int = 0,
    val end: Int = 0,
    val targetId: String = ""
) {
    fun afterEdit(next: String): BiographyLink? {
        val prefix = text.commonPrefixWith(next).length
        val suffix = text.drop(prefix).commonSuffixWith(next.drop(prefix)).length
        val shift = next.length - text.length
        return when {
            end <= prefix -> copy(text = next)
            start >= text.length - suffix -> copy(text = next, start = start + shift, end = end + shift)
            else -> null
        }
    }

    fun validIn(source: String) = text == source && start >= 0 && start < end && end <= source.length
}

data class VeteranEditorial(
    val comment: String = "",
    val links: Map<String, List<BiographyLink>> = emptyMap()
)
