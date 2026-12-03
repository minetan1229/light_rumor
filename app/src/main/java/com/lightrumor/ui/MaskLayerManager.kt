package com.lightrumor.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightrumor.*

/**
 * MaskLayerManager: Phase 5 Multi-Layer Local Masking Studio.
 * Integrates:
 * - Layer Stack with Reorder, Visibility, Invert, Opacity, Delete
 * - 9 Mask Types: Linear, Radial, Polygon, Brush, Luma, Color, Depth, Edge, Composite
 * - Boolean Operations: SET (Replace), ADD (Union), SUB (Subtract), INT (Intersect)
 * - Local Tone & Color Adjustments (Exposure, WB, Contrast, Highlights, Saturation)
 * - Stylus Pressure-Sensitive Brush Canvas (Android MotionEvent getPressure())
 * - Zero AI dependencies, zero emojis, industrial camera chassis styling.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun MaskLayerManager(
    maskLayers: List<MaskLayerState>,
    onLayersChange: (List<MaskLayerState>) -> Unit,
    selectedLayerIndex: Int,
    onSelectLayer: (Int) -> Unit,
    hapticManager: HapticManager?,
    modifier: Modifier = Modifier
) {
    val colors = LightRumorTheme.colors
    var showAddDialog by remember { mutableStateOf(false) }
    var activeSubTab by remember { mutableStateOf(0) } // 0: LAYERS, 1: ADJUST, 2: STYLUS

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.surface)
            .border(1.dp, colors.borderStrong)
    ) {
        // 1. Top Sub-Header & Mode Switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceElevated)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("レイヤー (${maskLayers.size})", "調整", "スタイラスブラシ").forEachIndexed { idx, title ->
                    val isSel = (activeSubTab == idx)
                    Box(
                        modifier = Modifier
                            .background(
                                if (isSel) colors.surfacePressed else Color.Transparent,
                                RoundedCornerShape(2.dp)
                            )
                            .border(
                                1.dp,
                                if (isSel) colors.accentAmber else colors.borderSubtle,
                                RoundedCornerShape(2.dp)
                            )
                            .clickable {
                                hapticManager?.performDialTick()
                                activeSubTab = idx
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = title,
                            fontFamily = FontFamily.SansSerif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (isSel) colors.accentAmber else colors.textSecondary
                        )
                    }
                }
            }

            // + マスク追加 Button
            Box(
                modifier = Modifier
                    .background(colors.accentAmber, RoundedCornerShape(2.dp))
                    .clickable {
                        hapticManager?.performDialTick()
                        showAddDialog = true
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "+ マスク追加",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = colors.background
                )
            }
        }

        // 2. Main Content Area
        Box(modifier = Modifier.weight(1.0f).fillMaxWidth()) {
            when (activeSubTab) {
                0 -> {
                    // LAYERS STACK
                    if (maskLayers.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "有効なマスクがありません。[+ マスク追加] で開始",
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 13.sp,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(maskLayers) { index, layer ->
                                val isSelected = (index == selectedLayerIndex)
                                MaskLayerRow(
                                    layer = layer,
                                    isSelected = isSelected,
                                    onSelect = {
                                        hapticManager?.performDialTick()
                                        onSelectLayer(index)
                                    },
                                    onToggleVisible = {
                                        val updated = maskLayers.toMutableList()
                                        if (index in updated.indices) {
                                            updated[index] = updated[index].copy(enabled = !updated[index].enabled)
                                            onLayersChange(updated)
                                        }
                                    },
                                    onToggleInvert = {
                                        val updated = maskLayers.toMutableList()
                                        if (index in updated.indices) {
                                            updated[index] = updated[index].copy(inverted = !updated[index].inverted)
                                            onLayersChange(updated)
                                        }
                                    },
                                    onBooleanOpChange = { newOp ->
                                        val updated = maskLayers.toMutableList()
                                        if (index in updated.indices) {
                                            updated[index] = updated[index].copy(booleanOp = newOp)
                                            onLayersChange(updated)
                                        }
                                    },
                                    onDelete = {
                                        val isSelectedDeleted = (index == selectedLayerIndex)
                                        val updated = maskLayers.toMutableList()
                                        if (index in updated.indices) {
                                            updated.removeAt(index)
                                            onLayersChange(updated)
                                            if (updated.isEmpty()) {
                                                onSelectLayer(0)
                                            } else if (isSelectedDeleted) {
                                                onSelectLayer(maxOf(0, index - 1))
                                            } else if (index < selectedLayerIndex) {
                                                onSelectLayer(selectedLayerIndex - 1)
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // LOCAL ADJUSTMENTS PANEL FOR SELECTED MASK
                    val selectedLayer = maskLayers.getOrNull(selectedLayerIndex)
                    if (selectedLayer == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "マスクレイヤーを選択してパラメータを調整",
                                fontFamily = FontFamily.SansSerif,
                                fontSize = 13.sp,
                                color = colors.textSecondary
                            )
                        }
                    } else {
                        LocalAdjustmentsPanel(
                            layer = selectedLayer,
                            onLayerUpdated = { updatedLayer ->
                                val updated = maskLayers.toMutableList()
                                if (selectedLayerIndex in updated.indices) {
                                    updated[selectedLayerIndex] = updatedLayer
                                    onLayersChange(updated)
                                }
                            },
                            hapticManager = hapticManager
                        )
                    }
                }

                2 -> {
                    // STYLUS PRESSURE BRUSH CANVAS
                    val selectedLayer = maskLayers.getOrNull(selectedLayerIndex)
                    StylusBrushCanvas(
                        activeLayer = selectedLayer,
                        onStrokeFinished = { newStrokes ->
                            if (selectedLayer != null) {
                                val updatedStrokes = selectedLayer.brushStrokes + newStrokes
                                val updatedLayer = selectedLayer.copy(
                                    type = MaskType.BRUSH,
                                    brushStrokes = updatedStrokes
                                )
                                val updatedList = maskLayers.toMutableList()
                                if (selectedLayerIndex in updatedList.indices) {
                                    updatedList[selectedLayerIndex] = updatedLayer
                                    onLayersChange(updatedList)
                                }
                            }
                        },
                        onClearStrokes = {
                            if (selectedLayer != null) {
                                val updatedLayer = selectedLayer.copy(brushStrokes = emptyList())
                                val updatedList = maskLayers.toMutableList()
                                if (selectedLayerIndex in updatedList.indices) {
                                    updatedList[selectedLayerIndex] = updatedLayer
                                    onLayersChange(updatedList)
                                }
                            }
                        }
                    )
                }
            }
        }

        // 3. Add Mask Modal Dialog
        if (showAddDialog) {
            AddMaskModal(
                onDismiss = { showAddDialog = false },
                onAddMask = { maskType ->
                    showAddDialog = false
                    val newName = "${maskType.displayName} ${maskLayers.size + 1}"
                    val newLayer = MaskLayerState(
                        name = newName,
                        type = maskType,
                        booleanOp = if (maskLayers.isEmpty()) BooleanOp.REPLACE else BooleanOp.UNION
                    )
                    val updated = maskLayers + newLayer
                    onLayersChange(updated)
                    onSelectLayer(updated.size - 1)
                    activeSubTab = 0
                }
            )
        }
    }
}

@Composable
private fun MaskLayerRow(
    layer: MaskLayerState,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onToggleVisible: () -> Unit,
    onToggleInvert: () -> Unit,
    onBooleanOpChange: (BooleanOp) -> Unit,
    onDelete: () -> Unit
) {
    val colors = LightRumorTheme.colors

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                if (isSelected) colors.surfacePressed else colors.surfaceElevated,
                RoundedCornerShape(2.dp)
            )
            .border(
                1.dp,
                if (isSelected) colors.accentAmber else colors.borderSubtle,
                RoundedCornerShape(2.dp)
            )
            .clickable { onSelect() }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Visibility LED Indicator
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        if (layer.enabled) colors.accentAmber else colors.borderStrong,
                        RoundedCornerShape(1.dp)
                    )
                    .clickable { onToggleVisible() }
            )

            Box(
                modifier = Modifier
                    .background(colors.surface, RoundedCornerShape(2.dp))
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(2.dp))
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = layer.type.displayName,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
            }

            Text(
                text = layer.name,
                fontFamily = FontFamily.SansSerif,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                color = colors.textPrimary,
                maxLines = 1
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(if (layer.inverted) colors.accentAmber else Color.Transparent, RoundedCornerShape(2.dp))
                    .border(1.dp, if (layer.inverted) colors.accentAmber else colors.borderSubtle, RoundedCornerShape(2.dp))
                    .clickable { onToggleInvert() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "反転",
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (layer.inverted) colors.background else colors.textSecondary
                )
            }

            Box(
                modifier = Modifier
                    .background(colors.surface, RoundedCornerShape(2.dp))
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(2.dp))
                    .clickable {
                        val nextOp = nextMaskBooleanOp(layer.booleanOp)
                        onBooleanOpChange(nextOp)
                    }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = layer.booleanOp.displayName,
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentAmber
                )
            }

            Box(
                modifier = Modifier
                    .background(colors.surface, RoundedCornerShape(2.dp))
                    .border(1.dp, colors.borderSubtle, RoundedCornerShape(2.dp))
                    .clickable { onDelete() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "削除",
                    fontFamily = FontFamily.SansSerif,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    color = colors.statusReject
                )
            }
        }
    }
}


internal fun nextMaskBooleanOp(current: BooleanOp): BooleanOp = when (current) {
    BooleanOp.REPLACE -> BooleanOp.UNION
    BooleanOp.UNION -> BooleanOp.SUBTRACT
    BooleanOp.SUBTRACT -> BooleanOp.INTERSECT
    BooleanOp.INTERSECT -> BooleanOp.REPLACE
}
