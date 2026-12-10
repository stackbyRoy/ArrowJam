package com.arrowjam.domain.level

import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Level
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight level metadata used to populate level selection grids.
 */
data class LevelSummary(
    val id: Int,
    val name: String,
    val difficulty: String
)

/**
 * Central catalog providing handcrafted tutorial levels (1–9), baseline procedural stages (10–200),
 * and post-200 procedural levels with in-memory caching.
 */
object LevelCatalog {

    const val totalLevels: Int = 100

    private val generator = com.arrowjam.domain.engine.LevelGenerator()
    private val levelCache = ConcurrentHashMap<Int, Level>()

    /**
     * Blueprint parameters for generating a procedural level up to level 200.
     */
    data class LevelSpec(
        val id: Int,
        val name: String,
        val difficulty: String,
        val width: Int,
        val height: Int,
        val count: Int
    )

    private val specs = listOf(
        // Tier 1: Beginner (Levels 10-15)
        LevelSpec(10, "Woven Tapestry", "Beginner", 6, 6, 7),
        LevelSpec(11, "The Compass", "Beginner", 6, 6, 7),
        LevelSpec(12, "Zig Zag", "Beginner", 6, 6, 8),
        LevelSpec(13, "Crossroads II", "Beginner", 6, 6, 8),
        LevelSpec(14, "Quad Lock", "Beginner", 6, 6, 8),
        LevelSpec(15, "First Steps", "Beginner", 6, 6, 8),

        // Tier 2: Easy (Levels 16-35)
        LevelSpec(16, "Dual Pathway", "Easy", 6, 6, 9),
        LevelSpec(17, "The Turnstile", "Easy", 6, 6, 9),
        LevelSpec(18, "Orbit", "Easy", 6, 6, 9),
        LevelSpec(19, "Cascade", "Easy", 6, 6, 10),
        LevelSpec(20, "Cornerstone", "Easy", 6, 6, 10),
        LevelSpec(21, "Windmill", "Easy", 7, 7, 10),
        LevelSpec(22, "Twin Corridors", "Easy", 7, 7, 10),
        LevelSpec(23, "Perimeter Sweep", "Easy", 7, 7, 11),
        LevelSpec(24, "Traffic Flow", "Easy", 7, 7, 11),
        LevelSpec(25, "Switchback", "Easy", 7, 7, 11),
        LevelSpec(26, "The Lattice", "Easy", 7, 7, 12),
        LevelSpec(27, "Braid", "Easy", 7, 7, 12),
        LevelSpec(28, "Parallel Run", "Easy", 7, 7, 12),
        LevelSpec(29, "Checkered Escape", "Easy", 7, 7, 13),
        LevelSpec(30, "Spiral In", "Easy", 7, 7, 13),
        LevelSpec(31, "Confluence", "Easy", 7, 7, 13),
        LevelSpec(32, "Double Helix", "Easy", 7, 7, 13),
        LevelSpec(33, "Centrifuge", "Easy", 7, 7, 14),
        LevelSpec(34, "Tidal Wave", "Easy", 7, 7, 14),
        LevelSpec(35, "Gateway", "Easy", 7, 7, 14),

        // Tier 3: Medium (Levels 36-60)
        LevelSpec(36, "The Labyrinth", "Medium", 7, 7, 15),
        LevelSpec(37, "Nexus", "Medium", 7, 7, 15),
        LevelSpec(38, "Roundabout", "Medium", 7, 7, 15),
        LevelSpec(39, "Crossfire", "Medium", 7, 7, 16),
        LevelSpec(40, "Vortex", "Medium", 8, 8, 16),
        LevelSpec(41, "Pinwheel Matrix", "Medium", 8, 8, 16),
        LevelSpec(42, "The Citadel", "Medium", 8, 8, 17),
        LevelSpec(43, "Prism", "Medium", 8, 8, 17),
        LevelSpec(44, "Circuitry", "Medium", 8, 8, 17),
        LevelSpec(45, "Chamber", "Medium", 8, 8, 18),
        LevelSpec(46, "Mirage", "Medium", 8, 8, 18),
        LevelSpec(47, "Overpass", "Medium", 8, 8, 18),
        LevelSpec(48, "The Gridlock", "Medium", 8, 8, 19),
        LevelSpec(49, "Eclipse", "Medium", 8, 8, 19),
        LevelSpec(50, "Centurion", "Medium", 8, 8, 19),
        LevelSpec(51, "Constellation", "Medium", 8, 8, 20),
        LevelSpec(52, "Riptide", "Medium", 8, 8, 20),
        LevelSpec(53, "Synapse", "Medium", 8, 8, 20),
        LevelSpec(54, "Monolith", "Medium", 8, 8, 21),
        LevelSpec(55, "Catalyst", "Medium", 8, 8, 21),
        LevelSpec(56, "Hourglass", "Medium", 8, 8, 21),
        LevelSpec(57, "Ironclad", "Medium", 8, 8, 22),
        LevelSpec(58, "Helix Cluster", "Medium", 8, 8, 22),
        LevelSpec(59, "Coriolis", "Medium", 8, 8, 22),
        LevelSpec(60, "Meridian", "Medium", 8, 8, 23),

        // Tier 4: Hard (Levels 61-85)
        LevelSpec(61, "Supernova", "Hard", 8, 8, 23),
        LevelSpec(62, "Pandora", "Hard", 8, 8, 24),
        LevelSpec(63, "Hyperdrive", "Hard", 8, 8, 24),
        LevelSpec(64, "Entanglement", "Hard", 8, 8, 25),
        LevelSpec(65, "Quicksilver", "Hard", 8, 8, 25),
        LevelSpec(66, "Valkyrie", "Hard", 8, 8, 25),
        LevelSpec(67, "Obsidian", "Hard", 9, 9, 26),
        LevelSpec(68, "Aegis", "Hard", 9, 9, 26),
        LevelSpec(69, "Ouroboros", "Hard", 9, 9, 27),
        LevelSpec(70, "Charybdis", "Hard", 9, 9, 27),
        LevelSpec(71, "Titan's Gate", "Hard", 9, 9, 28),
        LevelSpec(72, "Starlight", "Hard", 9, 9, 28),
        LevelSpec(73, "Singularity", "Hard", 9, 9, 29),
        LevelSpec(74, "Bermuda", "Hard", 9, 9, 29),
        LevelSpec(75, "Chronos", "Hard", 9, 9, 30),
        LevelSpec(76, "Deep Space", "Hard", 9, 9, 30),
        LevelSpec(77, "Fractal Jam", "Hard", 9, 9, 31),
        LevelSpec(78, "Leviathan", "Hard", 9, 9, 31),
        LevelSpec(79, "Prometheus", "Hard", 9, 9, 32),
        LevelSpec(80, "Zenith", "Hard", 9, 9, 32),
        LevelSpec(81, "Quantum Lock", "Hard", 9, 9, 33),
        LevelSpec(82, "Apex", "Hard", 9, 9, 33),
        LevelSpec(83, "Dark Matter", "Hard", 9, 9, 34),
        LevelSpec(84, "Equinox", "Hard", 9, 9, 34),
        LevelSpec(85, "Gordian Knot", "Hard", 9, 9, 35),

        // Tier 5: Master / Expert (Levels 86-100)
        LevelSpec(86, "Grand Master", "Master", 9, 9, 35),
        LevelSpec(87, "Infinite Loop", "Master", 9, 9, 36),
        LevelSpec(88, "Nebula Storm", "Master", 9, 9, 36),
        LevelSpec(89, "Tesseract", "Master", 10, 10, 36),
        LevelSpec(90, "Omniverse", "Master", 10, 10, 37),
        LevelSpec(91, "Cosmic Web", "Master", 10, 10, 37),
        LevelSpec(92, "Colosseum", "Master", 10, 10, 38),
        LevelSpec(93, "Abyssal Gate", "Master", 10, 10, 38),
        LevelSpec(94, "Stargate", "Master", 10, 10, 39),
        LevelSpec(95, "Apocalypse", "Master", 10, 10, 39),
        LevelSpec(96, "Infinity Engine", "Master", 10, 10, 40),
        LevelSpec(97, "Valhalla", "Master", 10, 10, 40),
        LevelSpec(98, "Event Horizon", "Master", 10, 10, 41),
        LevelSpec(99, "The Final Jam", "Master", 10, 10, 42),
        LevelSpec(100, "Arrow Ascendant", "Master", 10, 10, 42)
    )

