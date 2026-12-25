package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.model.HomeTileConfig
import com.example.model.HomeTileKey
import com.example.model.HomeTileSize
import com.example.ui.components.NoorCard
import com.example.ui.components.NoorDesign
import com.example.ui.components.NoorIconBadge

sealed class HomeLayoutRow {
    data class Single(val tile: HomeTileConfig) : HomeLayoutRow()
    data class Pair(val first: HomeTileConfig, val second: HomeTileConfig) : HomeLayoutRow()
}

/**
 * Packs visible tiles into single full-width rows or 2-column paired rows depending on
 * screen width, user grid preference, and each tile's selected size.
 */
fun buildHomeLayoutRows(
    tiles: List<HomeTileConfig>,
    allowTwoColumns: Boolean
): List<HomeLayoutRow> {
    val result = mutableListOf<HomeLayoutRow>()
    val visible = tiles.filter { it.visible }.sortedBy { it.order }
    var i = 0
    while (i < visible.size) {
        val current = visible[i]
        val curKey = current.tileKeyOrNull()
        val curFull = !allowTwoColumns ||
            current.sizeEnum().spansFullWidth ||
            curKey?.supportsHalfWidth == false
        if (!curFull && i + 1 < visible.size) {
            val next = visible[i + 1]
            val nextKey = next.tileKeyOrNull()
            val nextFull = next.sizeEnum().spansFullWidth || nextKey?.supportsHalfWidth == false
            if (!nextFull) {
                result.add(HomeLayoutRow.Pair(current, next))
                i += 2
                continue
            }
        }
        result.add(HomeLayoutRow.Single(current))
        i += 1
    }
    return result
}

fun HomeTileSize.minHeightDp(cardScale: Float): Dp {
    val base = when (this) {
        HomeTileSize.SMALL -> 108f
        HomeTileSize.MEDIUM -> 134f
        HomeTileSize.LARGE -> 152f
        HomeTileSize.WIDE -> 124f
        HomeTileSize.FULL_HEIGHT -> 210f
    }
    return (base * cardScale.coerceIn(0.85f, 1.30f)).dp
}

/**
 * Inline reorder banner displayed on Home when user activates drag-and-arrange mode.
 */
