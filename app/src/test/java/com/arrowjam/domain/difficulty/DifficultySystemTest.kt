package com.arrowjam.domain.difficulty

import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.CurveConfig
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Level
import com.arrowjam.domain.model.Obstacle
import com.arrowjam.domain.model.TurnDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DifficultySystemTest {

    @Test
    fun testTargetDifficultyScaleAndCap() {
        val level1 = DifficultyConfig.calculateTargetDifficulty(1)
        val level200 = DifficultyConfig.calculateTargetDifficulty(200)
        val level201 = DifficultyConfig.calculateTargetDifficulty(201)
        val level500 = DifficultyConfig.calculateTargetDifficulty(500)
        val level5000 = DifficultyConfig.calculateTargetDifficulty(5000)

        assertTrue(level200 > level1)
        assertEquals(4.5f, level200, 0.001f)
        assertTrue(level201 > level200)
        assertTrue(level500 > level201)
        assertEquals(12.0f, level5000, 0.001f)
    }

    @Test
    fun testSelectArchetypePacingAndDeterminism() {
        assertEquals(LevelArchetype.ORDERING, DifficultyConfig.selectArchetype(150, seed = 42L))
        for (id in 201..204) {
            assertEquals(LevelArchetype.ROUTING, DifficultyConfig.selectArchetype(id, seed = 42L))
        }

        val earlyPool = setOf(LevelArchetype.ROUTING, LevelArchetype.BLOCKING, LevelArchetype.SPATIAL)
        for (id in 205..215) {
            val picked = DifficultyConfig.selectArchetype(id, seed = 99L)
            assertTrue("Level $id archetype $picked should be in early pool", picked in earlyPool)
            assertEquals(picked, DifficultyConfig.selectArchetype(id, seed = 99L))
        }
    }

    @Test
    fun testCreateBudgetBoundsAndFeatureThresholds() {
        val preObstacleBudget = DifficultyConfig.createBudget(203, LevelArchetype.ROUTING, seed = 100L)
        assertEquals(0, preObstacleBudget.maxObstacles)
        assertTrue(preObstacleBudget.maxCurvedArrows >= 1)
        assertTrue(preObstacleBudget.boardSizeTarget in 11..18)
        assertTrue(preObstacleBudget.targetArrowCount in 30..95)

        val obstacleBudget = DifficultyConfig.createBudget(210, LevelArchetype.SPATIAL, seed = 100L)
        assertTrue(obstacleBudget.maxObstacles >= 1)
        assertEquals(obstacleBudget.boardSizeTarget >= DifficultyConfig.SCROLLABLE_SIZE_THRESHOLD, obstacleBudget.allowScroll)
    }

    @Test
    fun testDifficultyCalculatorScoresFeaturesAndCapsAtTwelve() {
        val simpleLevel = Level(
            id = 200,
            name = "Baseline",
            difficulty = "Master",
            width = 10,
            height = 10,
            arrows = listOf(
                Arrow(1, GridPosition(0, 0), 2, Direction.RIGHT),
                Arrow(2, GridPosition(1, 0), 2, Direction.RIGHT)
            )
        )
        val simpleMetrics = DifficultyCalculator.calculateDifficulty(
            level = simpleLevel,
            solutionOrder = listOf(1, 2),
            dependencyDepth = 2
        )
        assertEquals(0f, simpleMetrics.boardScore, 0.001f)
        assertEquals(0f, simpleMetrics.curvedArrowScore, 0.001f)
        assertEquals(0f, simpleMetrics.obstacleScore, 0.001f)
        assertEquals(0f, simpleMetrics.scrollScore, 0.001f)
        assertFalse(simpleLevel.width >= DifficultyConfig.SCROLLABLE_SIZE_THRESHOLD)

        val complexLevel = Level(
            id = 350,
            name = "Complex",
            difficulty = "Ascendant",
            width = 16,
            height = 16,
            arrows = listOf(
                Arrow(
                    id = 1,
                    position = GridPosition(2, 2),
                    length = 3,
                    direction = Direction.RIGHT,
                    curve = CurveConfig(TurnDirection.CLOCKWISE, turnOffset = 1)
                ),
                Arrow(
                    id = 2,
                    position = GridPosition(5, 5),
                    length = 3,
                    direction = Direction.UP,
                    curve = CurveConfig(TurnDirection.COUNTER_CLOCKWISE, turnOffset = 2)
                )
            ),
            obstacles = List(8) { idx -> Obstacle(idx + 1, GridPosition(0, idx)) }
        )
        val complexMetrics = DifficultyCalculator.calculateDifficulty(
            level = complexLevel,
            solutionOrder = listOf(1, 2),
            dependencyDepth = 15
        )
        assertTrue(complexMetrics.boardScore > 0f)
        assertTrue(complexMetrics.curvedArrowScore > 0f)
        assertEquals(3.0f, complexMetrics.obstacleScore, 0.001f)
        assertEquals(3.0f, complexMetrics.dependencyDepthScore, 0.001f)
        assertEquals(1.25f, complexMetrics.scrollScore, 0.001f)
        assertEquals(12.0f, complexMetrics.totalDifficultyScore, 0.001f)
    }

    @Test
    fun testAllArchetypeBudgetsAndPost216PacingPools() {
        val midPool = setOf(LevelArchetype.ORDERING, LevelArchetype.DEPENDENCY, LevelArchetype.ROUTING)
        for (id in 216..229) {
            assertTrue(DifficultyConfig.selectArchetype(id, seed = 11L) in midPool)
        }

        val navPool = setOf(
            LevelArchetype.NAVIGATION,
            LevelArchetype.SPATIAL,
            LevelArchetype.ROUTING,
            LevelArchetype.DEPENDENCY
        )
        for (id in 230..249) {
            assertTrue(DifficultyConfig.selectArchetype(id, seed = 11L) in navPool)
        }

        val seenPost250 = (250..320).map { DifficultyConfig.selectArchetype(it, seed = 7919L) }.toSet()
        assertEquals(LevelArchetype.entries.toSet(), seenPost250)

        for (archetype in LevelArchetype.entries) {
            assertTrue(archetype.displayName.isNotBlank())
            assertTrue(archetype.description.isNotBlank())

            val budget = DifficultyConfig.createBudget(280, archetype, seed = 55L)
            assertTrue(budget.boardSizeTarget in DifficultyConfig.MIN_POST_200_BOARD_SIZE..DifficultyConfig.MAX_BOARD_SIZE)
            assertTrue(budget.targetArrowCount in 30..95)
            assertTrue(budget.minDependencyDepth >= 3)
        }

        assertEquals(1.5f, DifficultyConfig.createBudget(280, LevelArchetype.BLOCKING, 55L).arrowDensityWeight, 0.001f)
        assertEquals(1.5f, DifficultyConfig.createBudget(280, LevelArchetype.ROUTING, 55L).pathComplexityWeight, 0.001f)
        assertEquals(1.5f, DifficultyConfig.createBudget(280, LevelArchetype.DEPENDENCY, 55L).dependencyWeight, 0.001f)
        assertEquals(1.4f, DifficultyConfig.createBudget(280, LevelArchetype.SPATIAL, 55L).spatialWeight, 0.001f)
    }
}
