package com.arrowjam.domain.engine

import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.CurveConfig
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Level
import com.arrowjam.domain.model.Obstacle
import com.arrowjam.domain.model.ObstacleType
import com.arrowjam.domain.model.TurnDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelValidatorTest {

    private val validator = LevelValidator()

    @Test
    fun testRejectsOutOfBoundsArrow() {
        val level = Level(
            id = 1,
            name = "OOB Arrow",
            difficulty = "Easy",
            width = 5,
            height = 5,
            arrows = listOf(Arrow(1, GridPosition(2, 4), length = 2, direction = Direction.RIGHT))
        )

        val result = validator.validate(level)
        assertFalse(result.isValid)
        assertTrue(result.errorMessage?.contains("out of board bounds") == true)
    }

    @Test
    fun testRejectsOutOfBoundsObstacle() {
        val level = Level(
            id = 2,
            name = "OOB Obstacle",
            difficulty = "Easy",
            width = 5,
            height = 5,
            arrows = listOf(Arrow(1, GridPosition(0, 0), length = 2, direction = Direction.RIGHT)),
            obstacles = listOf(Obstacle(1, GridPosition(4, 4), width = 2, height = 1, type = ObstacleType.BARRIER))
        )

        val result = validator.validate(level)
        assertFalse(result.isValid)
        assertTrue(result.errorMessage?.contains("Obstacle 1 out of board bounds") == true)
    }

    @Test
    fun testRejectsOverlappingObstaclesAndArrows() {
        val overlappingObstacles = Level(
            id = 3,
            name = "Obs Overlap",
            difficulty = "Easy",
            width = 5,
            height = 5,
            arrows = emptyList(),
            obstacles = listOf(
                Obstacle(1, GridPosition(1, 1), width = 2, height = 1, type = ObstacleType.BARRIER),
                Obstacle(2, GridPosition(1, 2), width = 1, height = 1, type = ObstacleType.BLOCK)
            )
        )
        val obsResult = validator.validate(overlappingObstacles)
        assertFalse(obsResult.isValid)
        assertTrue(obsResult.errorMessage?.contains("overlaps") == true)

        val arrowObstacleOverlap = Level(
            id = 4,
            name = "Arrow Obs Overlap",
            difficulty = "Easy",
            width = 5,
            height = 5,
            arrows = listOf(Arrow(1, GridPosition(2, 2), length = 2, direction = Direction.RIGHT)),
            obstacles = listOf(Obstacle(1, GridPosition(2, 3), width = 1, height = 1))
        )
        val aoResult = validator.validate(arrowObstacleOverlap)
        assertFalse(aoResult.isValid)
        assertTrue(aoResult.errorMessage?.contains("overlaps") == true)

        val arrowArrowOverlap = Level(
            id = 5,
            name = "Arrow Overlap",
            difficulty = "Easy",
            width = 5,
            height = 5,
            arrows = listOf(
                Arrow(1, GridPosition(2, 1), length = 2, direction = Direction.RIGHT),
                Arrow(2, GridPosition(1, 2), length = 2, direction = Direction.DOWN)
            )
        )
        val aaResult = validator.validate(arrowArrowOverlap)
        assertFalse(aaResult.isValid)
        assertTrue(aaResult.errorMessage?.contains("overlaps") == true)
    }

    @Test
    fun testDetectsDeadlockCycle() {
        val level = Level(
            id = 6,
            name = "Deadlock Cycle",
            difficulty = "Hard",
            width = 5,
            height = 5,
            arrows = listOf(
                Arrow(1, GridPosition(1, 1), length = 2, direction = Direction.RIGHT),
                Arrow(2, GridPosition(1, 3), length = 2, direction = Direction.DOWN),
                Arrow(3, GridPosition(3, 3), length = 2, direction = Direction.LEFT),
                Arrow(4, GridPosition(3, 1), length = 2, direction = Direction.UP)
            )
        )

        val result = validator.validate(level)
        assertFalse(result.isValid)
        assertTrue(result.errorMessage?.contains("deadlock") == true)
    }

    @Test
    fun testMeasuresMultiWaveDependencyDepthAndSolutionOrder() {
        val level = Level(
            id = 7,
            name = "Three Wave Chain",
            difficulty = "Medium",
            width = 6,
            height = 6,
            arrows = listOf(
                Arrow(1, GridPosition(1, 0), length = 2, direction = Direction.RIGHT),
                Arrow(2, GridPosition(2, 3), length = 2, direction = Direction.UP),
                Arrow(3, GridPosition(0, 4), length = 2, direction = Direction.LEFT)
            )
        )

        val result = validator.validate(level)
        assertTrue("Chain should be solvable: ${result.errorMessage}", result.isValid)
        assertEquals(3, result.dependencyDepth)
        assertEquals(listOf(3, 2, 1), result.solutionOrder)
    }

    @Test
    fun testCurvedArrowRoutingAroundObstaclePassesAndBlockedCurveFails() {
        // Curved arrow at (2, 1) length 2 RIGHT, turning UP at offset 2 (from head at (2, 2))
        // Straight-ahead cell (2, 3) has an obstacle, which the curve avoids by turning UP!
        val curvedAroundObstacle = Level(
            id = 8,
            name = "Curved Routing",
            difficulty = "Legend",
            width = 5,
            height = 5,
            arrows = listOf(
                Arrow(
                    id = 1,
                    position = GridPosition(2, 1),
                    length = 2,
                    direction = Direction.RIGHT,
                    curve = CurveConfig(TurnDirection.COUNTER_CLOCKWISE, turnOffset = 2)
                )
            ),
            obstacles = listOf(Obstacle(1, GridPosition(2, 3), width = 1, height = 1))
        )

        val validResult = validator.validate(curvedAroundObstacle)
        assertTrue("Curved arrow avoiding obstacle should be valid: ${validResult.errorMessage}", validResult.isValid)
        assertEquals(1, validResult.dependencyDepth)
        assertEquals(listOf(1), validResult.solutionOrder)

        // Adding a barrier across the turned exit path (0, 2)..(0, 3) deadlocks the curved arrow
        val blockedCurve = curvedAroundObstacle.copy(
            obstacles = curvedAroundObstacle.obstacles + Obstacle(
                id = 2,
                position = GridPosition(0, 2),
                width = 2,
                height = 1,
                type = ObstacleType.BARRIER
            )
        )
        val invalidResult = validator.validate(blockedCurve)
        assertFalse(invalidResult.isValid)
        assertTrue(invalidResult.errorMessage?.contains("deadlock") == true)
    }

    @Test
    fun testEmptyArrowLevelValidatesWithZeroDepth() {
        val empty = Level(
            id = 9,
            name = "Empty",
            difficulty = "Easy",
            width = 5,
            height = 5,
            arrows = emptyList()
        )
        val result = validator.validate(empty)
        assertTrue(result.isValid)
        assertEquals(0, result.dependencyDepth)
        assertTrue(result.solutionOrder.isEmpty())
    }
}
