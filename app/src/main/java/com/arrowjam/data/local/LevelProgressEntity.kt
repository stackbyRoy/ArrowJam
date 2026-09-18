package com.arrowjam.data.local

data class LevelProgressEntity(
    val levelId: Int,
    val completed: Boolean,
    val stars: Int,
    val bestTimeSeconds: Long?,
    val bestMoves: Int?
)
