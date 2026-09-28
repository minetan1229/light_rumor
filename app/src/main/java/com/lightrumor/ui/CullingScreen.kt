package com.lightrumor.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.*
import kotlinx.coroutines.launch



/**
 * Zero-Delay Culling Studio Screen.
 * Provides instant 0ms flicking with pre-cached +/-5 images, rating stars (1-5),
 * pick/reject flags, 5-color labels, and non-destructive XMP synchronization.
 * Pure instrument Obsidian Black theme without emojis.
 */
@Composable
fun CullingScreen(
    items: List<PhotoItem>,
    currentIndex: Int,
    onIndexChanged: (Int) -> Unit,
    cacheManager: CullingCacheManager,
    onOpenMultiCompare: () -> Unit,
    onOpenBatchSync: () -> Unit,
    onOpenDevelop: (PhotoItem) -> Unit,
    onAddPhotos: () -> Unit = {},
    editHistoryCatalog: EditHistoryCatalog? = null,
    onBackToLauncher: () -> Unit
) {
    BackHandler {
        onBackToLauncher()
    }

    if (items.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "写真が選択されていません",
                fontFamily = FontFamily.Monospace,
                color = Color(0xFF666666)
            )
        }
        return
    }

    val currentItem = items[currentIndex.coerceIn(items.indices)]
    val context = androidx.compose.ui.platform.LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var currentBitmap by remember(currentItem.uri) {
        mutableStateOf(cacheManager.getFromMemory(currentItem))
    }
    var metaUpdateTrigger by remember(currentIndex) { mutableStateOf(0) }
    val activeUri by rememberUpdatedState(currentItem.uri)

    // Load and prefetch whenever currentItem changes
    LaunchedEffect(currentItem.uri) {
        val targetUri = currentItem.uri
        val mem = cacheManager.getFromMemory(currentItem)
        currentBitmap = mem
        cacheManager.prefetchAround(currentIndex, items, windowSize = 5)
        if (mem == null) {
            cacheManager.loadBitmap(currentItem) { bmp ->
                if (activeUri == targetUri) {
                    currentBitmap = bmp
                }
            }
        }
    }

    LightRumorTheme(isDark = true) {
        val colors = LightRumorTheme.colors

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
        ) {
            // 1. Center Photo Viewport (ドラッグで前後写真送り)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(currentIndex) {
                        var totalDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalDrag = 0f },
                            onDragEnd = {
                                if (totalDrag < -60f && currentIndex < items.size - 1) {
                                    onIndexChanged(currentIndex + 1)
                                } else if (totalDrag > 60f && currentIndex > 0) {
                                    onIndexChanged(currentIndex - 1)
                                }
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                totalDrag += dragAmount
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val bmp = currentBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "選別写真",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    Text(
                        text = "写真読み込み中...",
                        style = LightRumorTheme.typography.Body,
                        color = colors.textSecondary
                    )
                }
            }

            // 2. Top Header HUD: Filename, Counter, Mode Switchers
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(colors.surface.copy(alpha = 0.95f))
                    .border(1.dp, colors.borderStrong)
                    .pointerInput(Unit) {
                        detectTapGestures { /* consume tap event to prevent passing through to photo viewport */ }
                    }
                    .padding(horizontal = 8.dp)
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Back button & Photo info
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clickable { onBackToLauncher() }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        androidx.compose.foundation.Canvas(modifier = Modifier.size(8.dp, 12.dp)) {
                            val path = androidx.compose.ui.graphics.Path().apply {
                                moveTo(size.width, 0f)
                                lineTo(0f, size.height / 2f)
                                lineTo(size.width, size.height)
                            }
                            drawPath(
                                path = path,
                                color = colors.accentAmber,
                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                    width = 1.8.dp.toPx(),
                                    cap = androidx.compose.ui.graphics.StrokeCap.Square
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "一覧",
                            style = LightRumorTheme.typography.Button,
                            color = colors.accentAmber
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "[${currentIndex + 1}/${items.size}] ${currentItem.fileName.ifEmpty { "IMG_${currentIndex + 1}" }}",
                        style = LightRumorTheme.typography.Header,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (currentItem.isRaw) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .background(colors.accentAmber.copy(alpha = 0.15f), LightRumorShapes.SharpSquare)
                                .border(1.dp, colors.accentAmber, LightRumorShapes.SharpSquare)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = "RAW",
                                style = LightRumorTheme.typography.Badge,
                                color = colors.accentAmber
                            )
                        }
                    }
                }

                // Right Action triggers: MultiCompare & Batch Sync & Load Photo & Develop
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Box(
                        modifier = Modifier
                            .background(colors.surfaceElevated, LightRumorShapes.Panel)
                            .border(1.dp, colors.borderSubtle, LightRumorShapes.Panel)
                            .clickable { onOpenMultiCompare() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "比較",
                            style = LightRumorTheme.typography.Button,
                            color = colors.textPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(colors.surfaceElevated, LightRumorShapes.Panel)
                            .border(1.dp, colors.borderSubtle, LightRumorShapes.Panel)
                            .clickable { onOpenBatchSync() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "同期",
                            style = LightRumorTheme.typography.Button,
                            color = colors.textPrimary
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(colors.surfaceElevated, LightRumorShapes.Panel)
                            .border(1.dp, colors.accentAmber, LightRumorShapes.Panel)
                            .clickable { onAddPhotos() }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "+ 追加",
                            style = LightRumorTheme.typography.Button,
                            color = colors.accentAmber
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(colors.accentAmber, LightRumorShapes.Button)
                            .clickable { onOpenDevelop(currentItem) }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "現像スタジオ",
                            style = LightRumorTheme.typography.Button,
                            color = Color.Black
                        )
                    }
                }
            }

        // 3. Bottom Instrument Bar: Metadata Strip & Rating Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surface.copy(alpha = 0.95f))
                .border(1.dp, colors.borderStrong)
                .pointerInput(Unit) {
                    detectTapGestures { /* consume tap event to prevent passing through to photo viewport */ }
                }
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Metadata EXIF telemetry strip
            val trigger = metaUpdateTrigger
            val meta = currentItem.metadata


            // 1. EXIF Metadata Badges Row (閲覧専用)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    val presentFields = buildList {
                        if (meta.fNumber.isNotBlank()) add(meta.fNumber)
                        if (meta.exposureTime.isNotBlank()) add(meta.exposureTime)
                        if (meta.isoSpeed.isNotBlank()) add(meta.isoSpeed)
                        if (meta.focalLength.isNotBlank()) add(meta.focalLength)
                        if (meta.cameraModel.isNotBlank()) add(meta.cameraModel)
                        if (meta.lensModel.isNotBlank()) add(meta.lensModel)
                    }

                    presentFields.forEach { value ->
                        Box(
                            modifier = Modifier
                                .background(colors.surfaceElevated, LightRumorShapes.SharpSquare)
                                .border(1.dp, colors.borderSubtle, LightRumorShapes.SharpSquare)
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = value,
                                style = LightRumorTheme.typography.MicroIndex,
                                color = colors.textPrimary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 2. Rating & Flagging control panel (LED Flags, 5-Star Bar, Color Chips)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Pick / Reject Flags
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Pick Flag
                    val isPicked = meta.pickStatus == PickStatus.PICKED
                    Box(
                        modifier = Modifier
                            .background(
                                if (isPicked) Color(0xFF1B3820) else colors.surfaceElevated,
                                LightRumorShapes.Panel
                            )
                            .border(
                                1.dp,
                                if (isPicked) Color(0xFF4CAF50) else colors.borderSubtle,
                                LightRumorShapes.Panel
                            )
                            .clickable {
                                val newStatus = if (isPicked) PickStatus.NONE else PickStatus.PICKED
                                val updated = currentItem.metadata.copy(pickStatus = newStatus)
                                currentItem.metadata = updated
                                metaUpdateTrigger++
                                editHistoryCatalog?.saveMetadataOnly(currentItem.uri.toString(), currentItem.fileName, currentItem.filePath, updated, currentItem.developParams)
                                XmpSidecarManager.scheduleSaveSidecar(currentItem.filePath, updated, currentItem.developParams)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(if (isPicked) Color(0xFF4CAF50) else colors.borderStrong, LightRumorShapes.SharpSquare)
                            )
                            Text(
                                text = "採用",
                                style = LightRumorTheme.typography.Button,
                                color = if (isPicked) Color(0xFF4CAF50) else colors.textSecondary
                            )
                        }
                    }

                    // Reject Flag
                    val isRejected = meta.pickStatus == PickStatus.REJECTED
                    Box(
                        modifier = Modifier
                            .background(
                                if (isRejected) Color(0xFF381B1B) else colors.surfaceElevated,
                                LightRumorShapes.Panel
                            )
                            .border(
                                1.dp,
                                if (isRejected) colors.accentRed else colors.borderSubtle,
                                LightRumorShapes.Panel
                            )
                            .clickable {
                                val newStatus = if (isRejected) PickStatus.NONE else PickStatus.REJECTED
                                val updated = currentItem.metadata.copy(pickStatus = newStatus)
                                currentItem.metadata = updated
                                metaUpdateTrigger++
                                editHistoryCatalog?.saveMetadataOnly(currentItem.uri.toString(), currentItem.fileName, currentItem.filePath, updated, currentItem.developParams)
                                XmpSidecarManager.scheduleSaveSidecar(currentItem.filePath, updated, currentItem.developParams)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(if (isRejected) colors.accentRed else colors.borderStrong, LightRumorShapes.SharpSquare)
                            )
                            Text(
                                text = "不採用",
                                style = LightRumorTheme.typography.Button,
                                color = if (isRejected) colors.accentRed else colors.textSecondary
                            )
                        }
                    }
                }

                // 1-5 Star Rating Bar
                Row(
                    modifier = Modifier
                        .background(colors.surfaceElevated, LightRumorShapes.Panel)
                        .border(1.dp, colors.borderSubtle, LightRumorShapes.Panel)
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    for (star in 1..5) {
                        val isSelected = star <= meta.rating
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clickable {
                                    val newRating = if (meta.rating == star) 0 else star
                                    val updated = currentItem.metadata.copy(rating = newRating)
                                    currentItem.metadata = updated
                                    metaUpdateTrigger++
                                    editHistoryCatalog?.saveMetadataOnly(currentItem.uri.toString(), currentItem.fileName, currentItem.filePath, updated, currentItem.developParams)
                                    XmpSidecarManager.scheduleSaveSidecar(currentItem.filePath, updated, currentItem.developParams)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "★",
                                style = LightRumorTheme.typography.Header,
                                color = if (isSelected) colors.accentAmber else colors.borderStrong
                            )
                        }
                    }
                }

                // 5 Color Labels (Optical Chips)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val colorList = listOf(
                        ColorLabel.RED to Color(0xFFE53935),
                        ColorLabel.YELLOW to Color(0xFFFDD835),
                        ColorLabel.GREEN to Color(0xFF43A047),
                        ColorLabel.BLUE to Color(0xFF1E88E5),
                        ColorLabel.PURPLE to Color(0xFF8E24AA)
                    )
                    colorList.forEach { (labelEnum, clr) ->
                        val isSelected = meta.colorLabel == labelEnum
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(clr, LightRumorShapes.SharpSquare)
                                .border(
                                    if (isSelected) 2.dp else 1.dp,
                                    if (isSelected) colors.textPrimary else Color.Transparent,
                                    LightRumorShapes.SharpSquare
                                )
                                .clickable {
                                    val newColor = if (isSelected) ColorLabel.NONE else labelEnum
                                    val updated = currentItem.metadata.copy(colorLabel = newColor)
                                    currentItem.metadata = updated
                                    metaUpdateTrigger++
                                    editHistoryCatalog?.saveMetadataOnly(currentItem.uri.toString(), currentItem.fileName, currentItem.filePath, updated, currentItem.developParams)
                                    XmpSidecarManager.scheduleSaveSidecar(currentItem.filePath, updated, currentItem.developParams)
                                }
                        )
                    }
                }
            }
        }
    }
}
}