    private val specMap by lazy { specs.associateBy { it.id } }

    private val NAME_PREFIXES = listOf(
        "Apex", "Cosmic", "Vortex", "Quantum", "Hyper", "Astral", "Temporal", "Eclipse",
        "Chrono", "Zero", "Nexus", "Vector", "Matrix", "Aether", "Zenith", "Omega",
        "Phantom", "Singularity", "Infinity", "Solar", "Nova", "Titan", "Specter", "Abyssal"
    )

    private val NAME_SUFFIXES = listOf(
        "Labyrinth", "Gridlock", "Braid", "Web", "Corridor", "Vortex", "Convergence",
        "Enigma", "Paradox", "Spiral", "Horizon", "Ascent", "Sanctuary", "Bastion",
        "Circuit", "Frontier", "Abyss", "Cascade", "Nexus", "Core", "Spire", "Domain"
    )

    /**
     * Computes deterministic level specifications (difficulty tier, board dimensions, target count, and name)
     * for procedural levels beyond the base 100 catalog.
     */
    fun getDynamicLevelSpec(id: Int): LevelSpec {
        val difficulty = when {
            id <= 130 -> "Master"
            id <= 170 -> "Grandmaster"
            id <= 200 -> "Grandmaster"
            id <= 250 -> "Legend"
            id <= 300 -> "Mythic"
            else -> "Ascendant"
        }

        // Grid size: 10x10 for 101-140, 11x11 for 141-220, 12x12 for 221+
        val size = when {
            id < 140 -> 10
            id < 220 -> 11
            else -> 12
        }

        // Arrow count: scales gradually from 43 upwards
        val maxCountForBoard = (size * size * 0.44).toInt()
        val scaledCount = 42 + ((id - 100) * 0.22).toInt()
        val count = scaledCount.coerceAtMost(maxCountForBoard)

        // Deterministic procedural name
        val prefix = NAME_PREFIXES[((id * 17) % NAME_PREFIXES.size).coerceAtLeast(0)]
        val suffix = NAME_SUFFIXES[((id * 31) % NAME_SUFFIXES.size).coerceAtLeast(0)]
        val name = "$prefix $suffix"

        return LevelSpec(
            id = id,
            name = name,
            difficulty = difficulty,
            width = size,
            height = size,
            count = count
        )
    }

