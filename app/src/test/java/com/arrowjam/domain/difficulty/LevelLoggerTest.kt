package com.arrowjam.domain.difficulty

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelLoggerTest {

    @Test
    fun testLevelMetadataDebugLogContainsExpectedFields() {
        val metadata = LevelMetadata(
            seed = 12345L,
            levelId = 260,
            targetDifficulty = 6.3f,
            actualDifficulty = 6.5f,
            archetype = LevelArchetype.NAVIGATION,
            enabledMechanics = setOf("CurvedArrows", "Obstacles", "ScrollableBoard"),
            boardWidth = 15,
            boardHeight = 15,
            arrowCount = 48,
            curvedArrowCount = 9,
            obstacleCount = 4,
            dependencyDepth = 5,
            isScrollable = true,
            validationResult = "VALID_SOLVABLE"
        )

        val report = metadata.toDebugLog()
        assertTrue(report.contains("Level 260 Generation Report"))
        assertTrue(report.contains("Seed: 12345"))
        assertTrue(report.contains("Archetype: Navigation"))
        assertTrue(report.contains("Dimensions: 15x15 (Scrollable: true)"))
        assertTrue(report.contains("Arrows: 48 (Curved: 9)"))
        assertTrue(report.contains("Obstacles: 4"))
        assertTrue(report.contains("Dependency Depth: 5"))
        assertTrue(report.contains("CurvedArrows"))
        assertTrue(report.contains("Validation: VALID_SOLVABLE"))
    }

    @Test
    fun testLevelLoggerStoresLastLoggedMetadataSafelyInJvm() {
        val previous = LevelLogger.lastLoggedMetadata
        try {
            val metadata = LevelMetadata(
                seed = 777L,
                levelId = 201,
                targetDifficulty = 4.6f,
                actualDifficulty = 4.8f,
                archetype = LevelArchetype.ROUTING,
                enabledMechanics = setOf("CurvedArrows"),
                boardWidth = 11,
                boardHeight = 11,
                arrowCount = 32,
                curvedArrowCount = 3,
                obstacleCount = 0,
                dependencyDepth = 4,
                isScrollable = false,
                validationResult = "VALID_SOLVABLE"
            )

            LevelLogger.log(metadata)
            assertEquals(metadata, LevelLogger.lastLoggedMetadata)
        } finally {
            LevelLogger.lastLoggedMetadata = previous
        }
    }
}
