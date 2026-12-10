package com.arrowjam.presentation.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.arrowjam.domain.engine.CollisionEngine
import com.arrowjam.domain.model.Arrow
import com.arrowjam.domain.model.ArrowState
import com.arrowjam.domain.model.ArrowStatus
import com.arrowjam.domain.model.Direction
import com.arrowjam.domain.model.GameState
import com.arrowjam.domain.model.GridPosition
import com.arrowjam.domain.model.Obstacle
import com.arrowjam.domain.model.ObstacleType
import com.arrowjam.domain.model.TurnDirection
import com.arrowjam.ui.theme.ArrowCharcoal
import com.arrowjam.ui.theme.ArrowHintGlow
import com.arrowjam.ui.theme.ArrowSelectedBlue
import com.arrowjam.ui.theme.BoardBackground
import com.arrowjam.ui.theme.BorderSubtle
import com.arrowjam.ui.theme.GridColor
import kotlin.math.max

private data class BoardGeometry(
    val cellSize: Float,
    val boardWidthPx: Float,
    val boardHeightPx: Float
)

private fun calculateBoardGeometry(
    canvasW: Float,
    canvasH: Float,
    cols: Int,
    rows: Int,
    isScrollable: Boolean,
    minComfortableCellPx: Float
): BoardGeometry {
    val boardSide = minOf(canvasW, canvasH)
    val maxDim = max(cols, rows)
    val cellSize = if (isScrollable) {
        maxOf(boardSide / maxDim, minComfortableCellPx)
    } else {
        boardSide / maxDim
    }
    return BoardGeometry(
        cellSize = cellSize,
        boardWidthPx = cols * cellSize,
        boardHeightPx = rows * cellSize
    )
}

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
    val density = LocalDensity.current

    // 2D Pan Offset for large scrollable boards
    var panOffset by remember(gameState.levelId) { mutableStateOf(Offset.Zero) }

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
                                    0f at 0 using LinearEasing
                                    -9f at 35 using LinearEasing
                                    9f at 80 using LinearEasing
                                    -6f at 125 using LinearEasing
                                    4f at 165 using LinearEasing
                                    0f at 200 using LinearEasing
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
                .pointerInput(gameState.levelId, gameState.isScrollable) {
                    awaitPointerEventScope {
                        while (true) {
                            val downEvent = awaitFirstDown(requireUnconsumed = false)
                            val downId = downEvent.id
                            val downPos = downEvent.position
                            var isDrag = false
                            var totalDrag = Offset.Zero
                            var lastPos = downPos

                            val canvasW = size.width.toFloat()
                            val canvasH = size.height.toFloat()
                            val state = currentGameState
                            val cols = state.gridWidth
                            val rows = state.gridHeight
                            val minComfortableCellPx = with(density) { 42.dp.toPx() }
                            val geometry = calculateBoardGeometry(
                                canvasW = canvasW,
                                canvasH = canvasH,
                                cols = cols,
                                rows = rows,
                                isScrollable = state.isScrollable,
                                minComfortableCellPx = minComfortableCellPx
                            )
                            val cellSize = geometry.cellSize
                            val boardWidthPx = geometry.boardWidthPx
                            val boardHeightPx = geometry.boardHeightPx
                            val maxPanX = if (state.isScrollable) maxOf(0f, (boardWidthPx - canvasW) / 2f + with(density) { 24.dp.toPx() }) else 0f
                            val maxPanY = if (state.isScrollable) maxOf(0f, (boardHeightPx - canvasH) / 2f + with(density) { 24.dp.toPx() }) else 0f

                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Main)
                                val change = event.changes.firstOrNull { it.id == downId } ?: break

                                if (!change.pressed) {
                                    // Pointer released
                                    if (!isDrag) {
                                        // Tap! Map viewport coordinate to world coordinate
                                        val originX = (canvasW - boardWidthPx) / 2f + panOffset.x
                                        val originY = (canvasH - boardHeightPx) / 2f + panOffset.y
                                        val relX = downPos.x - originX
                                        val relY = downPos.y - originY

                                        val directCol = (relX / cellSize).toInt()
                                        val directRow = (relY / cellSize).toInt()

                                        var targetArrow: ArrowState? = null

                                        if (directRow in 0 until rows && directCol in 0 until cols) {
                                            val targetPos = GridPosition(directRow, directCol)
                                            targetArrow = collisionEngine.findArrowAt(targetPos, state.arrows)
                                        }

                                        if (targetArrow == null) {
                                            val touchRadiusSq = (cellSize * 0.65f) * (cellSize * 0.65f)
                                            for (arrowState in state.arrows) {
                                                if (arrowState.status == ArrowStatus.REMOVED || arrowState.status == ArrowStatus.ESCAPING) continue
                                                for (cell in arrowState.arrow.occupiedCells) {
                                                    val cellCenterX = originX + (cell.column + 0.5f) * cellSize
                                                    val cellCenterY = originY + (cell.row + 0.5f) * cellSize
                                                    val dx = downPos.x - cellCenterX
                                                    val dy = downPos.y - cellCenterY
                                                    if (dx * dx + dy * dy <= touchRadiusSq) {
                                                        targetArrow = arrowState
                                                        break
                                                    }
                                                }
                                                if (targetArrow != null) break
                                            }
                                        }

                                        if (targetArrow != null) {
                                            currentOnTapCell(targetArrow.arrow.position)
                                        }
                                    }
                                    break
                                }

                                val delta = change.position - lastPos
                                lastPos = change.position
                                totalDrag += delta

                                if (state.isScrollable && (isDrag || totalDrag.getDistance() > 10f)) {
                                    isDrag = true
                                    change.consume()
                                    panOffset = Offset(
                                        x = (panOffset.x + delta.x).coerceIn(-maxPanX, maxPanX),
                                        y = (panOffset.y + delta.y).coerceIn(-maxPanY, maxPanY)
                                    )
                                }
                            }
                        }
                    }
                }
        ) {
            val canvasW = size.width
            val canvasH = size.height
            val cols = gameState.gridWidth
            val rows = gameState.gridHeight
            val geometry = calculateBoardGeometry(
                canvasW = canvasW,
                canvasH = canvasH,
                cols = cols,
                rows = rows,
                isScrollable = gameState.isScrollable,
                minComfortableCellPx = 42.dp.toPx()
            )
            val cellSize = geometry.cellSize
            val boardWidthPx = geometry.boardWidthPx
            val boardHeightPx = geometry.boardHeightPx
            val originX = (canvasW - boardWidthPx) / 2f + panOffset.x
            val originY = (canvasH - boardHeightPx) / 2f + panOffset.y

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

            // 3. Draw obstacles (immovable barriers)
            for (obstacle in gameState.obstacles) {
                drawObstacle(
                    obstacle = obstacle,
                    originX = originX,
                    originY = originY,
                    cellSize = cellSize
                )
            }

            // 4. Draw active arrows (draw NORMAL arrows first, then ESCAPING on top)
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

            // 5. Draw sleek mini-map affordance when board is scrollable
            if (gameState.isScrollable) {
                drawScrollAffordance(
                    canvasW = canvasW,
                    canvasH = canvasH,
                    boardWidthPx = boardWidthPx,
                    boardHeightPx = boardHeightPx,
                    panOffset = panOffset
                )
            }
        }
    }
}

