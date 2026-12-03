package com.lightrumor.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.*
import kotlin.math.abs

/**
 * ズーム・パンが適用される内部プレビュー領域内に配置されるマスク描画オーバーレイ。
 */
@Composable
fun MaskViewportOverlay(
    activeBitmap: Bitmap?,
    currentActiveLayer: MaskLayerState,
    overlayColor: MaskOverlayColor,
    maskDisplayMode: MaskDisplayMode,
    zoomScale: Float,
    inProgressStrokes: List<BrushStrokePoint>,
    compareMode: CompareMode,
    splitFractionX: Float,
    splitFractionY: Float,
    modifier: Modifier = Modifier
) {
    val colors = LightRumorTheme.colors
    val maskCanvasModifier = when (compareMode) {
        CompareMode.SplitVertical -> modifier.fillMaxSize().clip(FractionalRectShape(leftFraction = splitFractionX))
        CompareMode.SplitHorizontal -> modifier.fillMaxSize().clip(FractionalRectShape(topFraction = splitFractionY))
        else -> modifier.fillMaxSize()
    }
    Canvas(modifier = maskCanvasModifier) {
        val imgW = (activeBitmap?.width ?: 1).toFloat()
        val imgH = (activeBitmap?.height ?: 1).toFloat()
        val fitted = calculateFittedRect(size.width, size.height, imgW, imgH)
        val w = fitted.width
        val h = fitted.height
        val ox = fitted.left
        val oy = fitted.top

        val colApplied = overlayColor.color
        val colExcluded = Color(0x9900B0FF)

        if (maskDisplayMode == MaskDisplayMode.DUAL_COLOR) {
            drawRect(
                color = colExcluded.copy(alpha = 0.28f),
                topLeft = Offset(ox, oy),
                size = Size(w, h)
            )
        } else if (maskDisplayMode == MaskDisplayMode.EXCLUDED) {
            drawRect(
                color = colApplied.copy(alpha = 0.35f),
                topLeft = Offset(ox, oy),
                size = Size(w, h)
            )
        }

        when (currentActiveLayer.type) {
            MaskType.RADIAL_GRADIENT -> {
                val cx = ox + currentActiveLayer.radialCenterX * w
                val cy = oy + currentActiveLayer.radialCenterY * h
                val rx = currentActiveLayer.radialRadiusX * w
                val ry = currentActiveLayer.radialRadiusY * h

                val fillAlpha = when (maskDisplayMode) {
                    MaskDisplayMode.APPLIED -> 0.42f
                    MaskDisplayMode.EXCLUDED -> 0.05f
                    MaskDisplayMode.DUAL_COLOR -> 0.48f
                }

                drawOval(
                    color = colApplied.copy(alpha = fillAlpha),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f)
                )
                drawOval(
                    color = colApplied,
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 2.dp.toPx() / zoomScale.coerceAtLeast(1f))
                )

                // 中心移動ピン（拡大率に応じて画面上での見た目を調整）
                val pinRadius1 = 12.dp.toPx() / zoomScale.coerceAtLeast(1f)
                val pinRadius2 = 5.dp.toPx() / zoomScale.coerceAtLeast(1f)
                drawCircle(color = colors.accentAmber, radius = pinRadius1, center = Offset(cx, cy))
                drawCircle(color = Color.Black, radius = pinRadius2, center = Offset(cx, cy))

                // 外周半径変更ピン
                val pinRadius3 = 9.dp.toPx() / zoomScale.coerceAtLeast(1f)
                val pinRadius4 = 4.dp.toPx() / zoomScale.coerceAtLeast(1f)
                drawCircle(color = Color.White, radius = pinRadius3, center = Offset(cx + rx, cy))
                drawCircle(color = colors.accentAmber, radius = pinRadius4, center = Offset(cx + rx, cy))
            }

            MaskType.LINEAR_GRADIENT -> {
                val sx = ox + currentActiveLayer.linearStartX * w
                val sy = oy + currentActiveLayer.linearStartY * h
                val ex = ox + currentActiveLayer.linearEndX * w
                val ey = oy + currentActiveLayer.linearEndY * h

                drawLine(
                    color = colApplied,
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = 3.dp.toPx() / zoomScale.coerceAtLeast(1f)
                )
                val pinRadius1 = 12.dp.toPx() / zoomScale.coerceAtLeast(1f)
                val pinRadius2 = 5.dp.toPx() / zoomScale.coerceAtLeast(1f)
                val pinRadius3 = 10.dp.toPx() / zoomScale.coerceAtLeast(1f)
                drawCircle(color = colors.accentAmber, radius = pinRadius1, center = Offset(sx, sy))
                drawCircle(color = Color.Black, radius = pinRadius2, center = Offset(sx, sy))
                drawCircle(color = Color.White, radius = pinRadius3, center = Offset(ex, ey))
                drawCircle(color = colors.accentAmber, radius = pinRadius2, center = Offset(ex, ey))
            }

            MaskType.BRUSH -> {
                // 確定ストロークの描画
                currentActiveLayer.brushStrokes.forEach { pt ->
                    val strokeColor = if (pt.isEraser) Color(0xFF101012).copy(alpha = 0.85f) else colApplied.copy(alpha = 0.50f)
                    drawCircle(
                        color = strokeColor,
                        radius = pt.radius,
                        center = Offset(ox + pt.x * w, oy + pt.y * h)
                    )
                }
                // ドラッグ中のリアルタイムストローク描画
                inProgressStrokes.forEach { pt ->
                    val strokeColor = if (pt.isEraser) Color(0xFF101012).copy(alpha = 0.85f) else colApplied.copy(alpha = 0.50f)
                    drawCircle(
                        color = strokeColor,
                        radius = pt.radius,
                        center = Offset(ox + pt.x * w, oy + pt.y * h)
                    )
                }
            }

            else -> {}
        }
    }
}

