package com.gorman.ourmemoryapp.ui.tours.models

import com.gorman.ourmemoryapp.domain.models.Tour

data class TourSummaryUi(
    val id: String,
    val title: String,
    val description: String,
    val stopsCount: Int,
    val stopKeys: List<String> = emptyList(),
    val visitedCount: Int = 0
)

fun Tour.toSummaryUi() = TourSummaryUi(
    id = id,
    title = title,
    description = description,
    stopKeys = stopKeys(),
    stopsCount = stops.size
)

fun Tour.stopKeys(): List<String> {
    val counts = mutableMapOf<String, Int>()
    return stops.map { stop ->
        val occurrence = (counts[stop.burialId] ?: 0) + 1
        counts[stop.burialId] = occurrence
        stop.burialId + ":" + occurrence
    }
}
