package com.arrowjam.domain.model

enum class ArrowStatus {
    NORMAL,
    HIGHLIGHTED,
    BLOCKED,
    ESCAPING,
    REMOVED
}

data class ArrowState(
    val arrow: Arrow,
    val status: ArrowStatus = ArrowStatus.NORMAL
)
