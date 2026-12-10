package com.arrowjam.data.local

/**
 * Persisted completion record and personal-best statistics for a single level.
 */
data class LevelProgressEntity(
    val levelId: Int,
    val completed: Boolean,
    val stars: Int,
    val bestTimeSeconds: Long?,
    val bestMoves: Int?
)
