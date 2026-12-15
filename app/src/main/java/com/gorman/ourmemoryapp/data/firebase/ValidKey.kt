package com.gorman.ourmemoryapp.data.firebase

fun validKey(value: String): String {
    require(value.isNotBlank() && value.none { it.isISOControl() || it in ".#$[]/" })
    return value
}
