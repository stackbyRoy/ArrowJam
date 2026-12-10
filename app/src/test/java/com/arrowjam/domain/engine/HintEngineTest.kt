package com.arrowjam.domain.engine

import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.CurveConfig
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Obstacle
import com.arrowjam.domain.model.TurnDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HintEngineTest {

    private val hintEngine = HintEngine()

    @Test
    fun testFindValidMovesFiltersStatusAndObstructions() {
        // Arrow 1: normal and unobstructed -> valid
        val arrow1 = ArrowState(Arrow(1, GridPosition(0, 0), 2, Direction.RIGHT), ArrowStatus.NORMAL)
        // Arrow 2: blocked by obstacle at (1, 4) -> invalid
        val arrow2 = ArrowState(Arrow(2, GridPosition(1, 1), 2, Direction.RIGHT), ArrowStatus.NORMAL)
        // Arrow 3: clear path, but status is BLOCKED / ESCAPING / REMOVED -> excluded
        val arrow3 = ArrowState(Arrow(3, GridPosition(3, 0), 2, Direction.RIGHT), ArrowStatus.BLOCKED)
        val arrow4 = ArrowState(Arrow(4, GridPosition(4, 0), 2, Direction.RIGHT), ArrowStatus.ESCAPING)
        val arrow5 = ArrowState(Arrow(5, GridPosition(5, 0), 2, Direction.RIGHT), ArrowStatus.REMOVED)

        val obstacles = listOf(Obstacle(1, GridPosition(1, 4)))
        val valid = hintEngine.findValidMoves(
            arrows = listOf(arrow1, arrow2, arrow3, arrow4, arrow5),
            boardWidth = 6,
            boardHeight = 6,
            obstacles = obstacles
        )

        assertEquals(listOf(1), valid.map { it.arrow.id })
    }

    @Test
    fun testGetBestHintPrefersMoveThatUnlocksMostArrows() {
        // Arrow 1 (col 4, rows 3..4, UP) blocks both Arrow 2 (row 1, cols 0..1, RIGHT)
        // and Arrow 3 (row 2, cols 0..1, RIGHT) via its body at (1, 4) and (2, 4)? Wait:
        // Use length 2 at (2, 4) UP -> occupies (2, 4) and (1, 4).
        val unblocker = ArrowState(Arrow(1, GridPosition(2, 4), 2, Direction.UP))
        val blockedBy1A = ArrowState(Arrow(2, GridPosition(1, 0), 2, Direction.RIGHT))
        val blockedBy1B = ArrowState(Arrow(3, GridPosition(2, 0), 2, Direction.RIGHT))
        // Independent escapable arrow on bottom row that unlocks nothing
        val independent = ArrowState(Arrow(4, GridPosition(5, 0), 2, Direction.RIGHT))

        val arrows = listOf(independent, blockedBy1A, blockedBy1B, unblocker)
        val best = hintEngine.getBestHint(arrows, boardWidth = 6, boardHeight = 6)

        // Removing independent leaves 1 valid move (unblocker).
        // Removing unblocker unlocks 2 blocked arrows + independent -> 3 valid moves!
        assertEquals(1, best?.arrow?.id)
    }

    @Test
    fun testGetBestHintAccountsForObstaclesBlockingFollowUpMoves() {
        // Arrow 1 unlocks Arrow 2 only if no obstacle blocks Arrow 2.
        // Here Arrow 1 at (1, 3) UP occupies (1,3) and (0,3), blocking Arrow 2 at (1,0) RIGHT.
        // But an obstacle at (1, 5) still blocks Arrow 2 even after Arrow 1 leaves.
        // Meanwhile Arrow 3 at (4, 3) DOWN occupies (4,3) and (5,3) and unlocks Arrow 4 at (4,0) RIGHT.
        val arrow1 = ArrowState(Arrow(1, GridPosition(1, 3), 2, Direction.UP))
        val arrow2 = ArrowState(Arrow(2, GridPosition(1, 0), 2, Direction.RIGHT))
        val arrow3 = ArrowState(Arrow(3, GridPosition(4, 3), 2, Direction.DOWN))
        val arrow4 = ArrowState(Arrow(4, GridPosition(4, 0), 2, Direction.RIGHT))
        val obstacle = Obstacle(1, GridPosition(1, 5))

        val best = hintEngine.getBestHint(
            arrows = listOf(arrow1, arrow2, arrow3, arrow4),
            boardWidth = 6,
            boardHeight = 6,
            obstacles = listOf(obstacle)
        )

        // Removing arrow1 yields {arrow3} (1 valid move).
        // Removing arrow3 yields {arrow1, arrow4} (2 valid moves).
        assertEquals(3, best?.arrow?.id)
    }

    @Test
    fun testGetBestHintReturnsNullWhenDeadlockedOrEmpty() {
        assertNull(hintEngine.getBestHint(emptyList(), boardWidth = 5, boardHeight = 5))

        val a1 = ArrowState(Arrow(1, GridPosition(1, 1), 2, Direction.RIGHT))
        val a2 = ArrowState(Arrow(2, GridPosition(1, 3), 2, Direction.DOWN))
        val a3 = ArrowState(Arrow(3, GridPosition(3, 3), 2, Direction.LEFT))
        val a4 = ArrowState(Arrow(4, GridPosition(3, 1), 2, Direction.UP))

        assertNull(hintEngine.getBestHint(listOf(a1, a2, a3, a4), boardWidth = 5, boardHeight = 5))
    }

    @Test
    fun testFindValidMovesExcludesHighlightedAndGetBestHintUnlocksCurvedEscape() {
        // Curved Arrow 1 at (2, 0) length 2 RIGHT turning UP at offset 2 -> head at (2, 1), exit leg (1, 1), (0, 1).
        // Arrow 2 at (0, 2) length 2 LEFT occupies (0, 2) and (0, 1), blocking Arrow 1's curved exit!
        // Arrow 3 at (4, 0) is an independent straight arrow; Arrow 4 is HIGHLIGHTED so findValidMoves skips it.
        val curvedBlocked = ArrowState(
            Arrow(
                id = 1,
                position = GridPosition(2, 0),
                length = 2,
                direction = Direction.RIGHT,
                curve = CurveConfig(TurnDirection.COUNTER_CLOCKWISE, turnOffset = 2)
            )
        )
        val unblocker = ArrowState(Arrow(2, GridPosition(0, 2), length = 2, direction = Direction.LEFT))
        val independent = ArrowState(Arrow(3, GridPosition(4, 0), length = 2, direction = Direction.RIGHT))
        val highlighted = ArrowState(
            Arrow(4, GridPosition(3, 0), length = 2, direction = Direction.RIGHT),
            status = ArrowStatus.HIGHLIGHTED
        )

        val valid = hintEngine.findValidMoves(
            listOf(curvedBlocked, unblocker, independent, highlighted),
            boardWidth = 5,
            boardHeight = 5
        )
        assertEquals(listOf(2, 3), valid.map { it.arrow.id })

        val best = hintEngine.getBestHint(
            listOf(curvedBlocked, unblocker, independent, highlighted),
            boardWidth = 5,
            boardHeight = 5
        )
        assertEquals(2, best?.arrow?.id)
    }
}
