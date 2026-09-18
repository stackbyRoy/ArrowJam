package com.arrowjam.domain.model

data class Level(
    val id: Int,
    val name: String,
    val difficulty: String,
    val width: Int,
    val height: Int,
    val arrows: List<Arrow>,
    val threeStarMoves: Int = arrows.size,
    val twoStarMoves: Int = arrows.size + 2,
    val tutorialText: String? = null
)
