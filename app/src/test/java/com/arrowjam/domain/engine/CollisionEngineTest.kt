package com.arrowjam.domain.engine

import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.CurveConfig
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Obstacle
import com.arrowjam.domain.model.ObstacleType
import com.arrowjam.domain.model.TurnDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CollisionEngineTest {

    private val collisionEngine = CollisionEngine()

    @Test
    fun testCalculateEscapePathAllDirections() {
        val up = Arrow(1, GridPosition(4, 2), length = 2, direction = Direction.UP)
        assertEquals(
            listOf(GridPosition(2, 2), GridPosition(1, 2), GridPosition(0, 2)),
            collisionEngine.calculateEscapePath(up, boardWidth = 5, boardHeight = 5)
        )

        val down = Arrow(2, GridPosition(0, 2), length = 2, direction = Direction.DOWN)
        assertEquals(
            listOf(GridPosition(2, 2), GridPosition(3, 2), GridPosition(4, 2)),
            collisionEngine.calculateEscapePath(down, boardWidth = 5, boardHeight = 5)
        )

        val left = Arrow(3, GridPosition(2, 4), length = 2, direction = Direction.LEFT)
        assertEquals(
            listOf(GridPosition(2, 2), GridPosition(2, 1), GridPosition(2, 0)),
            collisionEngine.calculateEscapePath(left, boardWidth = 5, boardHeight = 5)
        )

        val right = Arrow(4, GridPosition(2, 0), length = 2, direction = Direction.RIGHT)
        assertEquals(
            listOf(GridPosition(2, 2), GridPosition(2, 3), GridPosition(2, 4)),
            collisionEngine.calculateEscapePath(right, boardWidth = 5, boardHeight = 5)
        )
    }

    @Test
    fun testArrowAtBorderHasEmptyPathAndCanEscape() {
        val borderArrow = Arrow(1, GridPosition(2, 3), length = 2, direction = Direction.RIGHT)
        val path = collisionEngine.calculateEscapePath(borderArrow, boardWidth = 5, boardHeight = 5)
        assertTrue("Arrow with head on board edge should have empty escape path", path.isEmpty())

        val state = ArrowState(borderArrow)
        assertTrue(collisionEngine.canEscape(state, listOf(state), boardWidth = 5, boardHeight = 5))
    }

    @Test
    fun testCurvedEscapePathWithBodyTurnAndDelayedTurn() {
        val bentBody = Arrow(
            id = 1,
            position = GridPosition(1, 1),
            length = 3,
            direction = Direction.RIGHT,
            curve = CurveConfig(turnDirection = TurnDirection.CLOCKWISE, turnOffset = 1)
        )
        assertEquals(
            listOf(GridPosition(4, 1)),
            collisionEngine.calculateEscapePath(bentBody, boardWidth = 5, boardHeight = 5)
        )

        val delayedTurn = Arrow(
            id = 2,
            position = GridPosition(3, 2),
            length = 2,
            direction = Direction.UP,
            curve = CurveConfig(turnDirection = TurnDirection.COUNTER_CLOCKWISE, turnOffset = 3)
        )
        assertEquals(
            listOf(GridPosition(1, 2), GridPosition(1, 1), GridPosition(1, 0)),
            collisionEngine.calculateEscapePath(delayedTurn, boardWidth = 5, boardHeight = 5)
        )
    }

    @Test
    fun testRemovedOrEscapingTargetCannotEscape() {
        val arrow = Arrow(1, GridPosition(2, 0), length = 2, direction = Direction.RIGHT)
        assertFalse(
            collisionEngine.canEscape(
                ArrowState(arrow, ArrowStatus.REMOVED),
                emptyList(),
                boardWidth = 5,
                boardHeight = 5
            )
        )
        assertFalse(
            collisionEngine.canEscape(
                ArrowState(arrow, ArrowStatus.ESCAPING),
                emptyList(),
                boardWidth = 5,
                boardHeight = 5
            )
        )
    }

    @Test
    fun testMultiCellBarrierBlocksEscape() {
        val arrow = Arrow(1, GridPosition(2, 0), length = 2, direction = Direction.RIGHT)
        val barrier = Obstacle(
            id = 1,
            position = GridPosition(1, 3),
            width = 1,
            height = 2,
            type = ObstacleType.BARRIER
        )
        val state = ArrowState(arrow)

        assertFalse(
            collisionEngine.canEscape(state, listOf(state), boardWidth = 5, boardHeight = 5, obstacles = listOf(barrier))
        )
    }

    @Test
    fun testFindArrowAtIgnoresEscapingAndRemovedArrows() {
        val activeArrow = ArrowState(Arrow(1, GridPosition(1, 1), length = 2, direction = Direction.RIGHT), ArrowStatus.NORMAL)
        val escapingArrow = ArrowState(Arrow(2, GridPosition(3, 0), length = 2, direction = Direction.RIGHT), ArrowStatus.ESCAPING)
        val removedArrow = ArrowState(Arrow(3, GridPosition(4, 0), length = 2, direction = Direction.RIGHT), ArrowStatus.REMOVED)
        val allArrows = listOf(activeArrow, escapingArrow, removedArrow)

        assertEquals(activeArrow, collisionEngine.findArrowAt(GridPosition(1, 1), allArrows))
        assertEquals(activeArrow, collisionEngine.findArrowAt(GridPosition(1, 2), allArrows))
        assertNull(collisionEngine.findArrowAt(GridPosition(3, 0), allArrows))
        assertNull(collisionEngine.findArrowAt(GridPosition(4, 1), allArrows))
        assertNull(collisionEngine.findArrowAt(GridPosition(0, 0), allArrows))
    }

    @Test
    fun testBlockedAndHighlightedArrowsStillParticipateInCollisionsAndEscapes() {
        val highlighted = ArrowState(
            Arrow(1, GridPosition(1, 0), length = 2, direction = Direction.RIGHT),
            ArrowStatus.HIGHLIGHTED
        )
        val blockedBlocker = ArrowState(
            Arrow(2, GridPosition(1, 3), length = 2, direction = Direction.DOWN),
            ArrowStatus.BLOCKED
        )

        assertFalse(
            "BLOCKED arrow occupying escape corridor must still block target",
            collisionEngine.canEscape(highlighted, listOf(highlighted, blockedBlocker), 5, 5)
        )
        assertTrue(
            "HIGHLIGHTED arrow with clear path should still be able to escape",
            collisionEngine.canEscape(highlighted, listOf(highlighted), 5, 5)
        )
        assertEquals(highlighted, collisionEngine.findArrowAt(GridPosition(1, 1), listOf(highlighted)))
        assertEquals(blockedBlocker, collisionEngine.findArrowAt(GridPosition(2, 3), listOf(blockedBlocker)))
    }

    @Test
    fun testCurvedArrowBlockedOnPostTurnLegByPillarOrArrow() {
        val curved = Arrow(
            id = 1,
            position = GridPosition(2, 1),
            length = 2,
            direction = Direction.RIGHT,
            curve = CurveConfig(TurnDirection.COUNTER_CLOCKWISE, turnOffset = 2)
        )
        // Head is at (2, 2); turning COUNTER_CLOCKWISE from RIGHT goes UP -> (1, 2), (0, 2)
        val pillarOnLeg = Obstacle(1, GridPosition(0, 2), type = ObstacleType.PILLAR)
        val state = ArrowState(curved)

        assertFalse(
            collisionEngine.canEscape(state, listOf(state), boardWidth = 5, boardHeight = 5, obstacles = listOf(pillarOnLeg))
        )
        assertTrue(
            collisionEngine.canEscape(state, listOf(state), boardWidth = 5, boardHeight = 5, obstacles = emptyList())
        )
    }
}