/**
 * マスクレイヤーが空の時に上部に表示されるクイック作成バー。
 */
@Composable
fun MaskEmptyQuickBar(
    brushRadius: Float,
    onAddMask: (MaskLayerState) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LightRumorTheme.colors
    Row(
        modifier = modifier
            .padding(top = 10.dp)
            .background(colors.surfaceElevated.copy(alpha = 0.92f), RoundedCornerShape(3.dp))
            .border(1.dp, colors.accentAmber, RoundedCornerShape(3.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "マスクを追加:",
            fontFamily = FontFamily.SansSerif,
            fontSize = 12.sp,
            color = colors.textPrimary,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .background(colors.accentAmber, RoundedCornerShape(2.dp))
                .clickable {
                    val newLayer = MaskLayerState(
                        name = "円形マスク 1",
                        type = MaskType.RADIAL_GRADIENT,
                        radialCenterX = 0.5f,
                        radialCenterY = 0.5f,
                        radialRadiusX = 0.25f,
                        radialRadiusY = 0.25f
                    )
                    onAddMask(newLayer)
                }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("+ 円形マスク", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.background, fontFamily = FontFamily.SansSerif)
        }
        Box(
            modifier = Modifier
                .background(colors.surface, RoundedCornerShape(2.dp))
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(2.dp))
                .clickable {
                    val newLayer = MaskLayerState(
                        name = "線形グラデ 1",
                        type = MaskType.LINEAR_GRADIENT,
                        linearStartX = 0.5f,
                        linearStartY = 0.2f,
                        linearEndX = 0.5f,
                        linearEndY = 0.8f
                    )
                    onAddMask(newLayer)
                }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("+ 線形グラデ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, fontFamily = FontFamily.SansSerif)
        }
        Box(
            modifier = Modifier
                .background(colors.surface, RoundedCornerShape(2.dp))
                .border(1.dp, colors.borderSubtle, RoundedCornerShape(2.dp))
                .clickable {
                    val newLayer = MaskLayerState(
                        name = "ブラシ 1",
                        type = MaskType.BRUSH,
                        brushRadius = brushRadius
                    )
                    onAddMask(newLayer)
                }
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text("+ ブラシ", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary, fontFamily = FontFamily.SansSerif)
        }
    }
}

/**
 * マスクモード時のインタラクティブ入力（2本指ピンチズーム・パン ＆ 1本指ペン描画/ピン移動）。
 */
@Composable
fun MaskGestureOverlay(
    activeBitmap: Bitmap?,
    currentActiveLayer: MaskLayerState,
    selectedMaskIndex: Int,
    localMaskLayers: List<MaskLayerState>,
    zoomScale: Float,
    panOffset: Offset,
    isEraserMode: Boolean,
    brushRadius: Float,
    inProgressStrokes: MutableList<BrushStrokePoint>,
    onZoomPanChange: (newScale: Float, newPan: Offset) -> Unit,
    onLayersUpdate: (List<MaskLayerState>) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestLayers = rememberUpdatedState(localMaskLayers)
    val latestSelectedIdx = rememberUpdatedState(selectedMaskIndex)
    val latestZoom = rememberUpdatedState(zoomScale)
    val latestPan = rememberUpdatedState(panOffset)
    val latestBitmap = rememberUpdatedState(activeBitmap)
    val latestOnZoomPanChange = rememberUpdatedState(onZoomPanChange)
    val latestOnLayersUpdate = rememberUpdatedState(onLayersUpdate)

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(currentActiveLayer.id, currentActiveLayer.type, isEraserMode, brushRadius) {
                awaitEachGesture {
                    val firstDown = awaitFirstDown(requireUnconsumed = false)
                    var isMultiTouch = false
                    var prevCentroid = Offset.Zero
                    var prevSpan = 0f

                    val totalW = size.width.toFloat()
                    val totalH = size.height.toFloat()
                    val safeBmp = latestBitmap.value?.takeIf { !it.isRecycled }
                    val imgW = (safeBmp?.width ?: 1).toFloat()
                    val imgH = (safeBmp?.height ?: 1).toFloat()
                    val fitted = calculateFittedRect(totalW, totalH, imgW, imgH)

                    // スクリーン座標から写真正規化座標 (0..1) への変換
                    fun screenToNorm(pos: Offset): Offset =
                        screenToNormalizedPhoto(pos, totalW, totalH, fitted, latestZoom.value, latestPan.value)

                    val layer = latestLayers.value.getOrNull(latestSelectedIdx.value) ?: return@awaitEachGesture
                    var draggingTarget = MaskDragTarget.NONE
                    val initialNorm = screenToNorm(firstDown.position)

                    when (layer.type) {
                        MaskType.RADIAL_GRADIENT -> {
                            draggingTarget = hitTestRadialMask(
                                norm = initialNorm,
                                centerX = layer.radialCenterX,
                                centerY = layer.radialCenterY,
                                radiusX = layer.radialRadiusX,
                                zoomScale = latestZoom.value
                            )
                        }
                        MaskType.LINEAR_GRADIENT -> {
                            draggingTarget = hitTestLinearMask(
                                norm = initialNorm,
                                startX = layer.linearStartX,
                                startY = layer.linearStartY,
                                endX = layer.linearEndX,
                                endY = layer.linearEndY
                            )
                        }
                        MaskType.BRUSH -> {
                            inProgressStrokes.clear()
                            inProgressStrokes.add(
                                BrushStrokePoint(
                                    x = initialNorm.x,
                                    y = initialNorm.y,
                                    radius = brushRadius,
                                    isEraser = isEraserMode
                                )
                            )
                        }
                        else -> {}
                    }

                    var prevSinglePos = firstDown.position

                    do {
                        val event = awaitPointerEvent()
                        val pressedPointers = event.changes.filter { it.pressed }

                        if (pressedPointers.size >= 2) {
                            if (!isMultiTouch) {
                                isMultiTouch = true
                                inProgressStrokes.clear()
                            }
                            val p1 = pressedPointers[0].position
                            val p2 = pressedPointers[1].position
                            val centroid = (p1 + p2) / 2f
                            val span = (p1 - p2).getDistance()

                            if (prevSpan > 0f) {
                                val zoomFactor = span / prevSpan
                                val newScale = (latestZoom.value * zoomFactor).coerceIn(1.0f, 6.0f)
                                val panDelta = centroid - prevCentroid
                                val newPan = clampOffset(latestPan.value + panDelta, newScale, totalW, totalH)
                                latestOnZoomPanChange.value(newScale, newPan)
                            }
                            prevCentroid = centroid
                            prevSpan = span
                            event.changes.forEach { it.consume() }

                        } else if (pressedPointers.size == 1 && !isMultiTouch) {
                            val pointer = pressedPointers[0]
                            val currentPos = pointer.position
                            pointer.consume()

                            val norm = screenToNorm(currentPos)
                            val curLayer = localMaskLayers.getOrNull(selectedMaskIndex)

                            if (curLayer != null) {
                                when (curLayer.type) {
                                    MaskType.BRUSH -> {
                                        val lastPt = inProgressStrokes.lastOrNull()
                                        if (lastPt == null || abs(lastPt.x - norm.x) > 0.001f || abs(lastPt.y - norm.y) > 0.001f) {
                                            if (lastPt != null) {
                                                val interpolated = interpolateBrushStrokePoints(
                                                    lastPt = lastPt,
                                                    newPt = norm,
                                                    brushRadius = brushRadius,
                                                    isEraser = isEraserMode,
                                                    zoomScale = zoomScale
                                                )
                                                inProgressStrokes.addAll(interpolated)
                                            } else {
                                                inProgressStrokes.add(
                                                    BrushStrokePoint(
                                                        x = norm.x,
                                                        y = norm.y,
                                                        radius = brushRadius,
                                                        isEraser = isEraserMode
                                                    )
                                                )
                                            }
                                        }
                                    }
                                    MaskType.RADIAL_GRADIENT -> {
                                        val prevNorm = screenToNorm(prevSinglePos)
                                        if (draggingTarget != MaskDragTarget.NONE) {
                                            val dnx = norm.x - prevNorm.x
                                            val dny = norm.y - prevNorm.y
                                            val curIdx = latestSelectedIdx.value
                                            val updated = latestLayers.value.mapIndexed { idx, l ->
                                                if (idx == curIdx) {
                                                    if (draggingTarget == MaskDragTarget.CENTER_OR_START) {
                                                        l.copy(
                                                            radialCenterX = (l.radialCenterX + dnx).coerceIn(0.02f, 0.98f),
                                                            radialCenterY = (l.radialCenterY + dny).coerceIn(0.02f, 0.98f)
                                                        )
                                                    } else {
                                                        l.copy(
                                                            radialRadiusX = (l.radialRadiusX + dnx).coerceIn(0.05f, 0.85f),
                                                            radialRadiusY = (l.radialRadiusY + dny).coerceIn(0.05f, 0.85f)
                                                        )
                                                    }
                                                } else l
                                            }
                                            latestOnLayersUpdate.value(updated)
                                        }
                                    }
                                    MaskType.LINEAR_GRADIENT -> {
                                        if (draggingTarget != MaskDragTarget.NONE) {
                                            val prevNorm = screenToNorm(prevSinglePos)
                                            val dnx = norm.x - prevNorm.x
                                            val dny = norm.y - prevNorm.y
                                            val curIdx = latestSelectedIdx.value
                                            val updated = latestLayers.value.mapIndexed { idx, l ->
                                                if (idx == curIdx) {
                                                    if (draggingTarget == MaskDragTarget.CENTER_OR_START) {
                                                        l.copy(
                                                            linearStartX = (l.linearStartX + dnx).coerceIn(0.02f, 0.98f),
                                                            linearStartY = (l.linearStartY + dny).coerceIn(0.02f, 0.98f)
                                                        )
                                                    } else {
                                                        l.copy(
                                                            linearEndX = (l.linearEndX + dnx).coerceIn(0.02f, 0.98f),
                                                            linearEndY = (l.linearEndY + dny).coerceIn(0.02f, 0.98f)
                                                        )
                                                    }
                                                } else l
                                            }
                                            latestOnLayersUpdate.value(updated)
                                        }
                                    }
                                    else -> {}
                                }
                            }
                            prevSinglePos = currentPos
                        }
                    } while (event.changes.any { it.pressed })

                    // タッチ終了時: ブラシストロークの確定
                    if (!isMultiTouch && layer.type == MaskType.BRUSH && inProgressStrokes.isNotEmpty()) {
                        val curIdx = latestSelectedIdx.value
                        val curLayers = latestLayers.value
                        val latestLayer = curLayers.getOrNull(curIdx) ?: layer
                        val currentStrokes = latestLayer.brushStrokes.toMutableList()
                        currentStrokes.addAll(inProgressStrokes)
                        val mergedStrokes = if (currentStrokes.size > 1200) {
                            currentStrokes.takeLast(1200)
                        } else {
                            currentStrokes
                        }
                        val updatedLayers = curLayers.mapIndexed { idx, l ->
                            if (idx == curIdx) l.copy(brushStrokes = mergedStrokes) else l
                        }
                        latestOnLayersUpdate.value(updatedLayers)
                        inProgressStrokes.clear()
                    }
                }
            }
    )
}

