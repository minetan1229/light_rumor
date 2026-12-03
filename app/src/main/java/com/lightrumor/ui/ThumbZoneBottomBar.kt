package com.lightrumor.ui

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.*
import kotlinx.coroutines.launch

enum class ThumbTab(val title: String) {
    Light("ライト"),
    Color("カラー"),
    Mixer("ミキサー"),
    Detail("ディテール"),
    Optics("レンズ"),
    Geometry("変形"),
    Exif("EXIF")
}

/**
 * ThumbZoneBottomBar: Human-Engineered Bottom 35% Control Center.
 * - 縦スクロールと干渉しない水平ドラッグ対応
 * - カラー／モノクロの完全統合切替
 * - 現在の写真プレビューに即応したリアル写真カラープロファイルサムネイル
 */
@Composable
fun ThumbZoneBottomBar(
    params: DevelopmentParams,
    onParamsChange: (DevelopmentParams) -> Unit,
    onParamsChangeFinished: (() -> Unit)? = null,
    previewBitmap: Bitmap? = null,
    hapticManager: HapticManager?,
    onOpenPrecisionDial: (label: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String, fineStep: Float, onUpdate: (Float) -> Unit) -> Unit,
    photoItem: PhotoItem? = null,
    onMetadataChange: ((CullingItemMetadata) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LightRumorTheme.colors
    var activeTab by remember { mutableStateOf(ThumbTab.Light) }

    // 現在の写真の縮小サムネイルを元にしたカラープロファイルアイテムの生成
    var profileItems by remember { mutableStateOf(createLiveProfileItems(null)) }
    var filterItems by remember { mutableStateOf(createLiveFilterItems(null)) }

    LaunchedEffect(previewBitmap) {
        if (previewBitmap != null) {
            val (profiles, filters) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                createLiveProfileItems(previewBitmap) to createLiveFilterItems(previewBitmap)
            }
            profileItems = profiles
            filterItems = filters
        } else {
            profileItems = createLiveProfileItems(null)
            filterItems = createLiveFilterItems(null)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .background(colors.surface)
            .border(width = 1.dp, color = colors.borderStrong)
    ) {
        // 1. Primary Tool Tabs (Scrollable horizontal thumb strip)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface)
                .padding(vertical = 4.dp, horizontal = 8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ThumbTab.entries.forEach { tab ->
                val isSelected = tab == activeTab
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .background(
                            if (isSelected) colors.accentAmber.copy(alpha = 0.12f) else colors.surfaceElevated,
                            LightRumorShapes.Panel
                        )
                        .border(
                            1.dp,
                            if (isSelected) colors.accentAmber else colors.borderSubtle,
                            LightRumorShapes.Panel
                        )
                        .clickable {
                            if (activeTab != tab) {
                                hapticManager?.performDialTick()
                                activeTab = tab
                            }
                        }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.title,
                        style = LightRumorTheme.typography.Tab,
                        color = if (isSelected) colors.accentAmber else colors.textSecondary
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.borderSubtle)
        )

        // 2. Active Tab Content (Lightroom Precision Sliders & Real Photo Thumbnails)
        AnimatedContent(
            targetState = activeTab,
            transitionSpec = {
                fadeIn(animationSpec = tween(LightRumorMotionSpecs.DURATION_SNAP_MS, easing = LightRumorMotionSpecs.PanelSlideEasing)) togetherWith
                fadeOut(animationSpec = tween(LightRumorMotionSpecs.DURATION_FADE_MS))
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            label = "ThumbTabContent"
        ) { tab ->
            Box(
                modifier = Modifier.fillMaxSize()
            ) {
                when (tab) {
                    ThumbTab.Light -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 4.dp, bottom = 16.dp)
                        ) {
                        LightroomSlider(
                            label = "露出",
                            value = params.exposureEV,
                            onValueChange = { onParamsChange(params.copy(exposureEV = it)) },
                            onValueChangeFinished = onParamsChangeFinished,
                            range = -5.0f..5.0f,
                            defaultValue = 0.0f,
                            unit = "EV",
                            step = 0.05f,
                            hapticManager = hapticManager,
                            onLongPressDial = {
                                onOpenPrecisionDial("露出", params.exposureEV, -5.0f..5.0f, "EV", 0.01f) {
                                    onParamsChange(params.copy(exposureEV = it))
                                    onParamsChangeFinished?.invoke()
                                }
                            }
                        )

                        LightroomSlider(
                            label = "コントラスト",
                            value = params.contrast,
                            onValueChange = { onParamsChange(params.copy(contrast = it)) },
                            onValueChangeFinished = onParamsChangeFinished,
                            range = -100f..100f,
                            defaultValue = 0f,
                            unit = "%",
                            displayDecimals = 0,
                            step = 1f,
                            hapticManager = hapticManager,
                            onLongPressDial = {
                                onOpenPrecisionDial("コントラスト", params.contrast, -100f..100f, "%", 1f) {
                                    onParamsChange(params.copy(contrast = it))
                                    onParamsChangeFinished?.invoke()
                                }
                            }
                        )

                        LightroomSlider(
                            label = "ハイライト",
                            value = params.highlights,
                            onValueChange = { onParamsChange(params.copy(highlights = it)) },
                            onValueChangeFinished = onParamsChangeFinished,
                            range = -100f..100f,
                            defaultValue = 0f,
                            unit = "%",
                            displayDecimals = 0,
                            step = 1f,
                            hapticManager = hapticManager
                        )

                        LightroomSlider(
                            label = "シャドウ",
                            value = params.shadows,
                            onValueChange = { onParamsChange(params.copy(shadows = it)) },
                            onValueChangeFinished = onParamsChangeFinished,
                            range = -100f..100f,
                            defaultValue = 0f,
                            unit = "%",
                            displayDecimals = 0,
                            step = 1f,
                            hapticManager = hapticManager
                        )

                        LightroomSlider(
                            label = "白レベル",
                            value = params.whites,
                            onValueChange = { onParamsChange(params.copy(whites = it)) },
                            onValueChangeFinished = onParamsChangeFinished,
                            range = -100f..100f,
                            defaultValue = 0f,
                            unit = "%",
                            displayDecimals = 0,
                            step = 1f,
                            hapticManager = hapticManager
                        )

                        LightroomSlider(
                            label = "黒レベル",
                            value = params.blacks,
                            onValueChange = { onParamsChange(params.copy(blacks = it)) },
                            onValueChangeFinished = onParamsChangeFinished,
                            range = -100f..100f,
                            defaultValue = 0f,
                            unit = "%",
                            displayDecimals = 0,
                            step = 1f,
                            hapticManager = hapticManager
                        )
                        }
                    }

                    ThumbTab.Color -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 4.dp, bottom = 16.dp)
                        ) {
                        // モノクロ / カラー セグメントスイッチ
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .background(colors.surfaceElevated, LightRumorShapes.Panel)
                                .border(1.dp, colors.borderSubtle, LightRumorShapes.Panel)
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            val isMono = params.isMonochrome || params.colorProfile == "monochrome"

                            // カラー
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .background(if (!isMono) colors.accentAmber.copy(alpha = 0.2f) else Color.Transparent, LightRumorShapes.SharpSquare)
                                    .clickable {
                                        hapticManager?.performDialTick()
                                        val newProfile = if (params.colorProfile == "monochrome") "cinetone" else params.colorProfile
                                        onParamsChange(params.copy(isMonochrome = false, colorProfile = newProfile))
                                        onParamsChangeFinished?.invoke()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "カラー現像",
                                    style = LightRumorTheme.typography.Button,
                                    color = if (!isMono) colors.accentAmber else colors.textSecondary
                                )
                            }

                            // モノクロ
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(30.dp)
                                    .background(if (isMono) colors.accentAmber.copy(alpha = 0.2f) else Color.Transparent, LightRumorShapes.SharpSquare)
                                    .clickable {
                                        hapticManager?.performDialTick()
                                        onParamsChange(params.copy(isMonochrome = true, colorProfile = "monochrome"))
                                        onParamsChangeFinished?.invoke()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "モノクロ現像",
                                    style = LightRumorTheme.typography.Button,
                                    color = if (isMono) colors.accentAmber else colors.textSecondary
                                )
                            }
                        }

                        val isMono = params.isMonochrome || params.colorProfile == "monochrome"

                        if (!isMono) {
                            // --- カラー現像モード ---
                            Text(
                                text = "COLOR PROFILE",
                                style = LightRumorTheme.typography.Header,
                                color = colors.accentAmber,
                                modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 2.dp)
                            )
                            PhotoThumbnailSelector(
                                items = profileItems,
                                selectedId = params.colorProfile,
                                onItemSelected = {
                                    hapticManager?.performDialTick()
                                    onParamsChange(params.copy(
                                        colorProfile = it.id,
                                        isMonochrome = (it.id == "monochrome")
                                    ))
                                    onParamsChangeFinished?.invoke()
                                }
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            LightroomSlider(
                                label = "色温度",
                                value = params.kelvin,
                                onValueChange = { onParamsChange(params.copy(kelvin = it)) },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = 2000f..12000f,
                                defaultValue = 5500f,
                                unit = "K",
                                displayDecimals = 0,
                                step = 50f,
                                hapticManager = hapticManager,
                                onLongPressDial = {
                                    onOpenPrecisionDial("色温度", params.kelvin, 2000f..12000f, "K", 25f) {
                                        onParamsChange(params.copy(kelvin = it))
                                        onParamsChangeFinished?.invoke()
                                    }
                                }
                            )

                            LightroomSlider(
                                label = "色かぶり",
                                value = params.tint,
                                onValueChange = { onParamsChange(params.copy(tint = it)) },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = -100f..100f,
                                defaultValue = 0f,
                                unit = "",
                                displayDecimals = 1,
                                step = 0.5f,
                                hapticManager = hapticManager
                            )

                            LightroomSlider(
                                label = "明瞭度",
                                value = params.clarity,
                                onValueChange = { onParamsChange(params.copy(clarity = it)) },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = -100f..100f,
                                defaultValue = 0f,
                                unit = "%",
                                displayDecimals = 0,
                                step = 1f,
                                hapticManager = hapticManager,
                                onLongPressDial = {
                                    onOpenPrecisionDial("明瞭度", params.clarity, -100f..100f, "%", 1f) {
                                        onParamsChange(params.copy(clarity = it))
                                        onParamsChangeFinished?.invoke()
                                    }
                                }
                            )

                            LightroomSlider(
                                label = "自然な彩度",
                                value = params.vibrance,
                                onValueChange = { onParamsChange(params.copy(vibrance = it)) },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = -100f..100f,
                                defaultValue = 0f,
                                unit = "%",
                                displayDecimals = 0,
                                step = 1f,
                                hapticManager = hapticManager
                            )

                            LightroomSlider(
                                label = "彩度",
                                value = params.saturation,
                                onValueChange = { onParamsChange(params.copy(saturation = it)) },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = -100f..100f,
                                defaultValue = 0f,
                                unit = "%",
                                displayDecimals = 0,
                                step = 1f,
                                hapticManager = hapticManager
                            )
                        } else {
                            // --- モノクロ現像モード ---
                            Text(
                                text = "OPTICAL FILTERS",
                                style = LightRumorTheme.typography.Header,
                                color = colors.accentAmber,
                                modifier = Modifier.padding(start = 14.dp, top = 4.dp, bottom = 2.dp)
                            )
                            PhotoThumbnailSelector(
                                items = filterItems,
                                selectedId = matchMonochromeFilterId(params.monochromeWeights),
                                onItemSelected = {
                                    hapticManager?.performDialTick()
                                    val weights = when (it.id) {
                                        "red25a" -> floatArrayOf(0.60f, 0.30f, 0.10f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f)
                                        "orange_o2" -> floatArrayOf(0.45f, 0.35f, 0.20f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f)
                                        "yellow_y2" -> floatArrayOf(0.30f, 0.35f, 0.25f, 0.10f, 0.0f, 0.0f, 0.0f, 0.0f)
                                        "green_x0" -> floatArrayOf(0.05f, 0.15f, 0.25f, 0.45f, 0.10f, 0.0f, 0.0f, 0.0f)
                                        "ir720" -> floatArrayOf(0.35f, 0.25f, 0.20f, 0.55f, -0.15f, -0.30f, -0.10f, 0.20f)
                                        else -> floatArrayOf(0.18f, 0.24f, 0.22f, 0.18f, 0.08f, 0.04f, 0.03f, 0.03f)
                                    }
                                    onParamsChange(params.copy(
                                        isMonochrome = true,
                                        monochromeWeights = weights
                                    ))
                                    onParamsChangeFinished?.invoke()
                                }
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            LightroomSlider(
                                label = "明瞭度 (テクスチャ)",
                                value = params.clarity,
                                onValueChange = { onParamsChange(params.copy(clarity = it)) },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = -100f..100f,
                                defaultValue = 0f,
                                unit = "%",
                                displayDecimals = 0,
                                step = 1f,
                                hapticManager = hapticManager
                            )

                            LightroomSlider(
                                label = "コントラスト",
                                value = params.contrast,
                                onValueChange = { onParamsChange(params.copy(contrast = it)) },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = -100f..100f,
                                defaultValue = 0f,
                                unit = "%",
                                displayDecimals = 0,
                                step = 1f,
                                hapticManager = hapticManager
                            )

                            LightroomSlider(
                                label = "シャドウの階調",
                                value = params.shadows,
                                onValueChange = { onParamsChange(params.copy(shadows = it)) },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = -100f..100f,
                                defaultValue = 0f,
                                unit = "%",
                                displayDecimals = 0,
                                step = 1f,
                                hapticManager = hapticManager
                            )

                            LightroomSlider(
                                label = "ハイライトの階調",
                                value = params.highlights,
                                onValueChange = { onParamsChange(params.copy(highlights = it)) },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = -100f..100f,
                                defaultValue = 0f,
                                unit = "%",
                                displayDecimals = 0,
                                step = 1f,
                                hapticManager = hapticManager
                            )
                        }
                    }
                    }

                    ThumbTab.Mixer -> {
                        ColorMixerScreen(
                            params = params,
                            onParamsChange = onParamsChange,
                            onParamsChangeFinished = onParamsChangeFinished,
                            hapticManager = hapticManager
                        )
                    }

                    ThumbTab.Detail -> {
                        DetailDenoiseScreen(
                            params = params,
                            onParamsChange = onParamsChange,
                            onParamsChangeFinished = onParamsChangeFinished,
                            hapticManager = hapticManager
                        )
                    }

                    ThumbTab.Optics -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(top = 4.dp, bottom = 16.dp)
                        ) {
                            Text(
                                text = "レンズ歪曲・周辺減光補正",
                                style = LightRumorTheme.typography.Label,
                                color = colors.textSecondary,
                                modifier = Modifier.padding(start = 12.dp, top = 4.dp)
                            )
                            LightroomSlider(
                                label = "歪曲収差補正",
                                value = params.lensCorrection.distortionCorrection,
                                onValueChange = { 
                                    val updated = params.copy(lensCorrection = params.lensCorrection.copy(distortionCorrection = it))
                                    onParamsChange(updated)
                                },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = 0f..200f,
                                defaultValue = 100f,
                                unit = "%",
                                displayDecimals = 0,
                                step = 1f,
                                hapticManager = hapticManager
                            )
                            LightroomSlider(
                                label = "周辺光量補正",
                                value = params.lensCorrection.vignettingCorrection,
                                onValueChange = {
                                    val updated = params.copy(lensCorrection = params.lensCorrection.copy(vignettingCorrection = it))
                                    onParamsChange(updated)
                                },
                                onValueChangeFinished = onParamsChangeFinished,
                                range = 0f..200f,
                                defaultValue = 100f,
                                unit = "%",
                                displayDecimals = 0,
                                step = 1f,
                                hapticManager = hapticManager
                            )
                        }
                    }

                    ThumbTab.Geometry -> {
                        CropRotateScreen(
                            params = params,
                            onParamsChange = onParamsChange,
                            onParamsChangeFinished = onParamsChangeFinished,
                            hapticManager = hapticManager
                        )
                    }

                    ThumbTab.Exif -> {
                        ExifStudioEditor(
                            photoItem = photoItem,
                            onMetadataChange = onMetadataChange,
                            hapticManager = hapticManager
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExifStudioEditor(
    photoItem: PhotoItem?,
    onMetadataChange: ((CullingItemMetadata) -> Unit)?,
    hapticManager: HapticManager?
) {
    val colors = LightRumorTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    if (photoItem == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "写真データが読み込まれていません",
                color = colors.textSecondary,
                style = LightRumorTheme.typography.Body
            )
        }
        return
    }

    var meta by remember(photoItem.metadata) { mutableStateOf(photoItem.metadata) }
    var editingField by remember { mutableStateOf<String?>(null) }
    var editValue by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    // 編集ダイアログ
    editingField?.let { field ->
        val label = when (field) {
            "cameraModel" -> "カメラ機種名"
            "lensModel" -> "レンズ型番"
            "fNumber" -> "絞り値 (F値)"
            "exposureTime" -> "シャッター速度"
            "isoSpeed" -> "ISO感度"
            "focalLength" -> "焦点距離"
            "captureDate" -> "撮影日時"
            else -> field
        }

        val candidates = when (field) {
            "fNumber" -> listOf("f/1.4", "f/1.8", "f/2.8", "f/4.0", "f/5.6", "f/8.0", "f/11")
            "exposureTime" -> listOf("1/8000s", "1/4000s", "1/2000s", "1/1000s", "1/500s", "1/250s", "1/125s", "1/60s", "1/30s", "1s")
            "isoSpeed" -> listOf("ISO 50", "ISO 100", "ISO 200", "ISO 400", "ISO 800", "ISO 1600", "ISO 3200", "ISO 6400")
            "focalLength" -> listOf("24mm", "35mm", "50mm", "70mm", "85mm", "105mm", "135mm", "200mm")
            else -> emptyList()
        }

        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editingField = null },
            title = {
                Text(
                    text = "EXIF編集: $label",
                    style = LightRumorTheme.typography.Header,
                    color = colors.accentAmber
                )
            },
            text = {
                Column {
                    if (candidates.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            candidates.forEach { cand ->
                                Box(
                                    modifier = Modifier
                                        .background(
                                            if (editValue == cand) colors.accentAmber.copy(alpha = 0.2f) else colors.surfaceElevated,
                                            LightRumorShapes.Panel
                                        )
                                        .border(
                                            1.dp,
                                            if (editValue == cand) colors.accentAmber else colors.borderSubtle,
                                            LightRumorShapes.Panel
                                        )
                                        .clickable { editValue = cand }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = cand,
                                        style = LightRumorTheme.typography.MicroIndex,
                                        color = if (editValue == cand) colors.accentAmber else colors.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    androidx.compose.material3.OutlinedTextField(
                        value = editValue,
                        onValueChange = { editValue = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentAmber,
                            unfocusedBorderColor = colors.borderSubtle,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    val updated = when (field) {
                        "cameraModel" -> meta.copy(
                            cameraModel = editValue,
                            cameraMake = editValue.split(" ").firstOrNull() ?: ""
                        )
                        "lensModel" -> meta.copy(lensModel = editValue)
                        "fNumber" -> meta.copy(fNumber = editValue)
                        "exposureTime" -> meta.copy(exposureTime = editValue)
                        "isoSpeed" -> meta.copy(isoSpeed = editValue)
                        "focalLength" -> meta.copy(focalLength = editValue)
                        "captureDate" -> meta.copy(captureDate = editValue)
                        else -> meta
                    }
                    meta = updated
                    photoItem.metadata = updated
                    onMetadataChange?.invoke(updated)
                    editingField = null
                }) {
                    Text("OK", color = colors.accentAmber, style = LightRumorTheme.typography.Button)
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { editingField = null }) {
                    Text("キャンセル", color = colors.textSecondary, style = LightRumorTheme.typography.Button)
                }
            },
            containerColor = colors.surface
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "EXIF メタデータ編集",
                style = LightRumorTheme.typography.Header,
                color = colors.accentAmber
            )

            // ファイル直接書き込み保存ボタン
            Box(
                modifier = Modifier
                    .background(colors.accentAmber.copy(alpha = 0.15f), LightRumorShapes.Panel)
                    .border(1.dp, colors.accentAmber, LightRumorShapes.Panel)
                    .clickable {
                        hapticManager?.performDialTick()
                        coroutineScope.launch {
                            isSaving = true
                            val result = DirectExifWriter.writeMetadataDetailed(context, photoItem, meta)
                            isSaving = false
                            when (result) {
                                ExifSaveResult.SUCCESS_FILE -> {
                                    android.widget.Toast.makeText(context, "EXIFを原画像ファイルに直接書き込み保存しました", android.widget.Toast.LENGTH_SHORT).show()
                                }
                                ExifSaveResult.SUCCESS_SIDECAR -> {
                                    android.widget.Toast.makeText(context, "EXIFをXMPサイドカーに保存しました", android.widget.Toast.LENGTH_SHORT).show()
                                }
                                ExifSaveResult.FAILED -> {
                                    android.widget.Toast.makeText(context, "EXIF保存に失敗しました (書き込み権限を確認してください)", android.widget.Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = if (isSaving) "保存中..." else "ファイルにEXIF保存",
                    style = LightRumorTheme.typography.Button,
                    color = colors.accentAmber
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val exifItems = listOf(
            Triple("cameraModel", "カメラ機種名", meta.cameraModel.ifBlank { "未登録 (タップして設定)" }),
            Triple("lensModel", "レンズ型番", meta.lensModel.ifBlank { "未登録 (タップして設定)" }),
            Triple("fNumber", "絞り値 (F値)", meta.fNumber.ifBlank { "未登録" }),
            Triple("exposureTime", "シャッター速度", meta.exposureTime.ifBlank { "未登録" }),
            Triple("isoSpeed", "ISO感度", meta.isoSpeed.ifBlank { "未登録" }),
            Triple("focalLength", "焦点距離", meta.focalLength.ifBlank { "未登録" }),
            Triple("captureDate", "撮影日時", meta.captureDate.ifBlank { "未登録" })
        )

        exifItems.forEach { (field, label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .background(colors.surfaceElevated, LightRumorShapes.Panel)
                    .border(1.dp, colors.borderSubtle, LightRumorShapes.Panel)
                    .clickable {
                        hapticManager?.performDialTick()
                        editingField = field
                        editValue = when (field) {
                            "cameraModel" -> meta.cameraModel
                            "lensModel" -> meta.lensModel
                            "fNumber" -> meta.fNumber
                            "exposureTime" -> meta.exposureTime
                            "isoSpeed" -> meta.isoSpeed
                            "focalLength" -> meta.focalLength
                            "captureDate" -> meta.captureDate
                            else -> ""
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = LightRumorTheme.typography.Label,
                    color = colors.textSecondary
                )
                Text(
                    text = value,
                    style = LightRumorTheme.typography.ValueReadout,
                    color = if (value.startsWith("未登録")) colors.textTertiary else colors.accentAmber
                )
            }
        }
    }
}

/**
 * 現在のビットマップの縮小版に各カラープロファイルを適用したリアル写真サムネイルリスト
 */
private fun createLiveProfileItems(sourceBitmap: Bitmap?): List<PhotoThumbnailItem> {
    val safeSrc = sourceBitmap?.takeIf { !it.isRecycled }
    val mini = safeSrc?.let { bmp ->
        try {
            val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
            val targetH = 64
            val targetW = (targetH * aspect).toInt().coerceIn(48, 120)
            Bitmap.createScaledBitmap(bmp, targetW, targetH, true)
        } catch (_: Throwable) { null }
    }

    try {
        return listOf(
            PhotoThumbnailItem("cinetone", "S-CINETONE", "フィルムソフト", mini?.let { applyProfileToBitmap(it, "cinetone", false) } ?: PhotoThumbnailPresets.generateProfileSample(1.0f, 0.95f, 0.9f)),
            PhotoThumbnailItem("std_color", "スタンダード", "ニュートラル", mini?.let { applyProfileToBitmap(it, "std_color", false) } ?: PhotoThumbnailPresets.generateProfileSample(1.0f, 1.0f, 1.0f)),
            PhotoThumbnailItem("landscape", "風景", "鮮明な青/緑", mini?.let { applyProfileToBitmap(it, "landscape", false) } ?: PhotoThumbnailPresets.generateProfileSample(0.9f, 1.1f, 1.2f)),
            PhotoThumbnailItem("portrait", "ポートレート", "なめらか肌", mini?.let { applyProfileToBitmap(it, "portrait", false) } ?: PhotoThumbnailPresets.generateProfileSample(1.15f, 1.0f, 0.95f)),
            PhotoThumbnailItem("monochrome", "モノクロ HC", "深い階調", mini?.let { applyProfileToBitmap(it, "monochrome", true) } ?: PhotoThumbnailPresets.generateProfileSample(0.7f, 0.7f, 0.7f))
        )
    } finally {
        if (mini != null && mini != safeSrc && !mini.isRecycled) mini.recycle()
    }
}

/**
 * 現在のビットマップの縮小版に各白黒光学フィルターを適用したリアル写真サムネイルリスト
 */
private fun createLiveFilterItems(sourceBitmap: Bitmap?): List<PhotoThumbnailItem> {
    val safeSrc = sourceBitmap?.takeIf { !it.isRecycled }
    val mini = safeSrc?.let { bmp ->
        try {
            val aspect = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
            val targetH = 64
            val targetW = (targetH * aspect).toInt().coerceIn(48, 120)
            Bitmap.createScaledBitmap(bmp, targetW, targetH, true)
        } catch (_: Throwable) { null }
    }

    try {
        return listOf(
            PhotoThumbnailItem("std", "通常パンクロ", "標準モノクロ", mini?.let { applyFilterToBitmap(it, floatArrayOf(0.18f, 0.24f, 0.22f, 0.18f, 0.08f, 0.04f, 0.03f, 0.03f)) } ?: PhotoThumbnailPresets.createOpticalFilterItems()[0].sampleBitmap),
            PhotoThumbnailItem("red25a", "赤 25A", "高コントラスト空", mini?.let { applyFilterToBitmap(it, floatArrayOf(0.60f, 0.30f, 0.10f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f)) } ?: PhotoThumbnailPresets.createOpticalFilterItems()[1].sampleBitmap),
            PhotoThumbnailItem("orange_o2", "オレンジ", "ドラマチック雲", mini?.let { applyFilterToBitmap(it, floatArrayOf(0.45f, 0.35f, 0.20f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f)) } ?: PhotoThumbnailPresets.createOpticalFilterItems()[2].sampleBitmap),
            PhotoThumbnailItem("yellow_y2", "イエロー", "自然な風景", mini?.let { applyFilterToBitmap(it, floatArrayOf(0.30f, 0.35f, 0.25f, 0.10f, 0.0f, 0.0f, 0.0f, 0.0f)) } ?: PhotoThumbnailPresets.createOpticalFilterItems()[3].sampleBitmap),
            PhotoThumbnailItem("green_x0", "グリーン", "豊かな木々/肌", mini?.let { applyFilterToBitmap(it, floatArrayOf(0.05f, 0.15f, 0.25f, 0.45f, 0.10f, 0.0f, 0.0f, 0.0f)) } ?: PhotoThumbnailPresets.createOpticalFilterItems()[4].sampleBitmap),
            PhotoThumbnailItem("ir720", "IR 720nm", "白銀ウッド効果", mini?.let { applyFilterToBitmap(it, floatArrayOf(0.35f, 0.25f, 0.20f, 0.55f, -0.15f, -0.30f, -0.10f, 0.20f)) } ?: PhotoThumbnailPresets.createOpticalFilterItems()[5].sampleBitmap)
        )
    } finally {
        if (mini != null && mini != safeSrc && !mini.isRecycled) mini.recycle()
    }
}

private fun applyProfileToBitmap(src: Bitmap, profileId: String, isMono: Boolean): Bitmap? {
    if (src.isRecycled) return null
    return try {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val paint = Paint()
        val dummyParams = DevelopmentParams(colorProfile = profileId, isMonochrome = isMono)
        val cm = buildPhotoDevelopColorMatrix(dummyParams)
        paint.colorFilter = android.graphics.ColorMatrixColorFilter(cm.values)
        canvas.drawBitmap(src, 0f, 0f, paint)
        out
    } catch (_: Throwable) {
        null
    }
}

private fun applyFilterToBitmap(src: Bitmap, eightWeights: FloatArray): Bitmap? {
    if (src.isRecycled) return null
    return try {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(out)
        val paint = Paint()
        val dummyParams = DevelopmentParams(isMonochrome = true, monochromeWeights = eightWeights)
        val cm = buildPhotoDevelopColorMatrix(dummyParams)
        paint.colorFilter = android.graphics.ColorMatrixColorFilter(cm.values)
        canvas.drawBitmap(src, 0f, 0f, paint)
        out
    } catch (_: Throwable) {
        null
    }
}


internal fun matchMonochromeFilterId(weights: FloatArray): String {
    val presets = listOf(
        "std" to floatArrayOf(0.18f, 0.24f, 0.22f, 0.18f, 0.08f, 0.04f, 0.03f, 0.03f),
        "red25a" to floatArrayOf(0.60f, 0.30f, 0.10f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f),
        "orange_o2" to floatArrayOf(0.45f, 0.35f, 0.20f, 0.0f, 0.0f, 0.0f, 0.0f, 0.0f),
        "yellow_y2" to floatArrayOf(0.30f, 0.35f, 0.25f, 0.10f, 0.0f, 0.0f, 0.0f, 0.0f),
        "green_x0" to floatArrayOf(0.05f, 0.15f, 0.25f, 0.45f, 0.10f, 0.0f, 0.0f, 0.0f),
        "ir720" to floatArrayOf(0.35f, 0.25f, 0.20f, 0.55f, -0.15f, -0.30f, -0.10f, 0.20f)
    )
    if (weights.size < 8) return "std"
    return presets.firstOrNull { (_, target) ->
        target.indices.all { idx -> kotlin.math.abs(weights[idx] - target[idx]) < 0.025f }
    }?.first ?: "std"
}
