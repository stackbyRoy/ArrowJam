package com.arrowjam.domain.engine

import com.arrowjam.domain.difficulty.DifficultyConfig
import com.arrowjam.domain.difficulty.LevelArchetype
import com.arrowjam.domain.level.LevelCatalog
import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.CurveConfig
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Level
import com.arrowjam.domain.model.Obstacle
import com.arrowjam.domain.model.ObstacleType
import com.arrowjam.domain.model.TurnDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdvancedPost200DifficultyTest {

    private val collisionEngine = CollisionEngine()
    private val validator = LevelValidator(collisionEngine)
    private val generator = LevelGenerator()

    @Test
    fun testCurvedArrowMovementAndEscape() {
        // Arrow at (2, 2), length 2, facing UP.
        // With CLOCKWISE turn at offset 2 (right after head):
        // Tail at (2, 2), Head at (1, 2).
        // Turn offset 2: escapes turning RIGHT (UP + CLOCKWISE = RIGHT)
        val curvedArrow = Arrow(
            id = 1,
            position = GridPosition(2, 2),
            length = 2,
            direction = Direction.UP,
            curve = CurveConfig(turnDirection = TurnDirection.CLOCKWISE, turnOffset = 2)
        )
        val path = collisionEngine.calculateEscapePath(curvedArrow, boardWidth = 6, boardHeight = 6)
        assertTrue("Curved escape path should not be empty", path.isNotEmpty())

        // First step in path turns RIGHT from head (1, 2) -> (1, 3)
        assertEquals(GridPosition(1, 3), path[0])
        assertEquals(GridPosition(1, 4), path[1])
        assertEquals(GridPosition(1, 5), path[2])

        // Place a blocking arrow at (1, 4) in the curved path
        val blockingArrow = Arrow(id = 2, position = GridPosition(1, 4), length = 2, direction = Direction.DOWN)
        val state1 = ArrowState(curvedArrow)
        val state2 = ArrowState(blockingArrow)

        assertFalse(
            "Curved arrow should be blocked by arrow at (1, 4)",
            collisionEngine.canEscape(state1, listOf(state1, state2), 6, 6)
        )

        // When blocker escapes, curved arrow can escape
        val state2Escaping = state2.copy(status = ArrowStatus.ESCAPING)
        assertTrue(
            "Curved arrow should escape when blocker is ESCAPING",
            collisionEngine.canEscape(state1, listOf(state1, state2Escaping), 6, 6)
        )
    }

    @Test
    fun testObstacleBlocksArrowEscape() {
        val arrow = Arrow(1, GridPosition(3, 1), length = 2, direction = Direction.RIGHT)
        val obstacle = Obstacle(1, GridPosition(3, 4), width = 1, height = 1, type = ObstacleType.BLOCK)
        val state = ArrowState(arrow)

        // Without obstacle, arrow can escape
        assertTrue(
            "Arrow should escape without obstacle",
            collisionEngine.canEscape(state, listOf(state), 6, 6, emptyList())
        )

        // With obstacle in escape path, arrow is blocked
        assertFalse(
            "Arrow should be blocked by obstacle in its path",
            collisionEngine.canEscape(state, listOf(state), 6, 6, listOf(obstacle))
        )
    }

    @Test
    fun testDeterministicGeneration() {
        val levelA = generator.generateLevel(201, "Level 201", "Legend", 12, 12, 40, seed = 123456L)
        val levelB = generator.generateLevel(201, "Level 201", "Legend", 12, 12, 40, seed = 123456L)

        assertEquals("Same seed must produce identical arrow count", levelA.arrows.size, levelB.arrows.size)
        assertEquals("Same seed must produce identical obstacle count", levelA.obstacles.size, levelB.obstacles.size)
        assertEquals("Same seed must produce identical width", levelA.width, levelB.width)
        for (i in levelA.arrows.indices) {
            assertEquals("Arrow $i must match", levelA.arrows[i], levelB.arrows[i])
        }
    }

    @Test
    fun testLevelsAround200() {
        // Levels 201..205
        for (id in 201..205) {
            val level = LevelCatalog.getLevel(id)
            assertNotNull("Level $id should generate", level)
            assertEquals(id, level!!.id)
            assertTrue("Level $id should have arrows", level.arrows.isNotEmpty())

            val result = validator.validate(level)
            assertTrue("Level $id must be valid: ${result.errorMessage}", result.isValid)
            assertEquals("All arrows must be solved in Level $id", level.arrows.size, result.solutionOrder.size)

            assertNotNull("Post-200 level should have telemetry metadata", level.metadata)
            assertEquals(id, level.metadata?.levelId)
            assertTrue("Actual difficulty should be > 3.0", (level.metadata?.actualDifficulty ?: 0f) > 3.0f)
        }
    }

    @Test
    fun testLevelsAround250() {
        // Levels 248..252
        for (id in 248..252) {
            val level = LevelCatalog.getLevel(id)
            assertNotNull("Level $id should generate", level)
            val result = validator.validate(level!!)
            assertTrue("Level $id must be valid: ${result.errorMessage}", result.isValid)
            assertEquals(level.arrows.size, result.solutionOrder.size)

            // Should have obstacles and curved arrows enabled
            val hasObstaclesOrCurves = level.obstacles.isNotEmpty() || level.arrows.any { it.curve != null }
            assertTrue("Level $id around 250 should have obstacles or curved arrows", hasObstaclesOrCurves)
        }
    }

    @Test
    fun testLevelsAround300() {
        // Levels 298..302
        for (id in 298..302) {
            val level = LevelCatalog.getLevel(id)
            assertNotNull("Level $id should generate", level)
            val result = validator.validate(level!!)
            assertTrue("Level $id must be valid: ${result.errorMessage}", result.isValid)
            assertEquals(level.arrows.size, result.solutionOrder.size)
            assertTrue("Level $id board size should be >= 13", level.width >= 13)
            assertTrue("Level $id should have dependency depth >= 3", result.dependencyDepth >= 3)
        }
    }

    @Test
    fun testLargeBatchPost300Levels() {
        // Sample across various ranges: 305, 315, 330, 350, 375, 400, 450, 500
        val sampleLevels = listOf(305, 315, 330, 350, 375, 400, 450, 500)
        for (id in sampleLevels) {
            val level = LevelCatalog.getLevel(id)
            assertNotNull("Post-300 Level $id should generate", level)
            val result = validator.validate(level!!)
            assertTrue("Post-300 Level $id must be solvable: ${result.errorMessage}", result.isValid)
            assertEquals(
                "Solution order size must match arrow count for Level $id",
                level.arrows.size,
                result.solutionOrder.size
            )
            assertNotNull("Metadata must be present for Level $id", level.metadata)
            assertTrue("Target difficulty should scale above 7.0 for Level $id", level.metadata!!.targetDifficulty >= 7.0f)
        }
    }

    @Test
    fun testOldLevels1To200RemainStable() {
        // Levels 1-9 (handcrafted) and sample generated levels below 200
        val checkLevels = listOf(1, 2, 5, 8, 10, 50, 100, 150, 200)
        for (id in checkLevels) {
            val level = LevelCatalog.getLevel(id)
            assertNotNull("Level $id should exist", level)
            val result = validator.validate(level!!)
            assertTrue("Level $id must be valid: ${result.errorMessage}", result.isValid)
            assertEquals(level.arrows.size, result.solutionOrder.size)

            // Pre-200 levels should have NO obstacles and NO curved arrows
            assertTrue("Level $id should not have obstacles", level.obstacles.isEmpty())
            assertTrue("Level $id should not have curved arrows", level.arrows.all { it.curve == null })
        }
    }

    @Test
    fun testDifficultyBudgetScalingAndArchetypes() {
        val diff201 = DifficultyConfig.calculateTargetDifficulty(201)
        val diff250 = DifficultyConfig.calculateTargetDifficulty(250)
        val diff300 = DifficultyConfig.calculateTargetDifficulty(300)
        val diff400 = DifficultyConfig.calculateTargetDifficulty(400)

        assertTrue("Difficulty must increase from 201 to 250", diff250 > diff201)
        assertTrue("Difficulty must increase from 250 to 300", diff300 > diff250)
        assertTrue("Difficulty must increase from 300 to 400", diff400 > diff300)

        // Verify archetypes generate appropriate budget parameters
        val routingBudget = DifficultyConfig.createBudget(250, LevelArchetype.ROUTING, 42L)
        val blockingBudget = DifficultyConfig.createBudget(250, LevelArchetype.BLOCKING, 42L)
        val navBudget = DifficultyConfig.createBudget(250, LevelArchetype.NAVIGATION, 42L)

        assertTrue("Routing archetype should prioritize curved arrows", routingBudget.maxCurvedArrows > 0)
        assertTrue("Navigation archetype should have large board", navBudget.boardSizeTarget >= 13)
        assertTrue("Blocking archetype should have high density weight", blockingBudget.arrowDensityWeight >= 1.5f)
    }

    @Test
    fun testCoordinateMappingIndependentOfPanOffset() {
        val cellSize = 50f
        val originX = 100f
        val originY = 100f
        val panOffsetX = -80f
        val panOffsetY = -40f

        // Point clicked on screen at (220, 260)
        val clickScreenX = 220f
        val clickScreenY = 260f

        // World coordinates mapped by subtracting origin and panOffset
        val worldRelX = clickScreenX - (originX + panOffsetX)
        val worldRelY = clickScreenY - (originY + panOffsetY)

        val col = (worldRelX / cellSize).toInt()
        val row = (worldRelY / cellSize).toInt()

        // 220 - (100 - 80) = 200 -> 200 / 50 = 4
        // 260 - (100 - 40) = 200 -> 200 / 50 = 4
        assertEquals(4, col)
        assertEquals(4, row)

        val gridPos = GridPosition(row, col)
        assertEquals(GridPosition(4, 4), gridPos)

        // Collision logic takes this GridPosition and is completely agnostic of panOffset!
        val arrow = Arrow(1, GridPosition(4, 4), length = 2, direction = Direction.RIGHT)
        assertTrue(arrow.occupiedCells.contains(gridPos))
    }

    @Test
    fun testPost200LevelPlayableEndToEndWithGameEngine() {
        val level = LevelCatalog.getLevel(250)!!
        val validation = validator.validate(level)
        assertTrue("Level 250 must be valid: ${validation.errorMessage}", validation.isValid)

        val engine = GameEngine(collisionEngine)
        engine.loadLevel(level)
        assertEquals(level.metadata, engine.state.metadata)
        assertEquals(level.obstacles, engine.state.obstacles)
        assertEquals(
            level.width >= DifficultyConfig.SCROLLABLE_SIZE_THRESHOLD,
            engine.state.isScrollable
        )

        validation.solutionOrder.forEachIndexed { index, arrowId ->
            val arrow = level.arrows.first { it.id == arrowId }
            val tapAction = engine.tap(arrow.position)
            assertTrue("Step $index arrow $arrowId should escape", tapAction is GameAction.ArrowEscaping)
            val completeAction = engine.completeEscape(arrowId)
            if (index == validation.solutionOrder.lastIndex) {
                assertEquals(GameAction.LevelCompleted, completeAction)
            }
        }

        assertTrue(engine.isComplete())
        assertEquals(3, engine.state.calculatedStars)
    }
}
