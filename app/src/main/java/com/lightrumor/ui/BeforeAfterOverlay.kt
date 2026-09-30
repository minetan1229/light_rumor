package com.lightrumor.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.*
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

enum class CompareMode {
    Off,
    SplitVertical,   // Left = Before, Right = After
    SplitHorizontal, // Top = Before, Bottom = After
    SideBySide       // 2-Up Side by Side
}

fun buildPhotoDevelopColorMatrix(params: DevelopmentParams): ColorMatrix {
    val evScale = Math.pow(2.0, params.exposureEV.toDouble()).toFloat().coerceIn(0.05f, 20.0f)
    val cFactor = (params.contrast / 100f).coerceIn(-0.95f, 3.0f)
    val cScale = 1.0f + cFactor
    val cOffset = (-0.5f * cScale + 0.5f) * 255f
    val shadowBoost = (params.shadows * 0.35f + params.blacks * 0.25f)
    val highlightTweak = (params.highlights * 0.35f + params.whites * 0.25f)
    val totalLumaOffset = cOffset + (shadowBoost + highlightTweak) * 0.4f

    val kDiff = (params.kelvin - 5500f) / 5500f
    val rWb = (1.0f + kDiff * 0.45f).coerceIn(0.2f, 2.5f)
    val bWb = (1.0f - kDiff * 0.45f).coerceIn(0.2f, 2.5f)
    val gWb = (1.0f - (params.tint / 200f)).coerceIn(0.2f, 2.0f)
    val mWb = (1.0f + (params.tint / 200f)).coerceIn(0.2f, 2.0f)

    val clarityBonus = (params.clarity / 250f)
    val effectiveScale = (evScale * cScale * (1f + clarityBonus)).coerceAtLeast(0.01f)
    val sat = (((params.saturation + params.vibrance * 0.75f) / 100f) + 1.0f).coerceAtLeast(0.0f)

    var pR = 1.0f
    var pG = 1.0f
    var pB = 1.0f
    when (params.colorProfile) {
        "cinetone" -> { pR = 1.04f; pG = 0.98f; pB = 0.94f }
        "landscape" -> { pR = 0.96f; pG = 1.06f; pB = 1.12f }
        "portrait" -> { pR = 1.08f; pG = 1.02f; pB = 0.96f }
    }

    val isMono = params.isMonochrome || params.colorProfile == "monochrome"

    return if (isMono) {
        val w0 = params.monochromeWeights.getOrElse(0) { 0.18f }
        val w1 = params.monochromeWeights.getOrElse(1) { 0.24f }
        val w2 = params.monochromeWeights.getOrElse(2) { 0.22f }
        val w3 = params.monochromeWeights.getOrElse(3) { 0.16f }
        val w4 = params.monochromeWeights.getOrElse(4) { 0.08f }
        val w5 = params.monochromeWeights.getOrElse(5) { 0.06f }
        val w6 = params.monochromeWeights.getOrElse(6) { 0.03f }
        val w7 = params.monochromeWeights.getOrElse(7) { 0.03f }

        // 8色バンドの重みをRGB輝度ベクトルへ射影合成
        val effR = (w0 * 1.0f + w1 * 0.70f + w2 * 0.50f + w6 * 0.35f + w7 * 0.60f)
        val effG = (w1 * 0.30f + w2 * 0.50f + w3 * 1.00f + w4 * 0.50f)
        val effB = (w4 * 0.50f + w5 * 1.00f + w6 * 0.65f + w7 * 0.40f)

        val totalEff = (effR + effG + effB).coerceAtLeast(0.001f)
        val nR = (effR / totalEff) * effectiveScale
        val nG = (effG / totalEff) * effectiveScale
        val nB = (effB / totalEff) * effectiveScale

        ColorMatrix(
            floatArrayOf(
                nR, nG, nB, 0f, totalLumaOffset,
                nR, nG, nB, 0f, totalLumaOffset,
                nR, nG, nB, 0f, totalLumaOffset,
                0f, 0f, 0f, 1f, 0f
            )
        )
    } else {
        val lumR = 0.2126f
        val lumG = 0.7152f
        val lumB = 0.0722f
        val invSat = 1.0f - sat
        val mR = (invSat * lumR + sat) * effectiveScale * rWb * pR * mWb
        val mG = (invSat * lumG + sat) * effectiveScale * gWb * pG
        val mB = (invSat * lumB + sat) * effectiveScale * bWb * pB
        val offR = (invSat * lumR) * effectiveScale
        val offG = (invSat * lumG) * effectiveScale
        val offB = (invSat * lumB) * effectiveScale

        // ベースのトーン・WB・露出行列 B (3x3)
        // 行0: [mR, offG, offB]
        // 行1: [offR, mG, offB]
        // 行2: [offR, offG, mB]
        val b00 = mR;   val b01 = offG; val b02 = offB
        val b10 = offR; val b11 = mG;   val b12 = offB
        val b20 = offR; val b21 = offG; val b22 = mB

        // 8色HSLバンドおよびプライマリキャリブレーションの補正行列 C (3x3) を単位行列から構築
        var c00 = 1.0f; var c01 = 0.0f; var c02 = 0.0f
        var c10 = 0.0f; var c11 = 1.0f; var c12 = 0.0f
        var c20 = 0.0f; var c21 = 0.0f; var c22 = 1.0f

        // プライマリキャリブレーションの適用
        val prH = params.primaryRed.hueShift * 0.005f
        val prS = params.primaryRed.saturationShift * 0.005f
        c10 += prH; c20 -= prH; c00 += prS; c10 -= prS * 0.5f; c20 -= prS * 0.5f

        val pgH = params.primaryGreen.hueShift * 0.005f
        val pgS = params.primaryGreen.saturationShift * 0.005f
        c01 -= pgH; c21 += pgH; c11 += pgS; c01 -= pgS * 0.5f; c21 -= pgS * 0.5f

        val pbH = params.primaryBlue.hueShift * 0.005f
        val pbS = params.primaryBlue.saturationShift * 0.005f
        c12 -= pbH; c02 += pbH; c22 += pbS; c02 -= pbS * 0.5f; c12 -= pbS * 0.5f

        // 8-Color HSL バンドの寄与を加算
        if (params.hslBands.size >= 8) {
            // Band 0: Red
            val b0 = params.hslBands[0]
            val h0 = b0.hueShift * 0.005f; val s0 = b0.saturation * 0.006f; val l0 = b0.luminance * 0.005f
            c10 += h0; c20 -= h0
            c00 += s0 + l0; c10 -= s0 * 0.5f; c20 -= s0 * 0.5f

            // Band 1: Orange
            val b1 = params.hslBands[1]
            val h1 = b1.hueShift * 0.004f; val s1 = b1.saturation * 0.004f; val l1 = b1.luminance * 0.004f
            c01 -= h1; c10 += h1
            c00 += s1 * 0.6f + l1 * 0.6f; c11 += s1 * 0.4f + l1 * 0.4f; c20 -= s1 * 0.3f

            // Band 2: Yellow
            val b2 = params.hslBands[2]
            val h2 = b2.hueShift * 0.005f; val s2 = b2.saturation * 0.005f; val l2 = b2.luminance * 0.004f
            c01 -= h2; c10 += h2
            c00 += s2 * 0.5f + l2 * 0.5f; c11 += s2 * 0.5f + l2 * 0.5f; c22 -= s2 * 0.5f

            // Band 3: Green
            val b3 = params.hslBands[3]
            val h3 = b3.hueShift * 0.005f; val s3 = b3.saturation * 0.006f; val l3 = b3.luminance * 0.005f
            c01 -= h3; c21 += h3
            c11 += s3 + l3; c01 -= s3 * 0.5f; c21 -= s3 * 0.5f

            // Band 4: Aqua
            val b4 = params.hslBands[4]
            val h4 = b4.hueShift * 0.004f; val s4 = b4.saturation * 0.004f; val l4 = b4.luminance * 0.004f
            c12 -= h4; c21 += h4
            c11 += s4 * 0.5f + l4 * 0.5f; c22 += s4 * 0.5f + l4 * 0.5f; c00 -= s4 * 0.3f

            // Band 5: Blue
            val b5 = params.hslBands[5]
            val h5 = b5.hueShift * 0.005f; val s5 = b5.saturation * 0.006f; val l5 = b5.luminance * 0.005f
            c12 -= h5; c02 += h5
            c22 += s5 + l5; c02 -= s5 * 0.5f; c12 -= s5 * 0.5f

            // Band 6: Purple
            val b6 = params.hslBands[6]
            val h6 = b6.hueShift * 0.004f; val s6 = b6.saturation * 0.004f; val l6 = b6.luminance * 0.004f
            c02 += h6; c20 -= h6
            c22 += s6 * 0.6f + l6 * 0.6f; c00 += s6 * 0.4f + l6 * 0.4f; c11 -= s6 * 0.3f

            // Band 7: Magenta
            val b7 = params.hslBands[7]
            val h7 = b7.hueShift * 0.005f; val s7 = b7.saturation * 0.005f; val l7 = b7.luminance * 0.004f
            c20 += h7; c02 -= h7
            c00 += s7 * 0.5f + l7 * 0.5f; c22 += s7 * 0.5f + l7 * 0.5f; c11 -= s7 * 0.5f
        }

        // 行列積 F = C * B
        val f00 = c00 * b00 + c01 * b10 + c02 * b20
        val f01 = c00 * b01 + c01 * b11 + c02 * b21
        val f02 = c00 * b02 + c01 * b12 + c02 * b22

        val f10 = c10 * b00 + c11 * b10 + c12 * b20
        val f11 = c10 * b01 + c11 * b11 + c12 * b21
        val f12 = c10 * b02 + c11 * b12 + c12 * b22

        val f20 = c20 * b00 + c21 * b10 + c22 * b20
        val f21 = c20 * b01 + c21 * b11 + c22 * b21
        val f22 = c20 * b02 + c21 * b12 + c22 * b22

        ColorMatrix(
            floatArrayOf(
                f00, f01, f02, 0f, totalLumaOffset,
                f10, f11, f12, 0f, totalLumaOffset,
                f20, f21, f22, 0f, totalLumaOffset,
                0f,  0f,  0f,  1f, 0f
            )
        )
    }
}