/**
 * 画面左下に表示されるマスク操作HUDコントロール。
 */
@Composable
fun MaskFloatingHud(
    maskDisplayMode: MaskDisplayMode,
    onMaskDisplayModeChange: (MaskDisplayMode) -> Unit,
    overlayColor: MaskOverlayColor,
    onOverlayColorChange: (MaskOverlayColor) -> Unit,
    currentActiveLayer: MaskLayerState,
    isEraserMode: Boolean,
    onEraserModeToggle: () -> Unit,
    brushRadius: Float,
    onBrushRadiusChange: (Float) -> Unit,
    onClearBrushStrokes: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LightRumorTheme.colors
    Row(
        modifier = modifier
            .padding(start = 12.dp, bottom = 12.dp)
            .background(colors.surface.copy(alpha = 0.90f), RoundedCornerShape(3.dp))
            .border(1.dp, colors.borderSubtle, RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 表示モード切替: 適用エリア / 欠けたところ / 両方色分け
        Box(
            modifier = Modifier
                .background(colors.surfacePressed, RoundedCornerShape(2.dp))
                .border(1.dp, colors.accentAmber, RoundedCornerShape(2.dp))
                .clickable {
                    val nextMode = when (maskDisplayMode) {
                        MaskDisplayMode.APPLIED -> MaskDisplayMode.EXCLUDED
                        MaskDisplayMode.EXCLUDED -> MaskDisplayMode.DUAL_COLOR
                        MaskDisplayMode.DUAL_COLOR -> MaskDisplayMode.APPLIED
                    }
                    onMaskDisplayModeChange(nextMode)
                }
                .padding(horizontal = 8.dp, vertical = 5.dp)
        ) {
            Text(
                text = "表示: ${maskDisplayMode.label}",
                fontFamily = FontFamily.SansSerif,
                fontSize = 12.sp,
                color = colors.accentAmber,
                fontWeight = FontWeight.Bold
            )
        }

        // 4色ルビカラーセレクター
        MaskOverlayColor.entries.forEach { mc ->
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(mc.color, CircleShape)
                    .border(if (overlayColor == mc) 2.dp else 0.5.dp, Color.White, CircleShape)
                    .clickable { onOverlayColorChange(mc) }
            )
        }

        if (currentActiveLayer.type == MaskType.BRUSH) {
            // ペン / 消しゴム 切替
            Box(
                modifier = Modifier
                    .background(if (isEraserMode) colors.accentAmber else colors.surfacePressed, RoundedCornerShape(2.dp))
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(2.dp))
                .clickable { onEraserModeToggle() }
                .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isEraserMode) "消しゴム" else "ペン",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.sp,
                    color = if (isEraserMode) Color.Black else colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            }

            // ブラシサイズ切替 (15 -> 28 -> 45 -> 70 -> 15)
            Box(
                modifier = Modifier
                    .background(colors.surfacePressed, RoundedCornerShape(2.dp))
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(2.dp))
                    .clickable {
                        val nextRadius = when (brushRadius.toInt()) {
                            15 -> 28.0f
                            28 -> 45.0f
                            45 -> 70.0f
                            else -> 15.0f
                        }
                        onBrushRadiusChange(nextRadius)
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "太さ ${brushRadius.toInt()}",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 12.sp,
                    color = colors.accentAmber,
                    fontWeight = FontWeight.Bold
                )
            }

            // ストローク消去ボタン
            if (currentActiveLayer.brushStrokes.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .background(Color(0xFF882222), RoundedCornerShape(2.dp))
                        .clickable { onClearBrushStrokes() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "クリア",
                        fontFamily = FontFamily.SansSerif,
                        fontSize = 12.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
