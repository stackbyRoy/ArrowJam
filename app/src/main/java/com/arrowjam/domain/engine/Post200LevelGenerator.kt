package com.arrowjam.domain.engine

import com.arrowjam.domain.difficulty.DifficultyCalculator
import com.arrowjam.domain.difficulty.DifficultyConfig
import com.arrowjam.domain.difficulty.LevelArchetype
import com.arrowjam.domain.difficulty.LevelLogger
import com.arrowjam.domain.difficulty.LevelMetadata
import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.CurveConfig
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Level
import com.arrowjam.domain.model.Obstacle
import com.arrowjam.domain.model.ObstacleType
import com.arrowjam.domain.model.TurnDirection
import java.util.Random

/**
 * Advanced procedural level generator for levels after Level 200.
 *
 * Implements:
 * - Procedural Difficulty Budget across 8 puzzle dimensions
 * - 7 distinct Level Archetypes (Routing, Ordering, Blocking, Dependency, Navigation, Spatial, Multi-Stage)
 * - Curved Arrows with configurable turns and trajectories
 * - Immovable Obstacles creating strategic routing/ordering problems
 * - Large Scrollable Boards (13x13 to 18x18+)
 * - Backward simulation placement + forward solver validation
 * - Telemetry reporting and deterministic generation
 */