private fun DrawScope.drawObstacle(
    obstacle: Obstacle,
    originX: Float,
    originY: Float,
    cellSize: Float
) {
    val obsLeft = originX + obstacle.position.column * cellSize + 3f
    val obsTop = originY + obstacle.position.row * cellSize + 3f
    val obsWidth = obstacle.width * cellSize - 6f
    val obsHeight = obstacle.height * cellSize - 6f
    val obsRadius = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)

    // Dark sleek body
    drawRoundRect(
        color = Color(0xFF2C323D),
        topLeft = Offset(obsLeft, obsTop),
        size = Size(obsWidth, obsHeight),
        cornerRadius = obsRadius,
        style = Fill
    )

    // Crisp subtle border
    drawRoundRect(
        color = Color(0xFF474F5E),
        topLeft = Offset(obsLeft, obsTop),
        size = Size(obsWidth, obsHeight),
        cornerRadius = obsRadius,
        style = Stroke(width = 2.5f)
    )

    // Core styling based on obstacle type
    when (obstacle.type) {
        ObstacleType.PILLAR -> {
            val center = Offset(obsLeft + obsWidth / 2f, obsTop + obsHeight / 2f)
            val outerRadius = minOf(obsWidth, obsHeight) * 0.28f
            drawCircle(
                color = Color(0xFF1E222A),
                radius = outerRadius,
                center = center
            )
            drawCircle(
                color = Color(0xFF8B949E),
                radius = outerRadius * 0.45f,
                center = center
            )
        }
        ObstacleType.BARRIER -> {
            val barW = obsWidth * 0.65f
            val barH = obsHeight * 0.22f
            drawRoundRect(
                color = Color(0xFF8B949E).copy(alpha = 0.7f),
                topLeft = Offset(obsLeft + (obsWidth - barW) / 2f, obsTop + (obsHeight - barH) / 2f),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barH / 2f, barH / 2f)
            )
        }
        ObstacleType.BLOCK -> {
            val coreSize = minOf(obsWidth, obsHeight) * 0.36f
            drawRoundRect(
                color = Color(0xFF383F4C),
                topLeft = Offset(obsLeft + (obsWidth - coreSize) / 2f, obsTop + (obsHeight - coreSize) / 2f),
                size = Size(coreSize, coreSize),
                cornerRadius = CornerRadius(coreSize * 0.25f, coreSize * 0.25f)
            )
        }
    }
}

