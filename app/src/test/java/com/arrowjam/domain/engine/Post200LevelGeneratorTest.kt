package com.arrowjam.domain.engine

import com.arrowjam.domain.difficulty.DifficultyConfig
import com.arrowjam.domain.difficulty.LevelArchetype
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Post200LevelGeneratorTest {

    private val generator = Post200LevelGenerator()
    private val validator = LevelValidator()

    @Test
    fun testEarlyPost200IntroducesCurvesBeforeObstacles() {
        for (id in 201..204) {
            val level = generator.generateLevel(id, "Level $id", "Legend", seed = id * 7919L + 42L)
            assertTrue("Level $id should have no obstacles before 205", level.obstacles.isEmpty())
            assertTrue("Level $id should include curved arrows", level.arrows.any { it.curve != null })

            val metadata = level.metadata
            assertNotNull(metadata)
            assertEquals(LevelArchetype.ROUTING, metadata!!.archetype)
            assertTrue("CurvedArrows" in metadata.enabledMechanics)
            assertFalse("Obstacles" in metadata.enabledMechanics)
        }
    }

    @Test
    fun testPost205ObstaclesStayInsideBorderMarginAndTelemetryMatches() {
        val sampleIds = listOf(205, 212, 240, 280, 320)
        for (id in sampleIds) {
            val level = generator.generateLevel(id, "Level $id", "Mythic", seed = id * 7919L + 42L)
            val validation = validator.validate(level)
            assertTrue("Level $id must validate: ${validation.errorMessage}", validation.isValid)

            assertTrue("Level $id should have obstacles", level.obstacles.isNotEmpty())
            for (obstacle in level.obstacles) {
                for (cell in obstacle.occupiedCells) {
                    assertTrue(
                        "Obstacle cell $cell should respect 1-cell border margin on ${level.width}x${level.height}",
                        cell.row in 1 until level.height - 1 && cell.column in 1 until level.width - 1
                    )
                }
            }

            val metadata = level.metadata!!
            assertEquals(level.arrows.size, metadata.arrowCount)
            assertEquals(level.arrows.count { it.curve != null }, metadata.curvedArrowCount)
            assertEquals(level.obstacles.size, metadata.obstacleCount)
            assertEquals(level.width, metadata.boardWidth)
            assertEquals(level.height, metadata.boardHeight)
            assertEquals(validation.dependencyDepth, metadata.dependencyDepth)
            assertEquals("VALID_SOLVABLE", metadata.validationResult)

            if (level.width >= DifficultyConfig.SCROLLABLE_SIZE_THRESHOLD) {
                assertTrue(metadata.isScrollable)
                assertTrue("ScrollableBoard" in metadata.enabledMechanics)
            }
        }
    }
}
