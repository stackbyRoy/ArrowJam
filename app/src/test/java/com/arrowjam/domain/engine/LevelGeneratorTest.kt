package com.arrowjam.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelGeneratorTest {

    private val generator = LevelGenerator()
    private val validator = LevelValidator()

    @Test
    fun testPre200GenerationIsDeterministicAndHasExpectedThresholds() {
        val levelA = generator.generateLevel(
            id = 42,
            name = "Test Board",
            difficulty = "Medium",
            width = 8,
            height = 8,
            targetCount = 18,
            seed = 98765L
        )
        val levelB = generator.generateLevel(
            id = 42,
            name = "Test Board",
            difficulty = "Medium",
            width = 8,
            height = 8,
            targetCount = 18,
            seed = 98765L
        )

        assertEquals(levelA, levelB)
        assertEquals(18, levelA.arrows.size)
        assertEquals((1..levelA.arrows.size).toList(), levelA.arrows.map { it.id })
        assertEquals(18, levelA.threeStarMoves)
        assertEquals(18 + (18 / 4).coerceAtLeast(2), levelA.twoStarMoves)
        assertTrue(levelA.obstacles.isEmpty())
        assertTrue(levelA.arrows.all { it.curve == null })
        assertNull(levelA.metadata)

        val validation = validator.validate(levelA)
        assertTrue("Generated board must be valid: ${validation.errorMessage}", validation.isValid)
    }

    @Test
    fun testExtremeTargetDensityUsesFallbackAndRemainsSolvable() {
        val fallbackLevel = generator.generateLevel(
            id = 12,
            name = "Dense Fallback",
            difficulty = "Hard",
            width = 5,
            height = 5,
            targetCount = 50,
            seed = 4242L
        )

        assertTrue(fallbackLevel.arrows.isNotEmpty())
        assertTrue(fallbackLevel.arrows.size < 50)
        assertEquals(fallbackLevel.arrows.size, fallbackLevel.threeStarMoves)
        assertEquals(
            fallbackLevel.arrows.size + (fallbackLevel.arrows.size / 4).coerceAtLeast(2),
            fallbackLevel.twoStarMoves
        )

        val validation = validator.validate(fallbackLevel)
        assertTrue("Fallback board must remain solvable: ${validation.errorMessage}", validation.isValid)
    }

    @Test
    fun testLevelsAbove200DelegateToPost200Generator() {
        val level201 = generator.generateLevel(
            id = 201,
            name = "Post 200",
            difficulty = "Legend",
            width = 10,
            height = 10,
            targetCount = 20,
            seed = 777L
        )

        assertNotNull("Levels > 200 should carry Post200LevelGenerator metadata", level201.metadata)
        assertEquals(201, level201.metadata!!.levelId)
        assertTrue("Post-200 generator ignores pre-200 dimensions and uses budget", level201.width >= 11)
        assertTrue(validator.validate(level201).isValid)
    }
}
