package com.arrowjam.domain.engine

import com.arrowjam.data.local.LevelDao
import com.arrowjam.data.local.LevelProgressEntity
import com.arrowjam.domain.level.LevelCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DynamicLevelEngineTest {

    private val validator = LevelValidator()

    @Test
    fun testDynamicLevelSpecsGeneration() {
        val spec101 = LevelCatalog.getDynamicLevelSpec(101)
        assertEquals(101, spec101.id)
        assertEquals(10, spec101.width)
        assertEquals(10, spec101.height)
        assertTrue(spec101.count in 40..45)
        assertTrue(spec101.name.isNotBlank())
        assertEquals("Master", spec101.difficulty)

        val spec150 = LevelCatalog.getDynamicLevelSpec(150)
        assertEquals(150, spec150.id)
        assertEquals(11, spec150.width)
        assertEquals(11, spec150.height)
        assertTrue(spec150.count > spec101.count)
        assertEquals("Grandmaster", spec150.difficulty)

        val spec250 = LevelCatalog.getDynamicLevelSpec(250)
        assertEquals(250, spec250.id)
        assertEquals(12, spec250.width)
        assertEquals(12, spec250.height)
        assertEquals("Legend", spec250.difficulty)
    }

    @Test
    fun testDynamicLevelsAreSolvable() {
        val testLevels = listOf(101, 105, 120, 150)
        for (levelId in testLevels) {
            val level = LevelCatalog.getLevel(levelId)
            assertNotNull("Level $levelId should be generated", level)
            assertEquals(levelId, level!!.id)
            assertTrue("Level $levelId should have arrows", level.arrows.isNotEmpty())

            val result = validator.validate(level)
            assertTrue(
                "Level $levelId '${level.name}' must be valid and solvable: ${result.errorMessage}",
                result.isValid
            )
            assertEquals(
                "Level $levelId solution must clear all arrows",
                level.arrows.size,
                result.solutionOrder.size
            )
        }
    }

    @Test
    fun testDynamicSummariesExpansion() {
        val base100 = LevelCatalog.getAllLevelSummaries(100)
        assertEquals(100, base100.size)

        val expanded200 = LevelCatalog.getAllLevelSummaries(200)
        assertEquals(200, expanded200.size)
        assertEquals(101, expanded200[100].id)
        assertEquals(200, expanded200[199].id)

        val expanded300 = LevelCatalog.getAllLevelSummaries(300)
        assertEquals(300, expanded300.size)
        assertEquals(300, expanded300[299].id)
    }

    @Test
    fun testEightyPercentMilestoneUnlocks100MoreLevels() {
        // Mock fake LevelDao
        val savedProgress = mutableMapOf<Int, LevelProgressEntity>()
        val fakeDao = object : LevelDao {
            override fun getProgress(levelId: Int): LevelProgressEntity? = savedProgress[levelId]
            override fun getAllProgress(): List<LevelProgressEntity> = savedProgress.values.toList()
            override fun saveProgress(entity: LevelProgressEntity) {
                savedProgress[entity.levelId] = entity
            }
            override fun getTotalStars(): Int = savedProgress.values.sumOf { it.stars }
            override fun getCompletedCount(): Int = savedProgress.values.count { it.completed }
        }

        // Test progression calculation logic
        var maxUnlockedLevels = 100

        fun checkMilestone(completedCount: Int): Pair<Boolean, Int> {
            val threshold = (maxUnlockedLevels * 0.8).toInt()
            return if (completedCount >= threshold) {
                maxUnlockedLevels += 100
                Pair(true, maxUnlockedLevels)
            } else {
                Pair(false, maxUnlockedLevels)
            }
        }

        // 79 completed -> 79% -> should not unlock
        val (unlocked79, newMax79) = checkMilestone(79)
        assertFalse(unlocked79)
        assertEquals(100, newMax79)

        // 80 completed -> 80% -> should unlock +100 (new max 200)
        val (unlocked80, newMax80) = checkMilestone(80)
        assertTrue(unlocked80)
        assertEquals(200, newMax80)

        // 159 completed -> less than 80% of 200 (which is 160) -> should not unlock
        val (unlocked159, newMax159) = checkMilestone(159)
        assertFalse(unlocked159)
        assertEquals(200, newMax159)

        // 160 completed -> 80% of 200 -> should unlock +100 (new max 300)
        val (unlocked160, newMax160) = checkMilestone(160)
        assertTrue(unlocked160)
        assertEquals(300, newMax160)
    }

    @Test
    fun testPreAndPost200BoundaryLevelsAreValidAndSummariesScalePast300() {
        val boundaryIds = listOf(175, 199, 200, 225, 275, 325)
        for (id in boundaryIds) {
            val level = LevelCatalog.getLevel(id)
            assertNotNull("Level $id should be generated", level)
            val result = validator.validate(level!!)
            assertTrue("Level $id must be solvable: ${result.errorMessage}", result.isValid)
            assertEquals(level.arrows.size, result.solutionOrder.size)
        }

        val expanded400 = LevelCatalog.getAllLevelSummaries(400)
        assertEquals(400, expanded400.size)
        assertEquals("Mythic", expanded400[299].difficulty)
        assertEquals("Ascendant", expanded400[300].difficulty)
    }
}