private fun DrawScope.drawScrollAffordance(
    canvasW: Float,
    canvasH: Float,
    boardWidthPx: Float,
    boardHeightPx: Float,
    panOffset: Offset
) {
    val miniMapSize = 52.dp.toPx()
    val margin = 12.dp.toPx()
    val miniMapX = canvasW - miniMapSize - margin
    val miniMapY = margin

    // Mini-map background
    drawRoundRect(
        color = Color(0xDDFFFFFF),
        topLeft = Offset(miniMapX, miniMapY),
        size = Size(miniMapSize, miniMapSize),
        cornerRadius = CornerRadius(10f, 10f),
        style = Fill
    )
    drawRoundRect(
        color = BorderSubtle,
        topLeft = Offset(miniMapX, miniMapY),
        size = Size(miniMapSize, miniMapSize),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(width = 1.5f)
    )

    // Current viewport rectangle in mini-map
    val vpRatioW = (canvasW / boardWidthPx).coerceIn(0.2f, 1.0f)
    val vpRatioH = (canvasH / boardHeightPx).coerceIn(0.2f, 1.0f)
    val vpW = miniMapSize * vpRatioW
    val vpH = miniMapSize * vpRatioH

    val panRangeX = maxOf(1f, boardWidthPx - canvasW)
    val panRangeY = maxOf(1f, boardHeightPx - canvasH)
    val normPanX = (-panOffset.x / panRangeX).coerceIn(-0.5f, 0.5f) + 0.5f
    val normPanY = (-panOffset.y / panRangeY).coerceIn(-0.5f, 0.5f) + 0.5f

    val vpX = miniMapX + (miniMapSize - vpW) * normPanX
    val vpY = miniMapY + (miniMapSize - vpH) * normPanY

    drawRoundRect(
        color = ArrowSelectedBlue.copy(alpha = 0.25f),
        topLeft = Offset(vpX, vpY),
        size = Size(vpW, vpH),
        cornerRadius = CornerRadius(4f, 4f),
        style = Fill
    )
    drawRoundRect(
        color = ArrowSelectedBlue,
        topLeft = Offset(vpX, vpY),
        size = Size(vpW, vpH),
        cornerRadius = CornerRadius(4f, 4f),
        style = Stroke(width = 1.5f)
    )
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
    val curve = arrow.curve

    // Escape travel distance along movement path
    val maxTravel = maxOf(canvasW, canvasH) * 1.5f
    val travelDist = escapeProgress * maxTravel

    // Shake offset perpendicular to direction
    val lateralDx = if (dir.isVertical) shakeOffset else 0f
    val lateralDy = if (dir.isHorizontal) shakeOffset else 0f

    // Calculate movement offsets respecting curved paths
    val (motionDx, motionDy) = if (curve == null) {
        Pair(dir.dx * travelDist, dir.dy * travelDist)
    } else {
        val turnedDir = dir.turn(curve.turnDirection)
        val turnDistThreshold = curve.turnOffset * cellSize
        if (travelDist <= turnDistThreshold) {
            Pair(dir.dx * travelDist, dir.dy * travelDist)
        } else {
            val d1 = turnDistThreshold
            val d2 = travelDist - turnDistThreshold
            Pair(dir.dx * d1 + turnedDir.dx * d2, dir.dy * d1 + turnedDir.dy * d2)
        }
    }

    val totalDx = motionDx + lateralDx
    val totalDy = motionDy + lateralDy

    val shaftThickness = cellSize * 0.32f
    val headWidth = cellSize * 0.70f
    val cornerRadius = CornerRadius(shaftThickness * 0.45f, shaftThickness * 0.45f)

    val arrowColor = when {
        isHinted -> ArrowHintGlow
        arrowState.status == ArrowStatus.ESCAPING -> ArrowSelectedBlue
        else -> ArrowCharcoal
    }

    val arrowAlpha = if (escapeProgress > 0.75f) (1f - (escapeProgress - 0.75f) / 0.25f).coerceIn(0f, 1f) else 1f

    if (curve == null) {
        // Straight arrow
        val tailCenter = Offset(
            x = originX + (arrow.position.column + 0.5f) * cellSize + totalDx,
            y = originY + (arrow.position.row + 0.5f) * cellSize + totalDy
        )
        val headCenter = Offset(
            x = originX + (arrow.headPosition.column + 0.5f) * cellSize + totalDx,
            y = originY + (arrow.headPosition.row + 0.5f) * cellSize + totalDy
        )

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
    } else {
        // Curved arrow
        drawCurvedArrowPath(
            arrow = arrow,
            originX = originX,
            originY = originY,
            cellSize = cellSize,
            totalDx = totalDx,
            totalDy = totalDy,
            shaftThickness = shaftThickness,
            headWidth = headWidth,
            color = arrowColor.copy(alpha = arrowAlpha),
            isHinted = isHinted,
            hintAlpha = hintAlpha
        )
    }
}