    /** Summaries for the base 100 catalog levels (levels 1–9 handcrafted, 10–100 procedural). */
    val base100Summaries: List<LevelSummary> = listOf(
        LevelSummary(1, "First Flight", "Tutorial"),
        LevelSummary(2, "The Crossroads", "Tutorial"),
        LevelSummary(3, "Trio Unblock", "Beginner"),
        LevelSummary(4, "Four Corners", "Beginner"),
        LevelSummary(5, "Dual Exits", "Easy"),
        LevelSummary(6, "The Comb", "Easy"),
        LevelSummary(7, "Interlock", "Medium"),
        LevelSummary(8, "Pinwheel", "Medium"),
        LevelSummary(9, "Snake Bite", "Medium")
    ) + specs.map { LevelSummary(it.id, it.name, it.difficulty) }

    /**
     * Returns level summaries for levels `1..maxLevels`.
     */
    fun getAllLevelSummaries(maxLevels: Int = totalLevels): List<LevelSummary> {
        if (maxLevels <= totalLevels) {
            return base100Summaries.take(maxLevels)
        }
        val extra = (101..maxLevels).map { id ->
            val spec = getDynamicLevelSpec(id)
            LevelSummary(spec.id, spec.name, spec.difficulty)
        }
        return base100Summaries + extra
    }

