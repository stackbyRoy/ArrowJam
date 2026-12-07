package com.arrowjam.domain.model

data class CurveConfig(
    val turnDirection: TurnDirection,
    val turnOffset: Int = 1,
    val radiusCells: Float = 1.0f
)
