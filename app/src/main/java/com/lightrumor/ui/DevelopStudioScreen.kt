package com.lightrumor.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.*
import kotlinx.coroutines.launch

/**
 * DevelopStudioScreen: Phase 3 Master Photographic Development Studio.
 * Integrates:
 * - Upper 65% unobstructed preview area
 * - Real-time Cinema RGB Waveform Monitor / Parade
 * - 4-Way Before/After Comparison (Hold, Split, 2-Up)
 * - Lower 35% Thumb-Zone with Lightroom-style horizontal precision sliders
 * - Virtual Knurled Rotary Dial for ±0.01 micro adjustments
 * - Dual Theme: Obsidian Black (Sony/Sigma) & Technical Arctic (Canon/Minolta)
 * - Precision Mechanical Haptic Feedback
 */
@Composable
fun DevelopStudioScreen(
    photoItem: PhotoItem,
    cacheManager: CullingCacheManager,
    onBack: (DevelopmentParams, List<MaskLayerState>) -> Unit
) {
    var isDarkTheme by remember { mutableStateOf(true) }
    var devParams by remember(photoItem.uri) { mutableStateOf(photoItem.developParams.deepCopy()) }
    var maskLayers by remember(photoItem.uri) { mutableStateOf(photoItem.maskLayers.map { it.deepCopy() }) }

    BackHandler {
        photoItem.maskLayers = maskLayers
        onBack(devParams, maskLayers)
    }
    var hoverPreviewParams by remember { mutableStateOf<DevelopmentParams?>(null) }
    var compareMode by remember { mutableStateOf(CompareMode.Off) }
    var waveformSize by remember { mutableStateOf(WaveformSize.MINIMIZED) }

    // Phase 5 State
    var studioMode by remember { mutableStateOf(StudioMode.Develop) }
    var presetBaseParams by remember(photoItem.uri) { mutableStateOf<DevelopmentParams?>(null) }
    val historyManager = remember(photoItem.uri) { HistoryManager(devParams, maskLayers) }
    var selectedMaskIndex by remember { mutableStateOf(0) }

    // Active Precision Dial state
    var dialState by remember {
        mutableStateOf<DialConfig?>(null)
    }

    var showExportDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val hapticManager = remember { HapticManager(context) }
    var isXmpProcessing by remember { mutableStateOf(false) }

    // SAF Launchers for XMP Import / Export
    val importXmpLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isXmpProcessing = true
                try {
                    val content = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: ""
                    }
                    if (content.isNotBlank()) {
                        val importedPreset = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                            XmpPresetParser.parseXmpString(content, "インポートプリセット")
                        }
                        devParams = importedPreset.params.deepCopy()
                        historyManager.recordState("XMP読込: ${importedPreset.name}", devParams, maskLayers)
                        android.widget.Toast.makeText(context, "XMPを読み込みました: ${importedPreset.name}", android.widget.Toast.LENGTH_SHORT).show()
                    } else {
                        android.widget.Toast.makeText(context, "ファイルが空です", android.widget.Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    android.widget.Toast.makeText(context, "XMP読み込み失敗: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                } finally {
                    isXmpProcessing = false
                }
            }
        }
    }

    val exportXmpLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/xml")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isXmpProcessing = true
                try {
                    val preset = XmpPreset(
                        name = photoItem.fileName.substringBeforeLast("."),
                        category = "USER",
                        params = devParams
                    )
                    val xml = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        XmpPresetParser.serializeToXmp(preset)
                    }
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { os ->
                            os.write(xml.toByteArray(Charsets.UTF_8))
                        }
                    }
                    android.widget.Toast.makeText(context, "XMPプリセットを保存しました", android.widget.Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    android.widget.Toast.makeText(context, "XMP書き出し失敗: ${e.message}", android.widget.Toast.LENGTH_SHORT).show()
                } finally {
                    isXmpProcessing = false
                }
            }
        }
    }

    // Active displayed parameters (with hover preview support)
    val activeParams = hoverPreviewParams ?: devParams

    // Original and simulated developed bitmap
    var originalBitmap by remember(photoItem.uri) {
        val devKey = "dev_" + photoItem.filePath.ifEmpty { photoItem.uri.toString() }
        mutableStateOf(cacheManager.getFromMemory(devKey) ?: cacheManager.getFromMemory(photoItem.filePath.ifEmpty { photoItem.uri.toString() }))
    }
    val activeUri by rememberUpdatedState(photoItem.uri)

    LaunchedEffect(photoItem.uri) {
        val targetUri = photoItem.uri
        cacheManager.loadDevelopStudioBitmap(photoItem, 2560, 2560) { bmp ->
            if (activeUri == targetUri) {
                originalBitmap = bmp
            }
        }
    }

    LightRumorTheme(isDark = isDarkTheme) {
        val colors = LightRumorTheme.colors

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // -------------------------------------------------------------
                // 1. TOP STATUS & EXIF BAR (Header HUD)
                // -------------------------------------------------------------
                DevelopTopBar(
                    fileName = photoItem.fileName,
                    metadata = photoItem.metadata,
                    studioMode = studioMode,
                    maskLayersCount = maskLayers.size,
                    isWaveActive = (waveformSize != WaveformSize.MINIMIZED),
                    isDarkTheme = isDarkTheme,
                    onBack = {
                        photoItem.maskLayers = maskLayers
                        onBack(devParams, maskLayers)
                    },
                    onModeSelect = { studioMode = it },
                    onToggleWaveform = {
                        val isWaveActive = (waveformSize != WaveformSize.MINIMIZED)
                        waveformSize = if (isWaveActive) WaveformSize.MINIMIZED else WaveformSize.NORMAL
                    },
                    onExportClick = { showExportDialog = true },
                    onToggleTheme = { isDarkTheme = !isDarkTheme },
                    hapticManager = hapticManager
                )

                // -------------------------------------------------------------
                // 2. UPPER 60% PREVIEW & INSTRUMENT AREA (60% height)
                // -------------------------------------------------------------
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.60f)
                        .background(colors.background)
                ) {
                    // 4-Way Before/After Photographic Display
                    BeforeAfterOverlay(
                        originalBitmap = originalBitmap,
                        developedBitmap = originalBitmap, // Reactively modified in real time via ColorFilter
                        compareMode = compareMode,
                        onCompareModeChange = { compareMode = it },
                        geometry = devParams.geometry,
                        params = activeParams,
                        maskLayers = maskLayers,
                        selectedMaskIndex = selectedMaskIndex,
                        isMaskMode = (studioMode == StudioMode.Masks),
                        onMaskLayersChange = { maskLayers = it },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Real-Time RGB Waveform Monitor HUD (TopCenter when SideBySide to prevent covering comparison exit buttons at TopEnd)
                    val effectiveWaveformAlignment = if (compareMode == CompareMode.SideBySide) Alignment.TopCenter else Alignment.TopStart
                    ColorWaveformView(
                        previewBitmap = originalBitmap,
                        params = activeParams,
                        waveformSize = if (compareMode == CompareMode.SideBySide && waveformSize == WaveformSize.EXPANDED) WaveformSize.NORMAL else waveformSize,
                        onSizeChange = { waveformSize = it },
                        modifier = Modifier
                            .align(effectiveWaveformAlignment)
                            .padding(10.dp)
                            .then(
                                when (waveformSize) {
                                    WaveformSize.EXPANDED -> Modifier.width(360.dp)
                                    WaveformSize.NORMAL -> Modifier.width(310.dp)
                                    WaveformSize.MINIMIZED -> Modifier
                                }
                            )
                    )
                }

                // -------------------------------------------------------------
                // 3. LOWER 35% HUMAN-ENGINEERED THUMB ZONE (35% height)
                // -------------------------------------------------------------
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.35f)
                ) {
                    when (studioMode) {
                        StudioMode.Develop -> {
                            ThumbZoneBottomBar(
                                params = devParams,
                                onParamsChange = {
                                    devParams = it
                                    presetBaseParams = null
                                },
                                onParamsChangeFinished = {
                                    presetBaseParams = null
                                    historyManager.recordState("現像調整", devParams, maskLayers)
                                },
                                previewBitmap = originalBitmap,
                                hapticManager = hapticManager,
                                onOpenPrecisionDial = { label, valInit, range, unit, fineStep, updateCb ->
                                    dialState = DialConfig(label, valInit, range, unit, fineStep, updateCb)
                                },
                                photoItem = photoItem,
                                onMetadataChange = { updated ->
                                    photoItem.metadata = updated
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        StudioMode.Masks -> {
                            MaskLayerManager(
                                maskLayers = maskLayers,
                                onLayersChange = {
                                    maskLayers = it
                                    historyManager.recordState("マスク編集", devParams, it)
                                },
                                selectedLayerIndex = selectedMaskIndex,
                                onSelectLayer = { selectedMaskIndex = it },
                                hapticManager = hapticManager,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        StudioMode.Presets -> {
                            PresetBrowser(
                                currentParams = devParams,
                                onApplyPreset = { preset, amount ->
                                    val base = presetBaseParams ?: devParams.deepCopy().also { presetBaseParams = it }
                                    val blended = XmpPresetParser.applyPresetWithAmount(base, preset.params, amount)
                                    devParams = blended
                                    historyManager.recordState("${preset.name} (${amount.toInt()}%)", blended, maskLayers)
                                    hoverPreviewParams = null
                                },
                                onHoverPreview = { preset, amount ->
                                    val base = presetBaseParams ?: devParams.deepCopy().also { presetBaseParams = it }
                                    hoverPreviewParams = preset?.let { XmpPresetParser.applyPresetWithAmount(base, it.params, amount) }
                                },
                                hapticManager = hapticManager,
                                onImportXmp = {
                                    importXmpLauncher.launch(arrayOf("text/xml", "application/xml", "*/*"))
                                },
                                onExportXmp = {
                                    val defaultName = photoItem.fileName.substringBeforeLast(".") + ".xmp"
                                    exportXmpLauncher.launch(defaultName)
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        StudioMode.Reel -> {
                            AnalogReelHistoryBar(
                                historyManager = historyManager,
                                onStateRestored = { node ->
                                    devParams = node.params.deepCopy()
                                    maskLayers = node.masks.map { it.deepCopy() }
                                },
                                hapticManager = hapticManager,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
            }

            // -----------------------------------------------------------------
            // 4. FLOATING PRECISION ROTARY DIAL OVERLAY (When triggered)
            // -----------------------------------------------------------------
            dialState?.let { cfg ->
                BackHandler {
                    dialState = null
                }
                PrecisionDial(
                    label = cfg.label,
                    value = cfg.value,
                    onValueChange = { newVal ->
                        dialState = cfg.copy(value = newVal)
                        cfg.onUpdate(newVal)
                    },
                    range = cfg.range,
                    unit = cfg.unit,
                    fineStep = cfg.fineStep,
                    hapticManager = hapticManager,
                    onDismiss = { dialState = null }
                )
            }

            // -----------------------------------------------------------------
            // 5. EXPORT DIALOG OVERLAY (When triggered)
            // -----------------------------------------------------------------
            if (showExportDialog) {
                ExportDialog(
                    initialParams = devParams,
                    photoItem = photoItem,
                    onDismiss = { showExportDialog = false },
                    onStartExport = { config, finalParams ->
                        showExportDialog = false
                        val inputPath = photoItem.filePath.ifEmpty { photoItem.uri.toString() }
                        val ext = when (config.format) {
                            ExportFormat.TIFF16, ExportFormat.TIFF8 -> "tif"
                            ExportFormat.LinearDNG -> "dng"
                            ExportFormat.WebP -> "webp"
                            ExportFormat.JPEG -> "jpg"
                        }
                        val baseName = photoItem.fileName.substringBeforeLast(".")
                        val outDir = android.os.Environment.getExternalStoragePublicDirectory(android.os.Environment.DIRECTORY_PICTURES)
                        val appDir = java.io.File(outDir, "light_rumor")
                        if (!appDir.exists()) appDir.mkdirs()
                        val outFile = java.io.File(appDir, "${baseName}_developed_${System.currentTimeMillis()}.$ext").absolutePath

                        ExportService.startExport(
                            context = context,
                            inputPath = inputPath,
                            outputPath = outFile,
                            params = finalParams,
                            masks = maskLayers,
                            config = config
                        )
                        android.widget.Toast.makeText(context, "エクスポートを開始しました: $ext", android.widget.Toast.LENGTH_SHORT).show()
                    }
                )
            }

            // -----------------------------------------------------------------
            // 6. XMP PROCESSING HUD OVERLAY
            // -----------------------------------------------------------------
            XmpProgressOverlay(isProcessing = isXmpProcessing)
        }
    }
}

private data class DialConfig(
    val label: String,
    val value: Float,
    val range: ClosedFloatingPointRange<Float>,
    val unit: String,
    val fineStep: Float = 0.01f,
    val onUpdate: (Float) -> Unit
)