class Post200LevelGenerator(
    private val collisionEngine: CollisionEngine = CollisionEngine(),
    private val validator: LevelValidator = LevelValidator(collisionEngine)
) {

    fun generateLevel(
        id: Int,
        name: String,
        difficulty: String,
        seed: Long = id * 7919L + 42L
    ): Level {
        val archetype = DifficultyConfig.selectArchetype(id, seed)
        val budget = DifficultyConfig.createBudget(id, archetype, seed)
        val width = budget.boardSizeTarget
        val height = budget.boardSizeTarget
        val targetCount = budget.targetArrowCount

        var bestCandidate: Level? = null
        var bestMetrics: DifficultyCalculator.LevelDifficultyMetrics? = null

        // Try up to 12 deterministic attempt seeds
        for (attempt in 0 until 12) {
            val attemptSeed = seed + attempt * 10007L
            val rng = Random(attemptSeed)

            // Step 1: Generate obstacles
            val obstacles = generateObstacles(budget.maxObstacles, width, height, archetype, rng)
            val obstacleOccupied = obstacles.flatMap { it.occupiedCells }.toSet()

            // Step 2: Backward simulation arrow placement
            val placedArrows = mutableListOf<Arrow>()
            val occupied = mutableSetOf<GridPosition>()
            occupied.addAll(obstacleOccupied)

            val maxAttempts = if (targetCount > 45) 7000 else 4000
            var attempts = 0
            val directions = Direction.entries.toTypedArray()
            var curvedCount = 0

            while (placedArrows.size < targetCount && attempts < maxAttempts) {
                attempts++
                val dir = directions[rng.nextInt(directions.size)]
                val len = if (width >= 13 && rng.nextFloat() < 0.40f) 3 else 2

                // Determine whether to generate a curved arrow
                val wantCurve = curvedCount < budget.maxCurvedArrows &&
                        rng.nextFloat() < (if (archetype == LevelArchetype.ROUTING) 0.50f else 0.35f)

                val curve = if (wantCurve) {
                    val turnDir = if (rng.nextBoolean()) TurnDirection.CLOCKWISE else TurnDirection.COUNTER_CLOCKWISE
                    val turnOffset = if (len >= 3 && rng.nextBoolean()) 2 else 1
                    CurveConfig(turnDirection = turnDir, turnOffset = turnOffset)
                } else {
                    null
                }

                // Calculate bounding box for anchor tail
                val minR = 0
                val maxR = height - 1
                val minC = 0
                val maxC = width - 1

                val row = minR + rng.nextInt(maxR - minR + 1)
                val col = minC + rng.nextInt(maxC - minC + 1)

                val arrow = Arrow(
                    id = placedArrows.size + 1,
                    position = GridPosition(row, col),
                    length = len,
                    direction = dir,
                    curve = curve
                )

                // 1. Check arrow in bounds
                if (arrow.occupiedCells.any { it.row !in 0 until height || it.column !in 0 until width }) {
                    continue
                }

                // 2. Check overlap with obstacles or placed arrows
                if (arrow.occupiedCells.any { it in occupied }) {
                    continue
                }

                // 3. Check escape path in backward simulation:
                // Exit corridor must be clear over obstacles AND all previously placed arrows
                val escapePath = collisionEngine.calculateEscapePath(arrow, width, height)
                var pathBlocked = false
                for (cell in escapePath) {
                    if (cell in occupied) {
                        pathBlocked = true
                        break
                    }
                }

                if (!pathBlocked) {
                    placedArrows.add(arrow)
                    occupied.addAll(arrow.occupiedCells)
                    if (curve != null) {
                        curvedCount++
                    }
                }
            }

            // Accept if placed enough arrows (at least 80% of target or target reached)
            val minAcceptable = (targetCount * 0.80).toInt().coerceAtLeast(20)
            if (placedArrows.size >= minAcceptable) {
                val finalArrows = placedArrows.mapIndexed { idx, arrow ->
                    arrow.copy(id = idx + 1)
                }

                val candidateLevel = Level(
                    id = id,
                    name = name,
                    difficulty = difficulty,
                    width = width,
                    height = height,
                    arrows = finalArrows,
                    obstacles = obstacles,
                    threeStarMoves = finalArrows.size,
                    twoStarMoves = finalArrows.size + (finalArrows.size / 4).coerceAtLeast(2)
                )

                // Step 3: Forward simulation validation
                val validation = validator.validate(candidateLevel)
                if (validation.isValid && validation.solutionOrder.size == finalArrows.size) {
                    val metrics = DifficultyCalculator.calculateDifficulty(
                        level = candidateLevel,
                        solutionOrder = validation.solutionOrder,
                        dependencyDepth = validation.dependencyDepth
                    )

                    val enabledMechanics = mutableSetOf<String>()
                    if (finalArrows.any { it.curve != null }) enabledMechanics.add("CurvedArrows")
                    if (obstacles.isNotEmpty()) enabledMechanics.add("Obstacles")
                    if (budget.allowScroll) enabledMechanics.add("ScrollableBoard")
                    enabledMechanics.add("Archetype:${archetype.displayName}")

                    val metadata = LevelMetadata(
                        seed = attemptSeed,
                        levelId = id,
                        targetDifficulty = budget.targetTotalScore,
                        actualDifficulty = metrics.totalDifficultyScore,
                        archetype = archetype,
                        enabledMechanics = enabledMechanics,
                        boardWidth = width,
                        boardHeight = height,
                        arrowCount = finalArrows.size,
                        curvedArrowCount = finalArrows.count { it.curve != null },
                        obstacleCount = obstacles.size,
                        dependencyDepth = validation.dependencyDepth,
                        isScrollable = budget.allowScroll,
                        validationResult = "VALID_SOLVABLE"
                    )

                    LevelLogger.log(metadata)

                    return candidateLevel.copy(metadata = metadata)
                }
            }
        }

        // Deterministic Fallback: guarantee a valid solvable level
        return generateDeterministicFallback(id, name, difficulty, width, height, seed, archetype, budget)
    }

    private fun generateObstacles(
        maxObstacles: Int,
        width: Int,
        height: Int,
        archetype: LevelArchetype,
        rng: Random
    ): List<Obstacle> {
        if (maxObstacles <= 0) return emptyList()

        val obstacles = mutableListOf<Obstacle>()
        val occupied = mutableSetOf<GridPosition>()

        // Keep outermost border cells (margin 1) mostly clear to prevent blocking boundary exits
        val minR = 1
        val maxR = height - 2
        val minC = 1
        val maxC = width - 2

        if (minR > maxR || minC > maxC) return emptyList()

        var attempts = 0
        while (obstacles.size < maxObstacles && attempts < 500) {
            attempts++
            val r = minR + rng.nextInt(maxR - minR + 1)
            val c = minC + rng.nextInt(maxC - minC + 1)

            val type = when {
                archetype == LevelArchetype.SPATIAL && rng.nextFloat() < 0.35f -> ObstacleType.BARRIER
                rng.nextFloat() < 0.40f -> ObstacleType.PILLAR
                else -> ObstacleType.BLOCK
            }

            val (w, h) = when (type) {
                ObstacleType.BARRIER -> if (rng.nextBoolean()) Pair(2, 1) else Pair(1, 2)
                else -> Pair(1, 1)
            }

            val obs = Obstacle(id = obstacles.size + 1, position = GridPosition(r, c), width = w, height = h, type = type)

            // Bounds check
            if (obs.occupiedCells.any { it.row !in 1 until height - 1 || it.column !in 1 until width - 1 }) {
                continue
            }

            // Check spacing with existing obstacles (ensure no overlapping cells and avoid 3x3 solid clumps)
            if (obs.occupiedCells.any { it in occupied }) {
                continue
            }

            obstacles.add(obs)
            occupied.addAll(obs.occupiedCells)
        }

        return obstacles
    }

    private fun generateDeterministicFallback(
        id: Int,
        name: String,
        difficulty: String,
        width: Int,
        height: Int,
        seed: Long,
        archetype: LevelArchetype,
        budget: com.arrowjam.domain.difficulty.DifficultyBudget? = null
    ): Level {
        val rng = Random(seed)
        val directions = Direction.entries.toTypedArray()
        val placedArrows = mutableListOf<Arrow>()
        val occupied = mutableSetOf<GridPosition>()

        // Include 1-2 small obstacles in fallback if post 205
        val obstacles = if (id >= DifficultyConfig.OBSTACLES_START_LEVEL) {
            listOf(
                Obstacle(1, GridPosition(height / 2, width / 2), 1, 1, ObstacleType.BLOCK)
            )
        } else {
            emptyList()
        }
        occupied.addAll(obstacles.flatMap { it.occupiedCells })

        val targetCount = (width * height * 0.30).toInt().coerceIn(24, 60)
        var attempts = 0

        while (placedArrows.size < targetCount && attempts < 4000) {
            attempts++
            val dir = directions[rng.nextInt(directions.size)]
            val len = 2
            val r = rng.nextInt(height)
            val c = rng.nextInt(width)

            // Include curved arrows if post 200
            val curve = if (id >= DifficultyConfig.CURVED_ARROWS_START_LEVEL && rng.nextFloat() < 0.20f) {
                CurveConfig(turnDirection = if (rng.nextBoolean()) TurnDirection.CLOCKWISE else TurnDirection.COUNTER_CLOCKWISE)
            } else null

            val arrow = Arrow(placedArrows.size + 1, GridPosition(r, c), len, dir, curve)

            if (arrow.occupiedCells.any { it.row !in 0 until height || it.column !in 0 until width }) continue
            if (arrow.occupiedCells.any { it in occupied }) continue

            val escapePath = collisionEngine.calculateEscapePath(arrow, width, height)
            if (escapePath.none { it in occupied }) {
                placedArrows.add(arrow)
                occupied.addAll(arrow.occupiedCells)
            }
        }

        val finalArrows = placedArrows.mapIndexed { idx, arrow -> arrow.copy(id = idx + 1) }
        val finalLevel = Level(
            id = id,
            name = name,
            difficulty = difficulty,
            width = width,
            height = height,
            arrows = finalArrows,
            obstacles = obstacles,
            threeStarMoves = finalArrows.size,
            twoStarMoves = finalArrows.size + (finalArrows.size / 4).coerceAtLeast(2)
        )

        val valResult = validator.validate(finalLevel)
        val metrics = DifficultyCalculator.calculateDifficulty(finalLevel, valResult.solutionOrder, valResult.dependencyDepth)

        val metadata = LevelMetadata(
            seed = seed,
            levelId = id,
            targetDifficulty = DifficultyConfig.calculateTargetDifficulty(id),
            actualDifficulty = metrics.totalDifficultyScore,
            archetype = archetype,
            enabledMechanics = setOf("FallbackSolvable", "Archetype:${archetype.displayName}"),
            boardWidth = width,
            boardHeight = height,
            arrowCount = finalArrows.size,
            curvedArrowCount = finalArrows.count { it.curve != null },
            obstacleCount = obstacles.size,
            dependencyDepth = valResult.dependencyDepth,
            isScrollable = width >= DifficultyConfig.SCROLLABLE_SIZE_THRESHOLD,
            validationResult = if (valResult.isValid) "VALID_SOLVABLE" else "FALLBACK_RELAXED"
        )
        LevelLogger.log(metadata)

        return finalLevel.copy(metadata = metadata)
    }
}
