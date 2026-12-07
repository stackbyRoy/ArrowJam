package com.arrowjam.domain.model

import com.arrowjam.domain.difficulty.LevelMetadata

data class Level(
    val id: Int,
    val name: String,
    val difficulty: String,
    val width: Int,
    val height: Int,
    val arrows: List<Arrow>,
    val obstacles: List<Obstacle> = emptyList(),
    val threeStarMoves: Int = arrows.size,
    val twoStarMoves: Int = arrows.size + 2,
    val tutorialText: String? = null,
    val metadata: LevelMetadata? = null
)
