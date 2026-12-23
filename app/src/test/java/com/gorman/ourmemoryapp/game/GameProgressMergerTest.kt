package com.gorman.ourmemoryapp.game

import com.google.gson.Gson
import com.gorman.ourmemoryapp.data.game.model.GameProgressStorageDto
import com.gorman.ourmemoryapp.domain.game.logic.GameProgressMerger
import com.gorman.ourmemoryapp.domain.game.logic.GameRankCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class GameProgressMergerTest {

    private val gson = Gson()

    @Test
    fun matchesSharedTestVectors() {
        val stream = javaClass.classLoader?.getResourceAsStream(VECTORS_RESOURCE)
        assertNotNull(stream)
        val suite = stream!!.bufferedReader().use { gson.fromJson(it, VectorSuite::class.java) }
        for (testCase in suite.cases) {
            val merged = GameProgressMerger.merge(
                testCase.first.toDomainModel(),
                testCase.second.toDomainModel()
            )
            val level = GameRankCalculator.levelForScore(merged.totalScore)
            assertEquals(testCase.name, testCase.expectedTotalScore, merged.totalScore)
            assertEquals(testCase.name, testCase.expectedLevel, level)
        }
    }

    private data class VectorSuite(
        val version: Int = 0,
        val cases: List<VectorCase> = emptyList()
    )

    private data class VectorCase(
        val name: String = "",
        val first: GameProgressStorageDto = GameProgressStorageDto(),
        val second: GameProgressStorageDto = GameProgressStorageDto(),
        val expectedTotalScore: Int = 0,
        val expectedLevel: Int = 1
    )

    companion object {
        private const val VECTORS_RESOURCE = "game/progress_test_vectors.json"
    }
}
