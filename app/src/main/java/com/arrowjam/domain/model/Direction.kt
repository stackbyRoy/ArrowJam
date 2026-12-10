package com.arrowjam.domain.model

/**
 * Cardinal movement and facing directions on the puzzle grid, with screen-space unit deltas and rotation angles.
 */
enum class Direction(val dx: Int, val dy: Int, val angleDegrees: Float) {
    UP(0, -1, 270f),
    DOWN(0, 1, 90f),
    LEFT(-1, 0, 180f),
    RIGHT(1, 0, 0f);

    /** Whether this direction lies along the horizontal axis. */
    val isHorizontal: Boolean
        get() = this == LEFT || this == RIGHT

    /** Whether this direction lies along the vertical axis. */
    val isVertical: Boolean
        get() = this == UP || this == DOWN

    /** Returns the direction 90 degrees clockwise from this direction. */
    fun turnClockwise(): Direction = when (this) {
        UP -> RIGHT
        RIGHT -> DOWN
        DOWN -> LEFT
        LEFT -> UP
    }

    /** Returns the direction 90 degrees counter-clockwise from this direction. */
    fun turnCounterClockwise(): Direction = when (this) {
        UP -> LEFT
        LEFT -> DOWN
        DOWN -> RIGHT
        RIGHT -> UP
    }

    /** Rotates this direction 90 degrees according to [turnDirection]. */
    fun turn(turnDirection: TurnDirection): Direction = when (turnDirection) {
        TurnDirection.CLOCKWISE -> turnClockwise()
        TurnDirection.COUNTER_CLOCKWISE -> turnCounterClockwise()
    }
}