private fun DrawScope.drawCurvedArrowPath(
    arrow: Arrow,
    originX: Float,
    originY: Float,
    cellSize: Float,
    totalDx: Float,
    totalDy: Float,
    shaftThickness: Float,
    headWidth: Float,
    color: Color,
    isHinted: Boolean,
    hintAlpha: Float
) {
    val curve = arrow.curve ?: return
    val cells = arrow.occupiedCells
    val headFacingDir = arrow.headFacingDirection

    val cellCenters = cells.map { cell ->
        Offset(
            x = originX + (cell.column + 0.5f) * cellSize + totalDx,
            y = originY + (cell.row + 0.5f) * cellSize + totalDy
        )
    }

    val headCenter = cellCenters.last()
    val tailCenter = cellCenters.first()

    // 1. Draw shaft connecting occupied cells
    val shaftPath = Path().apply {
        moveTo(tailCenter.x, tailCenter.y)
        for (i in 1 until cellCenters.size) {
            val pt = cellCenters[i]
            lineTo(pt.x, pt.y)
        }
    }

    if (isHinted) {
        drawPath(
            path = shaftPath,
            color = ArrowHintGlow.copy(alpha = 0.35f * hintAlpha),
            style = Stroke(width = shaftThickness * 1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    drawPath(
        path = shaftPath,
        color = color,
        style = Stroke(width = shaftThickness, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // 2. Draw arrowhead at headCenter pointing in headFacingDir
    val headTipDist = cellSize * 0.42f
    val tipX = headCenter.x + headFacingDir.dx * headTipDist
    val tipY = headCenter.y + headFacingDir.dy * headTipDist

    val perpDx = -headFacingDir.dy
    val perpDy = headFacingDir.dx
    val baseHalf = headWidth / 2f

    val baseP1 = Offset(headCenter.x + perpDx * baseHalf, headCenter.y + perpDy * baseHalf)
    val baseP2 = Offset(headCenter.x - perpDx * baseHalf, headCenter.y - perpDy * baseHalf)

    val headTriangle = Path().apply {
        moveTo(baseP1.x, baseP1.y)
        lineTo(tipX, tipY)
        lineTo(baseP2.x, baseP2.y)
        close()
    }

    if (isHinted) {
        drawPath(
            path = headTriangle,
            color = ArrowHintGlow.copy(alpha = 0.35f * hintAlpha),
            style = Stroke(width = 4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
    drawPath(path = headTriangle, color = color, style = Fill)

    // 3. Curved arc indicator on the elbow / body showing the turn direction
    val indicatorRadius = cellSize * 0.18f
    val elbowCell = if (cells.size > 1) cellCenters[minOf(curve.turnOffset, cells.size - 1)] else tailCenter
    drawCircle(
        color = Color.White.copy(alpha = 0.5f),
        radius = indicatorRadius,
        center = elbowCell,
        style = Stroke(width = 2.5f)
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
