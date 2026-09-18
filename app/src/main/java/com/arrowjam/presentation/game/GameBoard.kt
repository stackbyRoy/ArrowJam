package com.arrowjam.presentation.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.arrowjam.domain.engine.CollisionEngine
import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GameState
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.ui.theme.ArrowCharcoal
import com.arrowjam.ui.theme.ArrowHintGlow
import com.arrowjam.ui.theme.ArrowSelectedBlue
import com.arrowjam.ui.theme.BoardBackground
import com.arrowjam.ui.theme.BorderSubtle
import com.arrowjam.ui.theme.GridColor
import kotlin.math.max

class ArrowAnimationState(
    val escapeProgress: Animatable<Float, *>,
    val shakeOffset: Animatable<Float, *>
)

@Composable
fun GameBoard(
    gameState: GameState,
    onTapCell: (GridPosition) -> Unit,
    onEscapeComplete: (Int) -> Unit,
    onShakeComplete: (Int) -> Unit,
    reducedMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val currentGameState by rememberUpdatedState(gameState)
    val currentOnTapCell by rememberUpdatedState(onTapCell)
    val collisionEngine = remember { CollisionEngine() }

    // Pulsing animation for active hint
    val hintPulse = remember { Animatable(0.6f) }
    LaunchedEffect(gameState.activeHintArrowId) {
        if (gameState.activeHintArrowId != null) {
            hintPulse.animateTo(
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 550, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        } else {
            hintPulse.snapTo(0.6f)
        }
    }

    // Per-arrow animation controllers
    val animStateMap = remember(gameState.levelId) { mutableMapOf<Int, ArrowAnimationState>() }

    gameState.arrows.forEach { arrowState ->
        val arrowId = arrowState.arrow.id
        key(arrowId) {
            val animState = remember(arrowId) {
                ArrowAnimationState(
                    escapeProgress = Animatable(0f),
                    shakeOffset = Animatable(0f)
                )
            }
            animStateMap[arrowId] = animState

            // Animate on status changes
            LaunchedEffect(arrowState.status) {
                when (arrowState.status) {
                    ArrowStatus.ESCAPING -> {
                        val duration = if (reducedMotion) 220 else 500
                        animState.escapeProgress.snapTo(0f)
                        animState.escapeProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing)
                        )
                        onEscapeComplete(arrowId)
                    }
                    ArrowStatus.BLOCKED -> {
                        if (!reducedMotion) {
                            animState.shakeOffset.snapTo(0f)
                            animState.shakeOffset.animateTo(
                                targetValue = 0f,
                                animationSpec = keyframes {
                                    durationMillis = 200
                                    0f at 0 with LinearEasing
                                    -9f at 35 with LinearEasing
                                    9f at 80 with LinearEasing
                                    -6f at 125 with LinearEasing
                                    4f at 165 with LinearEasing
                                    0f at 200 with LinearEasing
                                }
                            )
                        }
                        onShakeComplete(arrowId)
                    }
                    ArrowStatus.NORMAL -> {
                        animState.escapeProgress.snapTo(0f)
                        animState.shakeOffset.snapTo(0f)
                    }
                    else -> {}
                }
            }
        }
    }

    Box(
        modifier = modifier
            .padding(16.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Main)
                            val downChanges = event.changes.filter { change ->
                                !change.isConsumed && change.pressed && !change.previousPressed
                            }

                            if (downChanges.isNotEmpty()) {
                                val state = currentGameState
                                val canvasW = size.width.toFloat()
                                val canvasH = size.height.toFloat()
                                val boardSide = minOf(canvasW, canvasH)
                                val cols = state.gridWidth
                                val rows = state.gridHeight
                                val maxDim = max(cols, rows)
                                val cellSize = boardSide / maxDim

                                val boardWidthPx = cols * cellSize
                                val boardHeightPx = rows * cellSize
                                val originX = (canvasW - boardWidthPx) / 2f
                                val originY = (canvasH - boardHeightPx) / 2f

                                val targets = mutableListOf<ArrowState>()

                                for (change in downChanges) {
                                    val tapOffset = change.position
                                    val relX = tapOffset.x - originX
                                    val relY = tapOffset.y - originY

                                    val directCol = (relX / cellSize).toInt()
                                    val directRow = (relY / cellSize).toInt()

                                    var targetArrow: ArrowState? = null

                                    if (directRow in 0 until rows && directCol in 0 until cols) {
                                        val targetPos = GridPosition(directRow, directCol)
                                        targetArrow = state.arrows.firstOrNull { arrowState ->
                                            arrowState.status != ArrowStatus.REMOVED &&
                                            arrowState.status != ArrowStatus.ESCAPING &&
                                            arrowState.arrow.occupiedCells.contains(targetPos)
                                        }
                                    }

                                    if (targetArrow == null) {
                                        val touchRadiusSq = (cellSize * 0.65f) * (cellSize * 0.65f)
                                        for (arrowState in state.arrows) {
                                            if (arrowState.status == ArrowStatus.REMOVED || arrowState.status == ArrowStatus.ESCAPING) continue
                                            for (cell in arrowState.arrow.occupiedCells) {
                                                val cellCenterX = originX + (cell.column + 0.5f) * cellSize
                                                val cellCenterY = originY + (cell.row + 0.5f) * cellSize
                                                val dx = tapOffset.x - cellCenterX
                                                val dy = tapOffset.y - cellCenterY
                                                if (dx * dx + dy * dy <= touchRadiusSq) {
                                                    targetArrow = arrowState
                                                    break
                                                }
                                            }
                                            if (targetArrow != null) break
                                        }
                                    }

                                    if (targetArrow != null && targets.none { it.arrow.id == targetArrow.arrow.id }) {
                                        change.consume()
                                        targets.add(targetArrow)
                                    }
                                }

                                // Prioritize currently escapable arrows first so chains unblock instantly
                                val sortedTargets = if (targets.size > 1) {
                                    targets.sortedByDescending { target ->
                                        collisionEngine.canEscape(target, state.arrows, state.gridWidth, state.gridHeight)
                                    }
                                } else {
                                    targets
                                }

                                for (target in sortedTargets) {
                                    currentOnTapCell(target.arrow.position)
                                }
                            }
                        }
                    }
                }
        ) {
            val canvasW = size.width
            val canvasH = size.height
            val boardSide = minOf(canvasW, canvasH)
            val cols = gameState.gridWidth
            val rows = gameState.gridHeight
            val maxDim = max(cols, rows)
            val cellSize = boardSide / maxDim

            val boardWidthPx = cols * cellSize
            val boardHeightPx = rows * cellSize
            val originX = (canvasW - boardWidthPx) / 2f
            val originY = (canvasH - boardHeightPx) / 2f

            // 1. Draw crisp board surface
            val boardCornerRadius = CornerRadius(24f, 24f)
            drawRoundRect(
                color = BoardBackground,
                topLeft = Offset(originX, originY),
                size = Size(boardWidthPx, boardHeightPx),
                cornerRadius = boardCornerRadius,
                style = Fill
            )
            drawRoundRect(
                color = BorderSubtle,
                topLeft = Offset(originX, originY),
                size = Size(boardWidthPx, boardHeightPx),
                cornerRadius = boardCornerRadius,
                style = Stroke(width = 3f)
            )

            // 2. Draw subtle grid dots
            for (r in 0..rows) {
                for (c in 0..cols) {
                    val dotX = originX + c * cellSize
                    val dotY = originY + r * cellSize
                    drawCircle(
                        color = GridColor,
                        radius = 2.5f,
                        center = Offset(dotX, dotY)
                    )
                }
            }

            // 3. Draw active arrows (draw NORMAL arrows first, then ESCAPING on top)
            val sortedArrows = gameState.arrows.sortedBy { it.status == ArrowStatus.ESCAPING }
            for (arrowState in sortedArrows) {
                if (arrowState.status == ArrowStatus.REMOVED) continue

                val animState = animStateMap[arrowState.arrow.id]
                val escapeProgress = animState?.escapeProgress?.value ?: 0f
                val shakeOffsetVal = animState?.shakeOffset?.value ?: 0f
                val isHinted = gameState.activeHintArrowId == arrowState.arrow.id

                drawGeometricArrow(
                    arrowState = arrowState,
                    originX = originX,
                    originY = originY,
                    cellSize = cellSize,
                    boardWidthPx = boardWidthPx,
                    boardHeightPx = boardHeightPx,
                    canvasW = canvasW,
                    canvasH = canvasH,
                    escapeProgress = escapeProgress,
                    shakeOffset = shakeOffsetVal,
                    isHinted = isHinted,
                    hintAlpha = hintPulse.value
                )
            }
        }
    }
}

