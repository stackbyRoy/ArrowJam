package com.arrowjam.domain.level

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelCatalogTest {

    @Test
    fun testGetLevelClampsNonPositiveIdsToLevelOneAndCachesInstances() {
        val level1 = LevelCatalog.getLevel(1)
        assertNotNull(level1)
        assertEquals(1, level1!!.id)
        assertEquals("First Flight", level1.name)

        assertSame(level1, LevelCatalog.getLevel(0))
        assertSame(level1, LevelCatalog.getLevel(-10))

        val level15First = LevelCatalog.getLevel(15)
        val level15Second = LevelCatalog.getLevel(15)
        assertNotNull(level15First)
        assertSame(level15First, level15Second)
    }

    @Test
    fun testHandcraftedTutorialTextsAndBaseSummaries() {
        assertFalseBlank(LevelCatalog.getLevel(1)?.tutorialText)
        assertFalseBlank(LevelCatalog.getLevel(2)?.tutorialText)
        for (id in 3..9) {
            assertNull("Level $id should not carry tutorial text", LevelCatalog.getLevel(id)?.tutorialText)
        }

        assertEquals(100, LevelCatalog.allLevelSummaries.size)
        assertEquals(10, LevelCatalog.getAllLevelSummaries(10).size)
        assertEquals(LevelCatalog.base100Summaries, LevelCatalog.getAllLevelSummaries())
    }

    @Test
    fun testDynamicLevelSpecDifficultyTiersAndGridBoundaries() {
        assertEquals("Master", LevelCatalog.getDynamicLevelSpec(130).difficulty)
        assertEquals("Grandmaster", LevelCatalog.getDynamicLevelSpec(131).difficulty)
        assertEquals("Grandmaster", LevelCatalog.getDynamicLevelSpec(200).difficulty)
        assertEquals("Legend", LevelCatalog.getDynamicLevelSpec(201).difficulty)
        assertEquals("Legend", LevelCatalog.getDynamicLevelSpec(250).difficulty)
        assertEquals("Mythic", LevelCatalog.getDynamicLevelSpec(251).difficulty)
        assertEquals("Mythic", LevelCatalog.getDynamicLevelSpec(300).difficulty)
        assertEquals("Ascendant", LevelCatalog.getDynamicLevelSpec(301).difficulty)

        assertEquals(10, LevelCatalog.getDynamicLevelSpec(139).width)
        assertEquals(11, LevelCatalog.getDynamicLevelSpec(140).width)
        assertEquals(11, LevelCatalog.getDynamicLevelSpec(219).width)
        assertEquals(12, LevelCatalog.getDynamicLevelSpec(220).width)
    }

    private fun assertFalseBlank(value: String?) {
        assertNotNull(value)
        assertTrue(value!!.isNotBlank())
    }
}
