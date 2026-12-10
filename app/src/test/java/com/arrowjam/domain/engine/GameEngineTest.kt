package com.arrowjam.domain.engine

import com.arrowjam.domain.level.LevelCatalog
import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GameStatus
import com.arrowjam.domain.model.GridPosition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineTest {

    private val collisionEngine = CollisionEngine()
    private val validator = LevelValidator(collisionEngine)

    @Test
    fun testUnobstructedArrowCanEscape() {
        val arrow = Arrow(1, GridPosition(2, 2), length = 2, Direction.RIGHT)
        val state = ArrowState(arrow)
        val canEscape = collisionEngine.canEscape(state, listOf(state), boardWidth = 6, boardHeight = 6)
        assertTrue("Arrow with clear path should escape", canEscape)
    }

    @Test
    fun testBlockedArrowCannotEscape() {
        // Arrow 1 heads right from col 1 to 2
        val arrow1 = Arrow(1, GridPosition(2, 1), length = 2, Direction.RIGHT)
        // Arrow 2 is at (2, 4) in Arrow 1's path
        val arrow2 = Arrow(2, GridPosition(2, 4), length = 2, Direction.UP)

        val state1 = ArrowState(arrow1)
        val state2 = ArrowState(arrow2)

        val canEscape = collisionEngine.canEscape(
            state1,
            listOf(state1, state2),
            boardWidth = 6,
            boardHeight = 6
        )
        assertFalse("Arrow 1 should be blocked by Arrow 2", canEscape)

        // But when Arrow 2 is ESCAPING, Arrow 1 should be free to escape immediately
        val state2Escaping = state2.copy(status = ArrowStatus.ESCAPING)
        val canEscapeWhileEscaping = collisionEngine.canEscape(
            state1,
            listOf(state1, state2Escaping),
            boardWidth = 6,
            boardHeight = 6
        )
        assertTrue("Arrow 1 should be unblocked when Arrow 2 is ESCAPING", canEscapeWhileEscaping)
    }

    @Test
    fun testFastPacedConsecutiveTapsWithoutWaitingForAnimation() {
        val engine = GameEngine(collisionEngine)
        val level = LevelCatalog.getLevel(2)!! // Crossroads level: Arrow 2 at (4,4) UP blocks Arrow 1 at (2,1) RIGHT
        engine.loadLevel(level)

        // Tap unblocker Arrow 2 at (4,4)
        val action1 = engine.tap(GridPosition(4, 4))
        assertTrue("Arrow 2 should escape", action1 is GameAction.ArrowEscaping)
        assertEquals(ArrowStatus.ESCAPING, engine.state.arrows.first { it.arrow.id == 2 }.status)

        // Immediately tap Arrow 1 at (2,1) without waiting for Arrow 2 animation to finish
        val action2 = engine.tap(GridPosition(2, 1))
        assertTrue("Arrow 1 should escape immediately while Arrow 2 is still escaping", action2 is GameAction.ArrowEscaping)
        assertEquals(ArrowStatus.ESCAPING, engine.state.arrows.first { it.arrow.id == 1 }.status)

        // Now complete both escapes
        val comp1 = engine.completeEscape(2)
        assertFalse("Level should not be complete until all arrows are removed", engine.isComplete())
        val comp2 = engine.completeEscape(1)
        assertTrue("Level should complete when both finish", comp2 is GameAction.LevelCompleted)
        assertTrue(engine.isComplete())
    }

    @Test
    fun testTapEscapingAndRemoval() {
        val engine = GameEngine(collisionEngine)
        val level = LevelCatalog.getLevel(1)!!
        engine.loadLevel(level)

        // Tap the only arrow at (2, 1)
        val action = engine.tap(GridPosition(2, 1))
        assertTrue("Action should be ArrowEscaping", action is GameAction.ArrowEscaping)

        // Complete the escape animation
        val completionAction = engine.completeEscape(1)
        assertTrue("Action should be LevelCompleted", completionAction is GameAction.LevelCompleted)
        assertTrue("Game should be marked won", engine.isComplete())
    }

    @Test
    fun testAllCatalogLevelsAreValidAndSolvable() {
        val errors = mutableListOf<String>()
        for (level in LevelCatalog.levels) {
            val result = validator.validate(level)
            if (!result.isValid) {
                errors.add("Level ${level.id} '${level.name}': ${result.errorMessage}")
            } else if (result.solutionOrder.size != level.arrows.size) {
                errors.add("Level ${level.id} '${level.name}': solution size (${result.solutionOrder.size}) != arrows (${level.arrows.size})")
            }
        }
        assertTrue("Levels failed validation:\n" + errors.joinToString("\n"), errors.isEmpty())
    }

    @Test
    fun testThreeLivesMechanic() {
        val engine = GameEngine(collisionEngine)
        // Level with 2 blocked arrows
        val arrow1 = Arrow(1, GridPosition(2, 1), length = 2, Direction.RIGHT)
        val arrow2 = Arrow(2, GridPosition(2, 4), length = 2, Direction.UP)
        val level = com.arrowjam.domain.model.Level(
            id = 999,
            name = "Test Level",
            width = 6,
            height = 6,
            arrows = listOf(arrow1, arrow2),
            difficulty = "Easy"
        )
        engine.loadLevel(level, hintsRemaining = 2)

        assertEquals("Should start with 3 lives", 3, engine.state.livesRemaining)

        // First wrong move
        val action1 = engine.tap(GridPosition(2, 1))
        assertTrue("Action should be ArrowBlocked", action1 is GameAction.ArrowBlocked)
        assertEquals("Should have 2 lives remaining", 2, engine.state.livesRemaining)

        // Second wrong move
        engine.clearShake(1)
        val action2 = engine.tap(GridPosition(2, 1))
        assertTrue("Action should be ArrowBlocked", action2 is GameAction.ArrowBlocked)
        assertEquals("Should have 1 life remaining", 1, engine.state.livesRemaining)

        // Third wrong move -> Game Over
        engine.clearShake(1)
        val action3 = engine.tap(GridPosition(2, 1))
        assertTrue("Action should be GameOver", action3 is GameAction.GameOver)
        assertEquals("Should have 0 lives remaining", 0, engine.state.livesRemaining)
        assertTrue("State should be game over", engine.state.isGameOver)
    }

    @Test
    fun testHintsMechanism() {
        val engine = GameEngine(collisionEngine)
        val level = LevelCatalog.getLevel(1)!!
        engine.loadLevel(level, hintsRemaining = 2)

        assertEquals("Should have 2 hints", 2, engine.state.hintsRemaining)
        val hintId = engine.useHint()
        assertNotNull("Hint should return an arrow ID", hintId)
        assertEquals("Should have 1 hint remaining", 1, engine.state.hintsRemaining)

        val hintId2 = engine.useHint()
        assertNotNull(hintId2)
        assertEquals("Should have 0 hints remaining", 0, engine.state.hintsRemaining)

        val hintId3 = engine.useHint()
        assertEquals("Should return null when out of hints", null, hintId3)

        // Direct hint from ad
        val adHintId = engine.triggerDirectHint()
        assertNotNull("Ad hint should highlight best arrow even when out of hints", adHintId)
    }

    @Test
    fun testPauseResumeAndElapsedTimeGuards() {
        val engine = GameEngine(collisionEngine)
        engine.loadLevel(LevelCatalog.getLevel(1)!!, hintsRemaining = 2)

        engine.updateElapsedTime(5L)
        assertEquals(5L, engine.state.elapsedTimeSeconds)

        engine.pause()
        assertEquals(GameStatus.PAUSED, engine.state.status)

        // Actions and timer updates should be ignored while paused
        assertEquals(GameAction.InvalidTap, engine.tap(GridPosition(2, 1)))
        assertNull(engine.useHint())
        engine.updateElapsedTime(99L)
        assertEquals(5L, engine.state.elapsedTimeSeconds)

        engine.resume()
        assertEquals(GameStatus.PLAYING, engine.state.status)
        engine.updateElapsedTime(10L)
        assertEquals(10L, engine.state.elapsedTimeSeconds)
    }

    @Test
    fun testTapEmptyEscapingOrRemovedReturnsInvalidTap() {
        val engine = GameEngine(collisionEngine)
        engine.loadLevel(LevelCatalog.getLevel(2)!!)

        // Empty cell tap
        assertEquals(GameAction.InvalidTap, engine.tap(GridPosition(0, 0)))
        assertEquals(0, engine.state.moves)
        assertEquals(3, engine.state.livesRemaining)

        // Start escaping Arrow 2 at (4, 4), then tap it again while ESCAPING and after REMOVED
        assertTrue(engine.tap(GridPosition(4, 4)) is GameAction.ArrowEscaping)
        assertEquals(GameAction.InvalidTap, engine.tap(GridPosition(4, 4)))

        engine.completeEscape(2)
        assertEquals(GameAction.InvalidTap, engine.tap(GridPosition(4, 4)))
        assertEquals(1, engine.state.moves)
    }

    @Test
    fun testActiveHintClearsOnHintedTapAndRestartResetsState() {
        val engine = GameEngine(collisionEngine)
        engine.loadLevel(LevelCatalog.getLevel(2)!!, hintsRemaining = 2)

        val hintedId = engine.useHint()
        assertEquals(2, hintedId)
        assertEquals(2, engine.state.activeHintArrowId)

        // Tapping the hinted arrow clears activeHintArrowId
        assertTrue(engine.tap(GridPosition(4, 4)) is GameAction.ArrowEscaping)
        assertNull(engine.state.activeHintArrowId)

        engine.updateElapsedTime(14L)
        val restarted = engine.restart(hintsRemaining = 1)
        assertEquals(GameStatus.PLAYING, restarted.status)
        assertEquals(0, restarted.moves)
        assertEquals(3, restarted.livesRemaining)
        assertEquals(0L, restarted.elapsedTimeSeconds)
        assertEquals(1, restarted.hintsRemaining)
        assertTrue(restarted.arrows.all { it.status == ArrowStatus.NORMAL })
    }

    @Test
    fun testClearShakeOnlyResetsBlockedArrowsAndClearActiveHint() {
        val engine = GameEngine(collisionEngine)
        engine.loadLevel(LevelCatalog.getLevel(2)!!, hintsRemaining = 2)

        // Tap blocked Arrow 1 first, then tap unblocked Arrow 2 to start escaping
        assertTrue(engine.tap(GridPosition(2, 1)) is GameAction.ArrowBlocked)
        assertTrue(engine.tap(GridPosition(4, 4)) is GameAction.ArrowEscaping)

        // clearShake on ESCAPING arrow should leave it ESCAPING
        engine.clearShake(2)
        assertEquals(ArrowStatus.ESCAPING, engine.state.arrows.first { it.arrow.id == 2 }.status)

        // clearShake on BLOCKED arrow resets it to NORMAL
        engine.clearShake(1)
        assertEquals(ArrowStatus.NORMAL, engine.state.arrows.first { it.arrow.id == 1 }.status)

        engine.updateHints(5)
        assertEquals(5, engine.state.hintsRemaining)
        engine.useHint()
        assertNotNull(engine.state.activeHintArrowId)
        engine.clearActiveHint()
        assertNull(engine.state.activeHintArrowId)
    }

    @Test
    fun testActionsIgnoredAfterGameOverAndCompletion() {
        val engine = GameEngine(collisionEngine)
        val blockedLevel = com.arrowjam.domain.model.Level(
            id = 998,
            name = "Blocked",
            difficulty = "Easy",
            width = 5,
            height = 5,
            arrows = listOf(
                Arrow(1, GridPosition(2, 0), 2, Direction.RIGHT),
                Arrow(2, GridPosition(2, 3), 2, Direction.UP)
            )
        )
        engine.loadLevel(blockedLevel, hintsRemaining = 3)

        // Exhaust all 3 lives on blocked arrow 1
        repeat(2) {
            assertTrue(engine.tap(GridPosition(2, 0)) is GameAction.ArrowBlocked)
            engine.clearShake(1)
        }
        assertEquals(GameAction.GameOver, engine.tap(GridPosition(2, 0)))
        assertEquals(GameStatus.GAME_OVER, engine.state.status)

        // Taps and hints are ignored after GAME_OVER
        assertEquals(GameAction.InvalidTap, engine.tap(GridPosition(2, 3)))
        assertNull(engine.useHint())
        assertNull(engine.triggerDirectHint())

        // Restarting recovers into PLAYING
        val restarted = engine.restart(hintsRemaining = 2)
        assertEquals(GameStatus.PLAYING, restarted.status)
        assertEquals(3, restarted.livesRemaining)
    }
}