private fun DrawScope.drawGeometricArrow(
    arrowState: ArrowState,
    originX: Float,
    originY: Float,
    cellSize: Float,
    boardWidthPx: Float,
    boardHeightPx: Float,
    canvasW: Float,
    canvasH: Float,
    escapeProgress: Float,
    shakeOffset: Float,
    isHinted: Boolean,
    hintAlpha: Float
) {
    val arrow = arrowState.arrow
    val dir = arrow.direction

    // Escape travel distance: moves arrow completely out from the board and screen
    val maxTravel = maxOf(canvasW, canvasH) * 1.5f
    val travelDist = escapeProgress * maxTravel

    // Lateral shake offset (perpendicular to movement direction)
    val lateralDx = if (dir.isVertical) shakeOffset else 0f
    val lateralDy = if (dir.isHorizontal) shakeOffset else 0f

    val totalDx = dir.dx * travelDist + lateralDx
    val totalDy = dir.dy * travelDist + lateralDy

    // Center coordinates of tail and head cells
    val tailCenter = Offset(
        x = originX + (arrow.position.column + 0.5f) * cellSize + totalDx,
        y = originY + (arrow.position.row + 0.5f) * cellSize + totalDy
    )

    val headCenter = Offset(
        x = originX + (arrow.headPosition.column + 0.5f) * cellSize + totalDx,
        y = originY + (arrow.headPosition.row + 0.5f) * cellSize + totalDy
    )

    val shaftThickness = cellSize * 0.32f
    val headWidth = cellSize * 0.70f
    val cornerRadius = CornerRadius(shaftThickness * 0.45f, shaftThickness * 0.45f)

    val arrowColor = when {
        isHinted -> ArrowHintGlow
        arrowState.status == ArrowStatus.ESCAPING -> ArrowSelectedBlue
        else -> ArrowCharcoal
    }

    val arrowAlpha = if (escapeProgress > 0.75f) (1f - (escapeProgress - 0.75f) / 0.25f).coerceIn(0f, 1f) else 1f

    if (isHinted) {
        drawCrispArrowPath(
            dir = dir,
            tailCenter = tailCenter,
            headCenter = headCenter,
            cellSize = cellSize,
            shaftThickness = shaftThickness * 1.6f,
            headWidth = headWidth * 1.35f,
            cornerRadius = CornerRadius(shaftThickness * 0.6f, shaftThickness * 0.6f),
            color = ArrowHintGlow.copy(alpha = 0.25f * hintAlpha)
        )
    }

    drawCrispArrowPath(
        dir = dir,
        tailCenter = tailCenter,
        headCenter = headCenter,
        cellSize = cellSize,
        shaftThickness = shaftThickness,
        headWidth = headWidth,
        cornerRadius = cornerRadius,
        color = arrowColor.copy(alpha = arrowAlpha)
    )
}

