package com.arrowjam.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainModelTest {

    @Test(expected = IllegalArgumentException::class)
    fun testArrowRejectsNonPositiveLength() {
        Arrow(id = 1, position = GridPosition(0, 0), length = 0, direction = Direction.RIGHT)
    }

    @Test
    fun testStraightArrowOccupiedCellsAndHead() {
        val right = Arrow(1, GridPosition(2, 1), length = 3, direction = Direction.RIGHT)
        assertEquals(
            listOf(GridPosition(2, 1), GridPosition(2, 2), GridPosition(2, 3)),
            right.occupiedCells
        )
        assertEquals(GridPosition(2, 3), right.headPosition)
        assertEquals(Direction.RIGHT, right.headFacingDirection)

        val up = Arrow(2, GridPosition(3, 2), length = 2, direction = Direction.UP)
        assertEquals(listOf(GridPosition(3, 2), GridPosition(2, 2)), up.occupiedCells)
        assertEquals(GridPosition(2, 2), up.headPosition)
        assertEquals(Direction.UP, up.headFacingDirection)
    }

    @Test
    fun testCurvedArrowBodyBendAndHeadFacing() {
        // Length 3, turnOffset 1: body bends at step 1 from RIGHT to DOWN (CLOCKWISE)
        val bentBody = Arrow(
            id = 1,
            position = GridPosition(1, 1),
            length = 3,
            direction = Direction.RIGHT,
            curve = CurveConfig(turnDirection = TurnDirection.CLOCKWISE, turnOffset = 1)
        )
        assertEquals(
            listOf(GridPosition(1, 1), GridPosition(2, 1), GridPosition(3, 1)),
            bentBody.occupiedCells
        )
        assertEquals(GridPosition(3, 1), bentBody.headPosition)
        assertEquals(Direction.DOWN, bentBody.headFacingDirection)

        // Length 2, turnOffset 2: body remains straight; bend happens after head on escape
        val exitBend = Arrow(
            id = 2,
            position = GridPosition(2, 2),
            length = 2,
            direction = Direction.UP,
            curve = CurveConfig(turnDirection = TurnDirection.COUNTER_CLOCKWISE, turnOffset = 2)
        )
        assertEquals(listOf(GridPosition(2, 2), GridPosition(1, 2)), exitBend.occupiedCells)
        assertEquals(GridPosition(1, 2), exitBend.headPosition)
        assertEquals(Direction.UP, exitBend.headFacingDirection)
    }

    @Test
    fun testDirectionRotationsAndAxes() {
        assertTrue(Direction.LEFT.isHorizontal)
        assertTrue(Direction.RIGHT.isHorizontal)
        assertFalse(Direction.LEFT.isVertical)

        assertTrue(Direction.UP.isVertical)
        assertTrue(Direction.DOWN.isVertical)
        assertFalse(Direction.UP.isHorizontal)

        assertEquals(Direction.RIGHT, Direction.UP.turnClockwise())
        assertEquals(Direction.DOWN, Direction.RIGHT.turnClockwise())
        assertEquals(Direction.LEFT, Direction.DOWN.turnClockwise())
        assertEquals(Direction.UP, Direction.LEFT.turnClockwise())

        assertEquals(Direction.LEFT, Direction.UP.turnCounterClockwise())
        assertEquals(Direction.DOWN, Direction.LEFT.turnCounterClockwise())
        assertEquals(Direction.RIGHT, Direction.DOWN.turnCounterClockwise())
        assertEquals(Direction.UP, Direction.RIGHT.turnCounterClockwise())

        assertEquals(Direction.RIGHT, Direction.UP.turn(TurnDirection.CLOCKWISE))
        assertEquals(Direction.LEFT, Direction.UP.turn(TurnDirection.COUNTER_CLOCKWISE))
    }

    @Test
    fun testObstacleOccupiedCells() {
        val block = Obstacle(1, GridPosition(4, 5), width = 1, height = 1, type = ObstacleType.BLOCK)
        assertEquals(listOf(GridPosition(4, 5)), block.occupiedCells)

        val horizontalBarrier = Obstacle(2, GridPosition(1, 2), width = 2, height = 1, type = ObstacleType.BARRIER)
        assertEquals(listOf(GridPosition(1, 2), GridPosition(1, 3)), horizontalBarrier.occupiedCells)

        val verticalBarrier = Obstacle(3, GridPosition(1, 2), width = 1, height = 2, type = ObstacleType.BARRIER)
        assertEquals(listOf(GridPosition(1, 2), GridPosition(2, 2)), verticalBarrier.occupiedCells)
    }

    @Test
    fun testGameStateStarsScrollableAndCounts() {
        val arrow1 = ArrowState(Arrow(1, GridPosition(0, 0), 2, Direction.RIGHT), ArrowStatus.REMOVED)
        val arrow2 = ArrowState(Arrow(2, GridPosition(1, 0), 2, Direction.RIGHT), ArrowStatus.NORMAL)

        val inProgress = GameState(
            levelId = 1,
            gridWidth = 12,
            gridHeight = 12,
            arrows = listOf(arrow1, arrow2),
            moves = 1,
            threeStarMoves = 2,
            twoStarMoves = 4
        )
        assertEquals(1, inProgress.remainingArrows)
        assertEquals(2, inProgress.totalArrows)
        assertFalse(inProgress.isWon)
        assertFalse(inProgress.isScrollable)
        assertEquals(0, inProgress.calculatedStars)

        val wonThreeStars = inProgress.copy(
            arrows = listOf(arrow1, arrow2.copy(status = ArrowStatus.REMOVED)),
            moves = 2,
            status = GameStatus.COMPLETED
        )
        assertTrue(wonThreeStars.isWon)
        assertEquals(3, wonThreeStars.calculatedStars)
        assertEquals(2, wonThreeStars.copy(moves = 4).calculatedStars)
        assertEquals(1, wonThreeStars.copy(moves = 5).calculatedStars)

        assertTrue(inProgress.copy(gridWidth = 13, gridHeight = 10).isScrollable)
        assertTrue(inProgress.copy(gridWidth = 10, gridHeight = 13).isScrollable)
        assertTrue(inProgress.copy(status = GameStatus.GAME_OVER).isGameOver)
    }

    @Test
    fun testArrowMinimumLengthCurveDefaultsAndLevelDefaults() {
        val unitArrow = Arrow(1, GridPosition(2, 3), length = 1, direction = Direction.LEFT)
        assertEquals(listOf(GridPosition(2, 3)), unitArrow.occupiedCells)
        assertEquals(GridPosition(2, 3), unitArrow.headPosition)
        assertEquals(Direction.LEFT, unitArrow.headFacingDirection)

        val defaultCurve = CurveConfig(TurnDirection.CLOCKWISE)
        assertEquals(1, defaultCurve.turnOffset)
        assertEquals(1.0f, defaultCurve.radiusCells, 0.001f)

        val level = Level(
            id = 10,
            name = "Defaults",
            difficulty = "Easy",
            width = 6,
            height = 6,
            arrows = listOf(unitArrow)
        )
        assertTrue(level.obstacles.isEmpty())
        assertEquals(1, level.threeStarMoves)
        assertEquals(3, level.twoStarMoves)
    }

    @Test
    fun testGameStateRemainingArrowsCountsNonRemovedStatuses() {
        val states = listOf(
            ArrowState(Arrow(1, GridPosition(0, 0), 2, Direction.RIGHT), ArrowStatus.NORMAL),
            ArrowState(Arrow(2, GridPosition(1, 0), 2, Direction.RIGHT), ArrowStatus.HIGHLIGHTED),
            ArrowState(Arrow(3, GridPosition(2, 0), 2, Direction.RIGHT), ArrowStatus.BLOCKED),
            ArrowState(Arrow(4, GridPosition(3, 0), 2, Direction.RIGHT), ArrowStatus.ESCAPING),
            ArrowState(Arrow(5, GridPosition(4, 0), 2, Direction.RIGHT), ArrowStatus.REMOVED)
        )

        val gameState = GameState(levelId = 1, gridWidth = 5, gridHeight = 5, arrows = states)
        assertEquals(5, gameState.totalArrows)
        assertEquals(4, gameState.remainingArrows)
        assertFalse(gameState.isWon)
    }
}
