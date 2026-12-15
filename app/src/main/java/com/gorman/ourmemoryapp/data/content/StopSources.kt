package com.gorman.ourmemoryapp.data.content

internal object StopSources {
    fun rebase(original: List<String>, current: List<String>, indices: List<Int?>): List<Int?> {
        val positions = current.withIndex().associate { it.value to it.index }
        check(original.none { it.isBlank() } && original.distinct().size == original.size)
        check(positions.size == current.size && positions.keys == original.toSet())
        return indices.map { source -> source?.let { positions.getValue(original[it]) } }
    }
}