@Composable
fun HomeReorderControlBar(
    isArabic: Boolean,
    onOpenFullCustomize: () -> Unit,
    onResetOrder: () -> Unit,
    onDone: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth().testTag("home_reorder_bar")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.DragIndicator,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isArabic) "اضغط مطولاً للسحب أو استخدم الأسهم" else "Long-press to drag or use arrows",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(onClick = onResetOrder, modifier = Modifier.testTag("home_reset_order_btn")) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = if (isArabic) "إعادة الترتيب الافتراضي" else "Reset order", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onOpenFullCustomize, modifier = Modifier.testTag("home_open_customize_from_bar_btn")) {
                    Icon(Icons.Filled.Tune, contentDescription = if (isArabic) "تخصيص واجهتي" else "Customize", tint = MaterialTheme.colorScheme.primary)
                }
                TextButton(onClick = onDone, modifier = Modifier.testTag("home_reorder_done_btn")) {
                    Text(if (isArabic) "تم" else "Done", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

/**
 * Wraps any Home tile with long-press drag-and-drop support and optional inline reorder controls.
 */
@Composable
fun ReorderableHomeTileWrapper(
    tileKey: String,
    isReorderMode: Boolean,
    allowReorder: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    isArabic: Boolean,
    onStartReorderMode: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDragSwap: (deltaSteps: Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var accumulatedY by remember(tileKey) { mutableFloatStateOf(0f) }
    var isDragging by remember(tileKey) { mutableFloatStateOf(0f) } // 1f = dragging
    val scale by animateFloatAsState(targetValue = if (isDragging > 0.5f) 1.03f else 1f, label = "tile_scale")
    val highlightColor by animateColorAsState(
        targetValue = if (isDragging > 0.5f || isReorderMode) MaterialTheme.colorScheme.secondary.copy(alpha = 0.72f) else Color.Transparent,
        label = "tile_border"
    )

    val dragModifier = if (allowReorder) {
        Modifier.pointerInput(tileKey, allowReorder) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    isDragging = 1f
                    accumulatedY = 0f
                    onStartReorderMode()
                },
                onDragEnd = {
                    isDragging = 0f
                    accumulatedY = 0f
                },
                onDragCancel = {
                    isDragging = 0f
                    accumulatedY = 0f
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    accumulatedY += dragAmount.y
                    val stepThreshold = 135f
                    if (accumulatedY >= stepThreshold) {
                        accumulatedY = 0f
                        onDragSwap(1)
                    } else if (accumulatedY <= -stepThreshold) {
                        accumulatedY = 0f
                        onDragSwap(-1)
                    }
                }
            )
        }
    } else Modifier

    Box(
        modifier = modifier
            .zIndex(if (isDragging > 0.5f) 10f else 0f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = if (isDragging > 0.5f) (accumulatedY * 0.35f) else 0f
            }
            .then(dragModifier)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (isReorderMode && allowReorder) {
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    border = BorderStroke(1.dp, highlightColor),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.DragIndicator, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text(
                                text = HomeTileKey.fromId(tileKey)?.let { if (isArabic) it.titleAr else it.titleEn } ?: tileKey,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            IconButton(
                                onClick = onMoveUp,
                                enabled = !isFirst,
                                modifier = Modifier.testTag("home_move_up_$tileKey")
                            ) {
                                Icon(Icons.Filled.ArrowUpward, contentDescription = if (isArabic) "تحريك للأعلى" else "Move up", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = onMoveDown,
                                enabled = !isLast,
                                modifier = Modifier.testTag("home_move_down_$tileKey")
                            ) {
                                Icon(Icons.Filled.ArrowDownward, contentDescription = if (isArabic) "تحريك للأسفل" else "Move down", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isDragging > 0.5f) Modifier.background(Color.Transparent, RoundedCornerShape(NoorDesign.CardCornerRadius))
                        else Modifier
                    )
            ) {
                content()
            }
        }
    }
}

/**
 * Tile #12: Books, Tafsir & Hadith Encyclopedia entry card.
 */
@Composable
fun HomeBooksTafsirCard(
    isArabic: Boolean,
    isHalfWidth: Boolean,
    minHeight: Dp,
    onOpenLibrary: () -> Unit,
    onOpenTafsir: () -> Unit,
    onOpenHadith: () -> Unit,
    modifier: Modifier = Modifier
) {
    NoorCard(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        accentBorder = true,
        contentPadding = PaddingValues(if (isHalfWidth) 14.dp else 18.dp),
        modifier = modifier
            .heightIn(min = minHeight)
            .testTag("home_books_tafsir_card"),
        onClick = onOpenLibrary
    ) {
        if (isHalfWidth) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NoorIconBadge(
                    icon = Icons.Filled.LocalLibrary,
                    size = 48.dp,
                    iconSize = 24.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = if (isArabic) "الكتب والتفسير" else "Books & Tafsir",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isArabic) "مكتبة • حديث • تفسير" else "Library • Hadith",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                NoorIconBadge(
                    icon = Icons.Filled.LocalLibrary,
                    size = 54.dp,
                    iconSize = 28.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isArabic) "الكتب والتفسير والحديث" else "Books, Tafsir & Hadith",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isArabic) "المكتبة الإسلامية الموثوقة والتفاسير وموسوعة الحديث"
                        else "Curated Islamic library, Tafsir & Hadith encyclopedia",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button, onClick = onOpenTafsir)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Text(if (isArabic) "التفاسير" else "Tafsir", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button, onClick = onOpenHadith)
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                Text(if (isArabic) "الحديث النبوي" else "Hadith", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact quick-access card used when a tile is rendered in a 2-column paired row.
 */
@Composable
fun HomeCompactPairTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    minHeight: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(NoorDesign.TileCornerRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
        shadowElevation = 2.dp,
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(RoundedCornerShape(NoorDesign.TileCornerRadius))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NoorIconBadge(
                icon = icon,
                size = 48.dp,
                iconSize = 24.dp,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