    /** Summaries for the base 100 catalog levels. */
    val allLevelSummaries: List<LevelSummary>
        get() = base100Summaries

    /**
     * Returns the [Level] for [id], clamping IDs below 1 to level 1 and caching generated boards.
     */
    fun getLevel(id: Int): Level? {
        if (id < 1) return getLevel(1)
        return levelCache.getOrPut(id) {
            val handcrafted = getHandcraftedLevel(id)
            if (handcrafted != null) {
                handcrafted
            } else {
                val spec = specMap[id] ?: getDynamicLevelSpec(id)
                generator.generateLevel(
                    id = spec.id,
                    name = spec.name,
                    difficulty = spec.difficulty,
                    width = spec.width,
                    height = spec.height,
                    targetCount = spec.count,
                    seed = spec.id * 7919L + 42L
                )
            }
        }
    }

    /** Materializes and returns all base 100 catalog levels. */
    val levels: List<Level>
        get() = (1..totalLevels).mapNotNull { getLevel(it) }

    private fun getHandcraftedLevel(id: Int): Level? {
        return when (id) {
            1 -> Level(
                id = 1,
                name = "First Flight",
                difficulty = "Tutorial",
                width = 5,
                height = 5,
                arrows = listOf(
                    Arrow(1, GridPosition(2, 1), length = 3, Direction.RIGHT)
                ),
                threeStarMoves = 1,
                twoStarMoves = 2,
                tutorialText = "Tap the arrow to let it escape"
            )
            2 -> Level(
                id = 2,
                name = "The Crossroads",
                difficulty = "Tutorial",
                width = 5,
                height = 5,
                arrows = listOf(
                    Arrow(1, GridPosition(2, 1), length = 3, Direction.RIGHT),
                    Arrow(2, GridPosition(4, 4), length = 3, Direction.UP)
                ),
                threeStarMoves = 2,
                twoStarMoves = 3,
                tutorialText = "Clear the blocking arrow first"
            )
            3 -> Level(
                id = 3,
                name = "Trio Unblock",
                difficulty = "Beginner",
                width = 5,
                height = 5,
                arrows = listOf(
                    Arrow(1, GridPosition(0, 2), length = 2, Direction.DOWN),
                    Arrow(2, GridPosition(2, 0), length = 2, Direction.RIGHT),
                    Arrow(3, GridPosition(4, 3), length = 2, Direction.UP)
                ),
                threeStarMoves = 3,
                twoStarMoves = 4
            )
            4 -> Level(
                id = 4,
                name = "Four Corners",
                difficulty = "Beginner",
                width = 6,
                height = 6,
                arrows = listOf(
                    Arrow(1, GridPosition(1, 1), length = 3, Direction.RIGHT),
                    Arrow(2, GridPosition(1, 4), length = 3, Direction.DOWN),
                    Arrow(3, GridPosition(4, 4), length = 3, Direction.LEFT),
                    Arrow(4, GridPosition(4, 1), length = 2, Direction.DOWN)
                ),
                threeStarMoves = 4,
                twoStarMoves = 5
            )
            5 -> Level(
                id = 5,
                name = "Dual Exits",
                difficulty = "Easy",
                width = 6,
                height = 6,
                arrows = listOf(
                    Arrow(1, GridPosition(1, 0), length = 2, Direction.RIGHT),
                    Arrow(2, GridPosition(1, 3), length = 2, Direction.RIGHT),
                    Arrow(3, GridPosition(2, 5), length = 3, Direction.DOWN),
                    Arrow(4, GridPosition(5, 2), length = 2, Direction.UP),
                    Arrow(5, GridPosition(4, 0), length = 2, Direction.UP)
                ),
                threeStarMoves = 5,
                twoStarMoves = 6
            )
            6 -> Level(
                id = 6,
                name = "The Comb",
                difficulty = "Easy",
                width = 6,
                height = 6,
                arrows = listOf(
                    Arrow(1, GridPosition(1, 1), length = 2, Direction.DOWN),
                    Arrow(2, GridPosition(1, 3), length = 2, Direction.DOWN),
                    Arrow(3, GridPosition(3, 0), length = 4, Direction.RIGHT),
                    Arrow(4, GridPosition(5, 4), length = 2, Direction.UP),
                    Arrow(5, GridPosition(5, 2), length = 2, Direction.UP),
                    Arrow(6, GridPosition(0, 4), length = 2, Direction.LEFT)
                ),
                threeStarMoves = 6,
                twoStarMoves = 8
            )
            7 -> Level(
                id = 7,
                name = "Interlock",
                difficulty = "Medium",
                width = 7,
                height = 7,
                arrows = listOf(
                    Arrow(1, GridPosition(1, 1), length = 3, Direction.RIGHT),
                    Arrow(2, GridPosition(2, 4), length = 3, Direction.DOWN),
                    Arrow(3, GridPosition(5, 3), length = 3, Direction.LEFT),
                    Arrow(4, GridPosition(4, 1), length = 3, Direction.UP),
                    Arrow(5, GridPosition(0, 5), length = 2, Direction.DOWN),
                    Arrow(6, GridPosition(6, 1), length = 2, Direction.RIGHT),
                    Arrow(7, GridPosition(3, 5), length = 2, Direction.RIGHT),
                    Arrow(8, GridPosition(2, 0), length = 2, Direction.UP)
                ),
                threeStarMoves = 8,
                twoStarMoves = 10
            )
            8 -> Level(
                id = 8,
                name = "Pinwheel",
                difficulty = "Medium",
                width = 7,
                height = 7,
                arrows = listOf(
                    Arrow(1, GridPosition(2, 2), length = 2, Direction.UP),
                    Arrow(2, GridPosition(2, 4), length = 2, Direction.RIGHT),
                    Arrow(3, GridPosition(4, 4), length = 2, Direction.DOWN),
                    Arrow(4, GridPosition(4, 2), length = 2, Direction.LEFT),
                    Arrow(5, GridPosition(1, 3), length = 2, Direction.RIGHT),
                    Arrow(6, GridPosition(3, 5), length = 2, Direction.DOWN),
                    Arrow(7, GridPosition(5, 3), length = 2, Direction.LEFT),
                    Arrow(8, GridPosition(3, 1), length = 2, Direction.UP),
                    Arrow(9, GridPosition(0, 1), length = 2, Direction.LEFT),
                    Arrow(10, GridPosition(6, 5), length = 2, Direction.RIGHT)
                ),
                threeStarMoves = 10,
                twoStarMoves = 12
            )
            9 -> Level(
                id = 9,
                name = "Snake Bite",
                difficulty = "Medium",
                width = 7,
                height = 7,
                arrows = listOf(
                    Arrow(1, GridPosition(1, 1), length = 2, Direction.RIGHT),
                    Arrow(2, GridPosition(1, 4), length = 2, Direction.DOWN),
                    Arrow(3, GridPosition(3, 4), length = 2, Direction.LEFT),
                    Arrow(4, GridPosition(3, 2), length = 2, Direction.DOWN),
                    Arrow(5, GridPosition(5, 2), length = 2, Direction.RIGHT),
                    Arrow(6, GridPosition(5, 5), length = 2, Direction.UP),
                    Arrow(7, GridPosition(1, 3), length = 2, Direction.UP),
                    Arrow(8, GridPosition(6, 1), length = 2, Direction.LEFT),
                    Arrow(9, GridPosition(4, 0), length = 2, Direction.UP),
                    Arrow(10, GridPosition(2, 6), length = 2, Direction.DOWN),
                    Arrow(11, GridPosition(5, 4), length = 2, Direction.DOWN),
                    Arrow(12, GridPosition(0, 0), length = 2, Direction.RIGHT)
                ),
                threeStarMoves = 12,
                twoStarMoves = 15
            )
            else -> null
        }
    }
}
