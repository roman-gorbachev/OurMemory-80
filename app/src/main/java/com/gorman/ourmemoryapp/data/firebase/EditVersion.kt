package com.gorman.ourmemoryapp.data.firebase

internal object EditVersion {
    private const val LIMIT = 9_007_199_254_740_991L

    fun parse(value: Any?): Long {
        if (value == null) return 0L
        require(value is Number)
        val version = value.toLong()
        require(version in 0L until LIMIT && version.toDouble() == value.toDouble())
        return version
    }
}
