package com.arrowjam.domain.model

/**
 * Runtime interaction status of an arrow on the active game board.
 */
enum class ArrowStatus {
    NORMAL,
    HIGHLIGHTED,
    BLOCKED,
    ESCAPING,
    REMOVED
}

/**
 * Pairs an immutable [Arrow] definition with its current runtime [status].
 */
data class ArrowState(
    val arrow: Arrow,
    val status: ArrowStatus = ArrowStatus.NORMAL
)