/**
 * BeforeAfterOverlay: 4-Way Photographic Comparison & In-Viewport Local Masking Engine.
 */
@Composable
fun BeforeAfterOverlay(
    originalBitmap: Bitmap?,
    developedBitmap: Bitmap?,
    compareMode: CompareMode,
    onCompareModeChange: (CompareMode) -> Unit,
    params: DevelopmentParams = DevelopmentParams(),
    maskLayers: List<MaskLayerState> = emptyList(),
    selectedMaskIndex: Int = 0,
    isMaskMode: Boolean = false,
    onMaskLayersChange: ((List<MaskLayerState>) -> Unit)? = null,
    geometry: CropTransformParams = CropTransformParams(),
    modifier: Modifier = Modifier
) {
    val colors = LightRumorTheme.colors
    var isHoldBefore by remember { mutableStateOf(false) }
    var splitFractionX by remember { mutableFloatStateOf(0.5f) }
    var splitFractionY by remember { mutableFloatStateOf(0.5f) }
    var overlayColor by remember { mutableStateOf(MaskOverlayColor.RUBY_RED) }
    var maskDisplayMode by remember { mutableStateOf(MaskDisplayMode.APPLIED) }
    var showMaskOverlay by remember { mutableStateOf(true) }

    // ズーム・パン状態
    var zoomScale by remember { mutableFloatStateOf(1.0f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    // マスクレイヤー状態
    var localMaskLayers by remember(maskLayers) { mutableStateOf(maskLayers) }
    val currentActiveLayer = localMaskLayers.getOrNull(selectedMaskIndex)

    // ブラシ（ペン）描画用リアルタイムストロークバッファ
    val inProgressStrokes = remember { mutableStateListOf<BrushStrokePoint>() }
    var isEraserMode by remember { mutableStateOf(false) }
    var brushRadius by remember { mutableFloatStateOf(28.0f) }

    val developColorMatrix = remember(params) { buildPhotoDevelopColorMatrix(params) }
    val developColorFilter = remember(developColorMatrix) { ColorFilter.colorMatrix(developColorMatrix) }

    // 非マスクモードかつ比較Off時のジェスチャー: ダブルタップ切替、ピンチズーム、拡大時パン、等倍時長押しRAW比較
    // 非マスクモード時のジェスチャー:
    // - ダブルタップ切替（1x <=> 2.5x）
    // - 比較Offかつ等倍時の長押しRAW比較（触れた瞬間ではなく一定ホールドで発火）
    // - 2本指ピンチズーム（全比較モード共通）
    // - 拡大時（zoomScale > 1.05f）の写真ドラッグパン（全比較モード共通）
    val outerModifier = if (!isMaskMode) {
        modifier
            .fillMaxSize()
            .clipToBounds()
            .pointerInput(compareMode, zoomScale > 1.05f) {
                detectTapGestures(
                    onDoubleTap = {
                        if (zoomScale > 1.1f) {
                            zoomScale = 1.0f
                            panOffset = Offset.Zero
                        } else {
                            zoomScale = 2.5f
                        }
                    },
                    onLongPress = {
                        // 拡大時ではなく、比較Offの場合のみ長押し比較（RAW原画表示）を行う
                        // onLongPressコールバックが発火した時点でのみisHoldBeforeを操作
                    },
                    onPress = {
                        if (compareMode == CompareMode.Off && zoomScale <= 1.05f) {
                            val isLongPressed = try {
                                kotlinx.coroutines.withTimeout(350L) {
                                    tryAwaitRelease()
                                    false
                                }
                            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                                true
                            }
                            if (isLongPressed) {
                                isHoldBefore = true
                                try {
                                    tryAwaitRelease()
                                } finally {
                                    isHoldBefore = false
                                }
                            }
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var prevCentroid = Offset.Zero
                    var prevSpan = 0f
                    val totalW = size.width.toFloat()
                    val totalH = size.height.toFloat()
                    var isDragging = false
                    var totalDrag = Offset.Zero

                    do {
                        val event = awaitPointerEvent()
                        val pressedPointers = event.changes.filter { it.pressed }

                        if (pressedPointers.size >= 2) {
                            val p1 = pressedPointers[0].position
                            val p2 = pressedPointers[1].position
                            val centroid = (p1 + p2) / 2f
                            val span = (p1 - p2).getDistance()

                            if (prevSpan > 0f) {
                                val zoomFactor = span / prevSpan
                                val newScale = (zoomScale * zoomFactor).coerceIn(1.0f, 6.0f)
                                val panDelta = centroid - prevCentroid
                                zoomScale = newScale
                                panOffset = clampOffset(panOffset + panDelta, newScale, totalW, totalH)
                            }
                            prevCentroid = centroid
                            prevSpan = span
                            event.changes.forEach { it.consume() }

                        } else if (pressedPointers.size == 1 && zoomScale > 1.05f) {
                            prevSpan = 0f
                            val p = pressedPointers[0]
                            val dragDelta = p.position - p.previousPosition
                            totalDrag += dragDelta
                            if (!isDragging && totalDrag.getDistance() > touchSlop) {
                                isDragging = true
                            }
                            if (isDragging) {
                                panOffset = clampOffset(panOffset + dragDelta, zoomScale, totalW, totalH)
                                p.consume()
                            }
                        } else {
                            prevSpan = 0f
                        }
                    } while (event.changes.any { it.pressed })
                }
            }
    } else {
        modifier
            .fillMaxSize()
            .clipToBounds()
    }

    Box(modifier = outerModifier) {
        val activeBitmap = if (isHoldBefore) originalBitmap else (developedBitmap ?: originalBitmap)
        val activeFilter = if (isHoldBefore) null else developColorFilter

        // ズーム・パンが適用されるコンテンツレイヤー
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
        ) {

        val totalRotation = (geometry.rotationSteps * 90f) + geometry.rotationDegrees
        val scaleX = if (geometry.flipHorizontal) -1f else 1f
        val scaleY = if (geometry.flipVertical) -1f else 1f
        val developedGeometryModifier = Modifier.graphicsLayer {
            rotationZ = totalRotation
            this.scaleX = scaleX
            this.scaleY = scaleY
            rotationX = geometry.perspectiveVertical * 0.3f
            rotationY = geometry.perspectiveHorizontal * 0.3f
        }

        when (compareMode) {
            CompareMode.Off -> {
                activeBitmap?.let { bmp ->
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "写真プレビュー",
                        contentScale = ContentScale.Fit,
                        colorFilter = activeFilter,
                        filterQuality = FilterQuality.Medium,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (!isHoldBefore) {
                                    developedGeometryModifier
                                } else {
                                    Modifier
                                }
                            )
                    )
                }
            }

            CompareMode.SplitVertical -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(zoomScale > 1.05f) {
                            if (zoomScale <= 1.05f) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val totalW = size.width.toFloat()
                                    if (totalW > 0f) {
                                        splitFractionX = (splitFractionX + dragAmount.x / totalW).coerceIn(0.02f, 0.98f)
                                    }
                                }
                            }
                        }
                ) {
                    (developedBitmap ?: originalBitmap)?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "補正後",
                            contentScale = ContentScale.Fit,
                            colorFilter = developColorFilter,
                            filterQuality = FilterQuality.Medium,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(developedGeometryModifier)
                        )
                    }

                    originalBitmap?.let { bmp ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(FractionalRectShape(rightFraction = splitFractionX, bottomFraction = 1f))
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "補正前",
                                contentScale = ContentScale.Fit,
                                colorFilter = null,
                                filterQuality = FilterQuality.Medium,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dividerX = size.width * splitFractionX
                        drawLine(
                            color = colors.borderStrong,
                            start = Offset(dividerX, 0f),
                            end = Offset(dividerX, size.height),
                            strokeWidth = 1.5.dp.toPx()
                        )
                        // Precision Reticle Handle
                        drawCircle(color = colors.surface, radius = 9.dp.toPx(), center = Offset(dividerX, size.height / 2f))
                        drawCircle(color = colors.accentAmber, radius = 9.dp.toPx(), center = Offset(dividerX, size.height / 2f), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()))
                        drawCircle(color = colors.accentAmber, radius = 2.dp.toPx(), center = Offset(dividerX, size.height / 2f))
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("補正前 (ORIGINAL)", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = colors.textSecondary)
                        Text("補正後 (DEVELOPED)", fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = colors.accentAmber)
                    }
                }
            }

            CompareMode.SplitHorizontal -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(zoomScale > 1.05f) {
                            if (zoomScale <= 1.05f) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    val totalH = size.height.toFloat()
                                    if (totalH > 0f) {
                                        splitFractionY = (splitFractionY + dragAmount.y / totalH).coerceIn(0.02f, 0.98f)
                                    }
                                }
                            }
                        }
                ) {
                    (developedBitmap ?: originalBitmap)?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "補正後",
                            contentScale = ContentScale.Fit,
                            colorFilter = developColorFilter,
                            filterQuality = FilterQuality.Medium,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(developedGeometryModifier)
                        )
                    }

                    originalBitmap?.let { bmp ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(FractionalRectShape(rightFraction = 1f, bottomFraction = splitFractionY))
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "補正前",
                                contentScale = ContentScale.Fit,
                                colorFilter = null,
                                filterQuality = FilterQuality.Medium,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val dividerY = size.height * splitFractionY
                        drawLine(
                            color = colors.borderStrong,
                            start = Offset(0f, dividerY),
                            end = Offset(size.width, dividerY),
                            strokeWidth = 1.5.dp.toPx()
                        )
                        // Precision Reticle Handle
                        drawCircle(color = colors.surface, radius = 9.dp.toPx(), center = Offset(size.width / 2f, dividerY))
                        drawCircle(color = colors.accentAmber, radius = 9.dp.toPx(), center = Offset(size.width / 2f, dividerY), style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx()))
                        drawCircle(color = colors.accentAmber, radius = 2.dp.toPx(), center = Offset(size.width / 2f, dividerY))
                    }
                }
            }

            CompareMode.SideBySide -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(1.dp, colors.borderSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        originalBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "補正前",
                                contentScale = ContentScale.Fit,
                                colorFilter = null,
                                filterQuality = FilterQuality.Medium
                            )
                        }
                        Text(
                            text = "補正前",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = colors.textSecondary,
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(1.dp, colors.borderSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        (developedBitmap ?: originalBitmap)?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "補正後",
                                contentScale = ContentScale.Fit,
                                colorFilter = developColorFilter,
                                filterQuality = FilterQuality.Medium,
                                modifier = Modifier.then(developedGeometryModifier)
                            )
                        }
                        Text(
                            text = "補正後",
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = colors.accentAmber,
                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                        )
                    }
                }
            }
        }

        // ---------------------------------------------------------------------
        // IN-VIEWPORT MASK OVERLAY CANVAS (ズーム・パンレイヤー内に描画)
        // ---------------------------------------------------------------------
        if (isMaskMode && currentActiveLayer != null && showMaskOverlay && (compareMode == CompareMode.Off || compareMode == CompareMode.SplitVertical || compareMode == CompareMode.SplitHorizontal)) {
            MaskViewportOverlay(
                activeBitmap = activeBitmap,
                currentActiveLayer = currentActiveLayer,
                overlayColor = overlayColor,
                maskDisplayMode = maskDisplayMode,
                zoomScale = zoomScale,
                inProgressStrokes = inProgressStrokes,
                compareMode = compareMode,
                splitFractionX = splitFractionX,
                splitFractionY = splitFractionY
            )
        }


            // -----------------------------------------------------------------
            // COMPOSITION GUIDES & CROP RETICLE OVERLAY
            // -----------------------------------------------------------------
            val imgW = (activeBitmap?.width ?: 1).toFloat()
            val imgH = (activeBitmap?.height ?: 1).toFloat()
            val hasCrop = geometry.cropW < 0.999f || geometry.cropH < 0.999f || geometry.cropX > 0.001f || geometry.cropY > 0.001f
            val hasGuide = geometry.guide != CompositionGuide.NONE

            if ((hasCrop || hasGuide) && !isHoldBefore) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val fitted = calculateFittedRect(size.width, size.height, imgW, imgH)
                    val cropLeft = fitted.left + geometry.cropX * fitted.width
                    val cropTop = fitted.top + geometry.cropY * fitted.height
                    val cropWidth = geometry.cropW * fitted.width
                    val cropHeight = geometry.cropH * fitted.height
                    val cropRight = cropLeft + cropWidth
                    val cropBottom = cropTop + cropHeight

                    // 1. クロップ外周のディミング＆操作枠
                    if (hasCrop) {
                        // 外側の半透明マスク
                        drawRect(
                            color = Color.Black.copy(alpha = 0.55f),
                            topLeft = Offset(fitted.left, fitted.top),
                            size = Size(fitted.width, cropTop - fitted.top)
                        )
                        drawRect(
                            color = Color.Black.copy(alpha = 0.55f),
                            topLeft = Offset(fitted.left, cropBottom),
                            size = Size(fitted.width, fitted.bottom - cropBottom)
                        )
                        drawRect(
                            color = Color.Black.copy(alpha = 0.55f),
                            topLeft = Offset(fitted.left, cropTop),
                            size = Size(cropLeft - fitted.left, cropHeight)
                        )
                        drawRect(
                            color = Color.Black.copy(alpha = 0.55f),
                            topLeft = Offset(cropRight, cropTop),
                            size = Size(fitted.right - cropRight, cropHeight)
                        )

                        // クロップ枠線
                        drawRect(
                            color = Color.White.copy(alpha = 0.9f),
                            topLeft = Offset(cropLeft, cropTop),
                            size = Size(cropWidth, cropHeight),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                        )

                        // 4隅のメカニカルコーナーブラケット
                        val cLen = 16.dp.toPx()
                        val cThick = 3.dp.toPx()
                        val cColor = colors.accentAmber
                        // Top-Left
                        drawLine(cColor, Offset(cropLeft - 1, cropTop), Offset(cropLeft + cLen, cropTop), cThick)
                        drawLine(cColor, Offset(cropLeft, cropTop - 1), Offset(cropLeft, cropTop + cLen), cThick)
                        // Top-Right
                        drawLine(cColor, Offset(cropRight - cLen, cropTop), Offset(cropRight + 1, cropTop), cThick)
                        drawLine(cColor, Offset(cropRight, cropTop - 1), Offset(cropRight, cropTop + cLen), cThick)
                        // Bottom-Left
                        drawLine(cColor, Offset(cropLeft - 1, cropBottom), Offset(cropLeft + cLen, cropBottom), cThick)
                        drawLine(cColor, Offset(cropLeft, cropBottom - cLen), Offset(cropLeft, cropBottom + 1), cThick)
                        // Bottom-Right
                        drawLine(cColor, Offset(cropRight - cLen, cropBottom), Offset(cropRight + 1, cropBottom), cThick)
                        drawLine(cColor, Offset(cropRight, cropBottom - cLen), Offset(cropRight, cropBottom + 1), cThick)
                    }

                    // 2. 構図ガイドの描画 (ターゲット領域はクロップ枠内、無ければ写真領域全体)
                    if (hasGuide) {
                        val gx = if (hasCrop) cropLeft else fitted.left
                        val gy = if (hasCrop) cropTop else fitted.top
                        val gw = if (hasCrop) cropWidth else fitted.width
                        val gh = if (hasCrop) cropHeight else fitted.height
                        val guideColor = colors.accentCyan.copy(alpha = 0.75f)
                        val strokeW = 1.dp.toPx()

                        when (geometry.guide) {
                            CompositionGuide.RULE_OF_THIRDS -> {
                                drawLine(guideColor, Offset(gx + gw / 3f, gy), Offset(gx + gw / 3f, gy + gh), strokeW)
                                drawLine(guideColor, Offset(gx + 2f * gw / 3f, gy), Offset(gx + 2f * gw / 3f, gy + gh), strokeW)
                                drawLine(guideColor, Offset(gx, gy + gh / 3f), Offset(gx + gw, gy + gh / 3f), strokeW)
                                drawLine(guideColor, Offset(gx, gy + 2f * gh / 3f), Offset(gx + gw, gy + 2f * gh / 3f), strokeW)
                            }
                            CompositionGuide.GOLDEN_RATIO -> {
                                val phi = 0.618f
                                val invPhi = 1.0f - phi
                                drawLine(guideColor, Offset(gx + gw * invPhi, gy), Offset(gx + gw * invPhi, gy + gh), strokeW)
                                drawLine(guideColor, Offset(gx + gw * phi, gy), Offset(gx + gw * phi, gy + gh), strokeW)
                                drawLine(guideColor, Offset(gx, gy + gh * invPhi), Offset(gx + gw, gy + gh * invPhi), strokeW)
                                drawLine(guideColor, Offset(gx, gy + gh * phi), Offset(gx + gw, gy + gh * phi), strokeW)
                            }
                            CompositionGuide.DIAGONALS -> {
                                drawLine(guideColor, Offset(gx, gy), Offset(gx + gw, gy + gh), strokeW)
                                drawLine(guideColor, Offset(gx + gw, gy), Offset(gx, gy + gh), strokeW)
                            }
                            CompositionGuide.GRID -> {
                                for (i in 1..4) {
                                    val fx = gx + gw * (i / 5f)
                                    drawLine(guideColor.copy(alpha = 0.45f), Offset(fx, gy), Offset(fx, gy + gh), strokeW)
                                    val fy = gy + gh * (i / 5f)
                                    drawLine(guideColor.copy(alpha = 0.45f), Offset(gx, fy), Offset(gx + gw, fy), strokeW)
                                }
                            }
                            CompositionGuide.GOLDEN_SPIRAL -> {
                                // 黄金螺旋の補助グリッドと螺旋弧
                                drawLine(guideColor, Offset(gx + gw * 0.618f, gy), Offset(gx + gw * 0.618f, gy + gh), strokeW)
                                drawLine(guideColor, Offset(gx + gw * 0.618f, gy + gh * 0.618f), Offset(gx + gw, gy + gh * 0.618f), strokeW)
                                val spiralPath = Path().apply {
                                    moveTo(gx, gy + gh)
                                    cubicTo(gx, gy, gx + gw * 0.618f, gy, gx + gw * 0.618f, gy + gh * 0.618f)
                                }
                                drawPath(spiralPath, guideColor, style = androidx.compose.ui.graphics.drawscope.Stroke(width = strokeW * 1.5f))
                            }
                            CompositionGuide.NONE -> {}
                        }
                    }
                }
            }
        }

        // マスクが0件の時のクイック追加案内
        if (isMaskMode && maskLayers.isEmpty()) {
            MaskEmptyQuickBar(
                brushRadius = brushRadius,
                onAddMask = { newLayer ->
                    onMaskLayersChange?.invoke(listOf(newLayer))
                },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }

        // マスクモード時のインタラクティブ入力（2本指ピンチズーム・パン ＆ 1本指ペン描画/ピン移動）
        if (isMaskMode && currentActiveLayer != null && showMaskOverlay && (compareMode == CompareMode.Off || compareMode == CompareMode.SplitVertical || compareMode == CompareMode.SplitHorizontal)) {
            MaskGestureOverlay(
                activeBitmap = activeBitmap,
                currentActiveLayer = currentActiveLayer,
                selectedMaskIndex = selectedMaskIndex,
                localMaskLayers = localMaskLayers,
                zoomScale = zoomScale,
                panOffset = panOffset,
                isEraserMode = isEraserMode,
                brushRadius = brushRadius,
                inProgressStrokes = inProgressStrokes,
                onZoomPanChange = { newScale, newPan ->
                    zoomScale = newScale
                    panOffset = newPan
                },
                onLayersUpdate = { updatedLayers ->
                    localMaskLayers = updatedLayers
                    onMaskLayersChange?.invoke(updatedLayers)
                }
            )
        }

        // Bottom-left Mask Overlay Control HUD (表示モード・ルビ色・ブラシ設定・全消去)
        if (isMaskMode && currentActiveLayer != null && showMaskOverlay && (compareMode == CompareMode.Off || compareMode == CompareMode.SplitVertical || compareMode == CompareMode.SplitHorizontal)) {
            MaskFloatingHud(
                maskDisplayMode = maskDisplayMode,
                onMaskDisplayModeChange = { maskDisplayMode = it },
                overlayColor = overlayColor,
                onOverlayColorChange = { overlayColor = it },
                currentActiveLayer = currentActiveLayer,
                isEraserMode = isEraserMode,
                onEraserModeToggle = { isEraserMode = !isEraserMode },
                brushRadius = brushRadius,
                onBrushRadiusChange = { brushRadius = it },
                onClearBrushStrokes = {
                    val updatedLayers = localMaskLayers.mapIndexed { idx, l ->
                        if (idx == selectedMaskIndex) l.copy(brushStrokes = emptyList()) else l
                    }
                    localMaskLayers = updatedLayers
                    onMaskLayersChange?.invoke(updatedLayers)
                },
                modifier = Modifier.align(Alignment.BottomStart)
            )
        }


        // Hold-to-compare banner
        if (isHoldBefore) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .background(Color(0xCC000000), RoundedCornerShape(3.dp))
                    .border(1.dp, colors.accentAmber, RoundedCornerShape(3.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "原画 RAW（長押し中）",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = colors.accentAmber
                )
            }
        }

        // Compare Mode Controller Bar & Zoom Toggle (Top Right)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ズーム倍率ボタン (タップで 1.0x 全体 ⇔ 2.5x 等倍 を切替)
            Box(
                modifier = Modifier
                    .background(
                        if (zoomScale > 1.1f) colors.accentAmber else colors.surface.copy(alpha = 0.85f),
                        RoundedCornerShape(3.dp)
                    )
                    .border(1.dp, if (zoomScale > 1.1f) colors.accentAmber else colors.borderSubtle, RoundedCornerShape(3.dp))
                    .clickable {
                        if (zoomScale > 1.1f) {
                            zoomScale = 1.0f
                            panOffset = Offset.Zero
                        } else {
                            zoomScale = 2.5f
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${"%.1f".format(zoomScale)}x ${if (zoomScale > 1.1f) "等倍" else "全体"}",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (zoomScale > 1.1f) Color.Black else colors.textPrimary
                )
            }

            Row(
                modifier = Modifier
                    .background(colors.surface.copy(alpha = 0.85f), RoundedCornerShape(3.dp))
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(3.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompareTabButton("オフ", active = compareMode == CompareMode.Off) {
                    onCompareModeChange(CompareMode.Off)
                }
                CompareTabButton("左右分割", active = compareMode == CompareMode.SplitVertical) {
                    onCompareModeChange(CompareMode.SplitVertical)
                }
                CompareTabButton("上下分割", active = compareMode == CompareMode.SplitHorizontal) {
                    onCompareModeChange(CompareMode.SplitHorizontal)
                }
                CompareTabButton("並列", active = compareMode == CompareMode.SideBySide) {
                    onCompareModeChange(CompareMode.SideBySide)
                }
            }
        }
    }
}

@Composable
private fun CompareTabButton(text: String, active: Boolean, onClick: () -> Unit) {
    val colors = LightRumorTheme.colors
    Box(
        modifier = Modifier
            .background(if (active) colors.accentAmber else colors.surfacePressed, RoundedCornerShape(2.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = FontFamily.SansSerif,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            color = if (active) Color.Black else colors.textPrimary
        )
    }
}