private fun DrawScope.drawCrispArrowPath(
    dir: Direction,
    tailCenter: Offset,
    headCenter: Offset,
    cellSize: Float,
    shaftThickness: Float,
    headWidth: Float,
    cornerRadius: CornerRadius,
    color: Color
) {
    val tailNub = cellSize * 0.35f
    val headTipDist = cellSize * 0.42f

    when (dir) {
        Direction.RIGHT -> {
            val shaftLeft = tailCenter.x - tailNub
            val shaftRight = headCenter.x
            val shaftTop = tailCenter.y - shaftThickness / 2f
            val shaftHeight = shaftThickness
            val shaftWidth = max(shaftRight - shaftLeft, 0f)

            val shaftPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(shaftLeft, shaftTop, shaftLeft + shaftWidth, shaftTop + shaftHeight),
                        topLeft = cornerRadius,
                        bottomLeft = cornerRadius,
                        topRight = CornerRadius.Zero,
                        bottomRight = CornerRadius.Zero
                    )
                )
            }
            drawPath(shaftPath, color = color)

            val tipX = headCenter.x + headTipDist
            val tipY = headCenter.y
            val baseLeft = headCenter.x
            val baseTop = headCenter.y - headWidth / 2f
            val baseBottom = headCenter.y + headWidth / 2f

            val headPath = Path().apply {
                moveTo(baseLeft, baseTop)
                lineTo(tipX, tipY)
                lineTo(baseLeft, baseBottom)
                close()
            }
            drawPath(headPath, color = color)
        }

        Direction.LEFT -> {
            val shaftRight = tailCenter.x + tailNub
            val shaftLeft = headCenter.x
            val shaftTop = tailCenter.y - shaftThickness / 2f
            val shaftHeight = shaftThickness
            val shaftWidth = max(shaftRight - shaftLeft, 0f)

            val shaftPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(shaftLeft, shaftTop, shaftLeft + shaftWidth, shaftTop + shaftHeight),
                        topRight = cornerRadius,
                        bottomRight = cornerRadius,
                        topLeft = CornerRadius.Zero,
                        bottomLeft = CornerRadius.Zero
                    )
                )
            }
            drawPath(shaftPath, color = color)

            val tipX = headCenter.x - headTipDist
            val tipY = headCenter.y
            val baseRight = headCenter.x
            val baseTop = headCenter.y - headWidth / 2f
            val baseBottom = headCenter.y + headWidth / 2f

            val headPath = Path().apply {
                moveTo(baseRight, baseTop)
                lineTo(tipX, tipY)
                lineTo(baseRight, baseBottom)
                close()
            }
            drawPath(headPath, color = color)
        }

        Direction.DOWN -> {
            val shaftTop = tailCenter.y - tailNub
            val shaftBottom = headCenter.y
            val shaftLeft = tailCenter.x - shaftThickness / 2f
            val shaftWidth = shaftThickness
            val shaftHeight = max(shaftBottom - shaftTop, 0f)

            val shaftPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(shaftLeft, shaftTop, shaftLeft + shaftWidth, shaftBottom),
                        topLeft = cornerRadius,
                        topRight = cornerRadius,
                        bottomLeft = CornerRadius.Zero,
                        bottomRight = CornerRadius.Zero
                    )
                )
            }
            drawPath(shaftPath, color = color)

            val tipX = headCenter.x
            val tipY = headCenter.y + headTipDist
            val baseTopY = headCenter.y
            val baseLeft = headCenter.x - headWidth / 2f
            val baseRight = headCenter.x + headWidth / 2f

            val headPath = Path().apply {
                moveTo(baseLeft, baseTopY)
                lineTo(tipX, tipY)
                lineTo(baseRight, baseTopY)
                close()
            }
            drawPath(headPath, color = color)
        }

        Direction.UP -> {
            val shaftBottom = tailCenter.y + tailNub
            val shaftTop = headCenter.y
            val shaftLeft = tailCenter.x - shaftThickness / 2f
            val shaftWidth = shaftThickness
            val shaftHeight = max(shaftBottom - shaftTop, 0f)

            val shaftPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(shaftLeft, shaftTop, shaftLeft + shaftWidth, shaftBottom),
                        bottomLeft = cornerRadius,
                        bottomRight = cornerRadius,
                        topLeft = CornerRadius.Zero,
                        topRight = CornerRadius.Zero
                    )
                )
            }
            drawPath(shaftPath, color = color)

            val tipX = headCenter.x
            val tipY = headCenter.y - headTipDist
            val baseBottomY = headCenter.y
            val baseLeft = headCenter.x - headWidth / 2f
            val baseRight = headCenter.x + headWidth / 2f

            val headPath = Path().apply {
                moveTo(baseLeft, baseBottomY)
                lineTo(tipX, tipY)
                lineTo(baseRight, baseBottomY)
                close()
            }
            drawPath(headPath, color = color)
        }
    }
}
