package com.arrowjam.domain.model

/**
 * Describes a 90-degree bend for a curved arrow, occurring [turnOffset] steps along its trajectory.
 */
data class CurveConfig(
    val turnDirection: TurnDirection,
    val turnOffset: Int = 1,
    val radiusCells: Float = 1.0f
)
