package com.arrowjam.domain.difficulty

/**
 * Detailed generation and difficulty telemetry for a level.
 */
data class LevelMetadata(
    val seed: Long,
    val levelId: Int,
    val targetDifficulty: Float,
    val actualDifficulty: Float,
    val archetype: LevelArchetype,
    val enabledMechanics: Set<String>,
    val boardWidth: Int,
    val boardHeight: Int,
    val arrowCount: Int,
    val curvedArrowCount: Int,
    val obstacleCount: Int,
    val dependencyDepth: Int,
    val isScrollable: Boolean,
    val validationResult: String
) {
    /** Formats a multi-line generation summary suitable for Logcat or console inspection. */
    fun toDebugLog(): String {
        return buildString {
            appendLine("=== Level $levelId Generation Report ===")
            appendLine("Seed: $seed")
            appendLine("Archetype: ${archetype.displayName}")
            appendLine("Difficulty Target: %.2f | Actual: %.2f".format(targetDifficulty, actualDifficulty))
            appendLine("Dimensions: ${boardWidth}x${boardHeight} (Scrollable: $isScrollable)")
            appendLine("Arrows: $arrowCount (Curved: $curvedArrowCount)")
            appendLine("Obstacles: $obstacleCount")
            appendLine("Dependency Depth: $dependencyDepth")
            appendLine("Enabled Mechanics: ${enabledMechanics.joinToString(", ")}")
            appendLine("Validation: $validationResult")
            appendLine("========================================")
        }
    }
}
