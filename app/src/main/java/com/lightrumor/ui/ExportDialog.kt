package com.lightrumor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.lightrumor.*

@Composable
fun ExportDialog(
    initialParams: DevelopmentParams,
    photoItem: PhotoItem? = null,
    onDismiss: () -> Unit,
    onStartExport: (ExportConfig, DevelopmentParams) -> Unit
) {
    val colors = LightRumorTheme.colors
    var selectedFormat by remember { mutableStateOf(ExportFormat.JPEG) }
    var jpegQuality by remember { mutableStateOf(95f) }
    var selectedColorSpace by remember { mutableStateOf(initialParams.outputColorSpace) }
    var maxLongEdge by remember { mutableStateOf(0) } // 0 = original
    var enableWatermark by remember { mutableStateOf(false) }

    val defaultWatermarkText = remember(photoItem) {
        val meta = photoItem?.metadata
        if (meta != null) {
            val parts = listOfNotNull(
                meta.cameraModel.takeIf { it.isNotBlank() },
                meta.lensModel.takeIf { it.isNotBlank() },
                listOfNotNull(
                    meta.focalLength.takeIf { it.isNotBlank() },
                    meta.fNumber.takeIf { it.isNotBlank() },
                    meta.exposureTime.takeIf { it.isNotBlank() },
                    meta.isoSpeed.takeIf { it.isNotBlank() }?.let { "ISO $it" }
                ).joinToString(" ").takeIf { it.isNotBlank() }
            )
            if (parts.isNotEmpty()) {
                parts.joinToString("  |  ")
            } else {
                "light_rumor DEVELOPED"
            }
        } else {
            "light_rumor DEVELOPED"
        }
    }
    var watermarkText by remember(defaultWatermarkText) { mutableStateOf(defaultWatermarkText) }
    var isExporting by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { if (!isExporting) onDismiss() }) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "写真の書き出し (EXPORT)",
                    style = LightRumorTheme.typography.Header,
                    color = colors.accentAmber
                )

                // Format selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "フォーマット",
                        style = LightRumorTheme.typography.Label,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(ExportFormat.JPEG, ExportFormat.TIFF16, ExportFormat.LinearDNG, ExportFormat.WebP).forEach { fmt ->
                            val isSel = (selectedFormat == fmt)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        if (isSel) colors.accentAmber.copy(alpha = 0.2f) else colors.surfaceElevated,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSel) colors.accentAmber else colors.borderSubtle,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .clickable { selectedFormat = fmt }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = fmt.name,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) colors.accentAmber else colors.textPrimary
                                )
                            }
                        }
                    }
                }

                // JPEG/WebP Quality
                if (selectedFormat == ExportFormat.JPEG || selectedFormat == ExportFormat.WebP) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "圧縮品質 (Quality)",
                                style = LightRumorTheme.typography.Label,
                                color = colors.textSecondary
                            )
                            Text(
                                text = "${jpegQuality.toInt()}%",
                                style = LightRumorTheme.typography.ValueReadout,
                                color = colors.accentAmber
                            )
                        }
                        Slider(
                            value = jpegQuality,
                            onValueChange = { jpegQuality = it },
                            valueRange = 50f..100f,
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accentAmber,
                                activeTrackColor = colors.accentAmber,
                                inactiveTrackColor = colors.borderSubtle
                            )
                        )
                    }
                }

                // Color Space
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "出力カラースペース",
                        style = LightRumorTheme.typography.Label,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(ColorSpace.sRGB, ColorSpace.AdobeRGB, ColorSpace.DisplayP3, ColorSpace.ACEScg).forEach { cs ->
                            val isSel = (selectedColorSpace == cs)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        if (isSel) colors.accentAmber.copy(alpha = 0.2f) else colors.surfaceElevated,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSel) colors.accentAmber else colors.borderSubtle,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .clickable { selectedColorSpace = cs }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cs.name,
                                    fontSize = 10.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) colors.accentAmber else colors.textPrimary
                                )
                            }
                        }
                    }
                }

                // Resolution / Max dimension
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "解像度 / リサイズ",
                        style = LightRumorTheme.typography.Label,
                        color = colors.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "原寸 (Max)", 2048 to "SNS 2048px", 3840 to "4K 3840px").forEach { (dim, label) ->
                            val isSel = (maxLongEdge == dim)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        if (isSel) colors.accentAmber.copy(alpha = 0.2f) else colors.surfaceElevated,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .border(
                                        1.dp,
                                        if (isSel) colors.accentAmber else colors.borderSubtle,
                                        RoundedCornerShape(4.dp)
                                    )
                                    .clickable { maxLongEdge = dim }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSel) colors.accentAmber else colors.textPrimary
                                )
                            }
                        }
                    }
                }

                // Watermark toggle & text field
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { enableWatermark = !enableWatermark }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "撮影情報 / ウォーターマーク付与",
                            style = LightRumorTheme.typography.Label,
                            color = colors.textPrimary
                        )
                        Switch(
                            checked = enableWatermark,
                            onCheckedChange = { enableWatermark = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = colors.accentAmber,
                                checkedTrackColor = colors.accentAmber.copy(alpha = 0.5f)
                            )
                        )
                    }

                    if (enableWatermark) {
                        OutlinedTextField(
                            value = watermarkText,
                            onValueChange = { watermarkText = it },
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = androidx.compose.ui.text.TextStyle(
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 11.sp,
                                color = colors.textPrimary
                            ),
                            label = { Text("印字テキスト (EXIF/著作権)", fontSize = 10.sp, color = colors.accentAmber) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = colors.accentAmber,
                                unfocusedBorderColor = colors.borderSubtle,
                                cursorColor = colors.accentAmber
                            ),
                            trailingIcon = {
                                if (defaultWatermarkText.isNotBlank() && watermarkText != defaultWatermarkText) {
                                    TextButton(onClick = { watermarkText = defaultWatermarkText }) {
                                        Text("リセット", fontSize = 10.sp, color = colors.accentAmber)
                                    }
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isExporting
                    ) {
                        Text(text = "キャンセル", color = colors.textSecondary)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        enabled = !isExporting,
                        onClick = {
                            if (isExporting) return@Button
                            isExporting = true
                            val config = ExportConfig(
                                format = selectedFormat,
                                jpegQuality = jpegQuality.toInt(),
                                chromaSubsampling = ChromaSubsampling.YUV444,
                                tileSize = 2048,
                                tilePadding = 16,
                                maxLongEdge = maxLongEdge,
                                enableWatermark = enableWatermark,
                                watermarkText = if (enableWatermark) watermarkText else ""
                            )
                            val finalParams = initialParams.deepCopy().apply {
                                outputColorSpace = selectedColorSpace
                            }
                            onStartExport(config, finalParams)
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accentAmber)
                    ) {
                        Text(
                            text = if (isExporting) "処理中..." else "書き出し開始",
                            color = Color.Black,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
