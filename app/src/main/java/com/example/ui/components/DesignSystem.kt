package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared spacing & geometry tokens for the Noor Al-Hijrain Large Luxury Emerald & Gold Design System.
 */
object NoorDesign {
    val ScreenHorizontalPadding: Dp = 18.dp
    val SectionSpacing: Dp = 20.dp
    val CardPadding: Dp = 20.dp
    val CardCornerRadius: Dp = 24.dp
    val HeroCornerRadius: Dp = 28.dp
    val TileCornerRadius: Dp = 22.dp
    val MinTouchTarget: Dp = 52.dp
    val MaxContentWidth: Dp = 860.dp

    val ExpandSpring = spring<Int>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
}

/**
 * Subtle luxury Islamic 8-point star lattice backdrop that adapts automatically to Light & Dark modes.
 * Kept lightweight (pure vector Canvas, low alpha) for calm legibility and zero scroll lag.
 */
@Composable
fun NoorIslamicBackground(
    modifier: Modifier = Modifier,
    backgroundStyle: String = "geometric_islamic",
    content: @Composable () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background.let { (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.4f }
    val motifColor = if (isDark) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.055f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.045f)
    }
    val goldGlow = MaterialTheme.colorScheme.secondary.copy(alpha = if (isDark) 0.08f else 0.075f)
    val bgTop = MaterialTheme.colorScheme.background
    val bgBottom = when (backgroundStyle) {
        "plain" -> MaterialTheme.colorScheme.background
        "soft_gradient" -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.22f else 0.28f)
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }

    Box(modifier = modifier.background(Brush.verticalGradient(listOf(bgTop, bgBottom)))) {
        if (backgroundStyle != "plain") {
            Canvas(modifier = Modifier.matchParentSize()) {
                if (backgroundStyle == "gold_ambient" || backgroundStyle == "geometric_islamic") {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(goldGlow, Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.06f),
                            radius = size.minDimension * 0.78f
                        ),
                        radius = size.minDimension * 0.78f,
                        center = Offset(size.width * 0.85f, size.height * 0.06f)
                    )
                }
                if (backgroundStyle == "gold_ambient") {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(goldGlow.copy(alpha = goldGlow.alpha * 0.7f), Color.Transparent),
                            center = Offset(size.width * 0.12f, size.height * 0.82f),
                            radius = size.minDimension * 0.65f
                        ),
                        radius = size.minDimension * 0.65f,
                        center = Offset(size.width * 0.12f, size.height * 0.82f)
                    )
                }
                if (backgroundStyle == "geometric_islamic") {
                    val spacing = 84.dp.toPx()
                    val radius = 22.dp.toPx()
                    val innerRadius = radius * 0.46f
                    val stroke = Stroke(width = 1.dp.toPx())
                    val cols = (size.width / spacing).toInt() + 2
                    val rows = (size.height / spacing).toInt() + 2

                    for (r in 0..rows) {
                        val cy = r * spacing
                        val xOffset = if (r % 2 == 1) spacing * 0.5f else 0f
                        for (c in -1..cols) {
                            val cx = c * spacing + xOffset
                            val path = Path()
                            val points = 16
                            for (i in 0 until points) {
                                val angle = Math.toRadians((i * 360.0 / points) - 90.0)
                                val rad = if (i % 2 == 0) radius else innerRadius
                                val px = cx + (cos(angle) * rad).toFloat()
                                val py = cy + (sin(angle) * rad).toFloat()
                                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                            }
                            path.close()
                            drawPath(path = path, color = motifColor, style = stroke)
                        }
                    }
                }
            }
        }
        content()
    }
}

/**
 * Centered responsive wrapper preventing content from stretching awkwardly on foldables/tablets.
 */
@Composable
fun NoorCenteredColumn(
    modifier: Modifier = Modifier,
    maxWidth: Dp = NoorDesign.MaxContentWidth,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(NoorDesign.SectionSpacing),
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = maxWidth),
            verticalArrangement = verticalArrangement,
            content = content
        )
    }
}

/**
 * Standardized luxury card surface using active MaterialTheme colors (supports Light, Dark & seasonal themes).
 */
@Composable
fun NoorCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = NoorDesign.CardCornerRadius,
    accentBorder: Boolean = false,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    borderColor: Color = if (accentBorder) {
        MaterialTheme.colorScheme.secondary.copy(alpha = 0.50f)
    } else {
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
    },
    contentPadding: PaddingValues = PaddingValues(NoorDesign.CardPadding),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val clickMod = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else Modifier
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (accentBorder) 1.3.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (accentBorder) 4.dp else 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .then(clickMod)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content
        )
    }
}

/**
 * Unified circular/rounded icon badge for cards, menus, and settings rows.
 */
@Composable
fun NoorIconBadge(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    tint: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
    shapeCorner: Dp = 15.dp
) {
    val iconStyle = com.example.ui.theme.LocalSeasonalThemeSpec.current.iconStyle
    val effectiveShape = when (iconStyle) {
        "classic" -> RoundedCornerShape(8.dp)
        "outlined" -> CircleShape
        else -> RoundedCornerShape(shapeCorner)
    }
    val effectiveBg = if (iconStyle == "outlined") Color.Transparent else containerColor
    val effectiveBorder = if (iconStyle == "outlined") BorderStroke(1.5.dp, tint.copy(alpha = 0.72f)) else null
    Surface(
        shape = effectiveShape,
        color = effectiveBg,
        border = effectiveBorder,
        modifier = modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Unified section header with optional leading icon, gold indicator bar, and trailing action.
 */
@Composable
fun NoorSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    badgeText: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (icon != null) {
                NoorIconBadge(
                    icon = icon,
                    size = 42.dp,
                    iconSize = 22.dp,
                    shapeCorner = 13.dp,
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    tint = MaterialTheme.colorScheme.primary
                )
            } else {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(26.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.secondary,
                                    MaterialTheme.colorScheme.primary
                                )
                            )
                        )
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!badgeText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Clean luxury menu row with guaranteed 48.dp+ touch target, icon badge, subtitle, and chevron.
 */
@Composable
fun NoorMenuRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badgeCount: Int = 0,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = tint.copy(alpha = 0.12f),
    trailingText: String? = null,
    showDivider: Boolean = false,
    onClick: () -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            NoorIconBadge(
                icon = icon,
                size = 46.dp,
                iconSize = 24.dp,
                shapeCorner = 14.dp,
                containerColor = containerColor,
                tint = tint
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.error
                ) {
                    Text(
                        text = if (badgeCount > 99) "99+" else "$badgeCount",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.size(24.dp)
            )
        }
        if (showDivider) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 18.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        }
    }
}

/**
 * Collapsible Settings section card used to keep the 9 settings categories tidy and scannable.
 */
@Composable
fun NoorSettingsSectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    modifier: Modifier = Modifier,
    headerTag: String = "",
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(NoorDesign.CardCornerRadius)
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(
            width = 1.dp,
            color = if (expanded) MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (expanded) 4.dp else 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 74.dp)
                    .clickable(role = Role.Button, onClick = onToggleExpand)
                    .padding(horizontal = 18.dp, vertical = 14.dp)
                    .then(if (headerTag.isNotBlank()) Modifier.testTag(headerTag) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                NoorIconBadge(
                    icon = icon,
                    size = 46.dp,
                    iconSize = 24.dp,
                    shapeCorner = 14.dp,
                    containerColor = if (expanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer,
                    tint = if (expanded) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                    content()
                }
            }
        }
    }
}

/**
 * Compact KPI tile for dashboards, stats, and summaries.
 */
@Composable
fun NoorStatTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    highlightError: Boolean = false
) {
    val bg = if (highlightError) MaterialTheme.colorScheme.errorContainer
    else MaterialTheme.colorScheme.surfaceContainerLow
    val valueColor = if (highlightError) MaterialTheme.colorScheme.onErrorContainer
    else MaterialTheme.colorScheme.primary
    val border = if (highlightError) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = BorderStroke(1.2.dp, border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = valueColor,
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Consistent empty state block across lists and sections.
 */
@Composable
fun NoorEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    NoorCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 18.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NoorIconBadge(
                icon = icon,
                size = 56.dp,
                iconSize = 28.dp,
                shapeCorner = 18.dp,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (action != null) {
                Spacer(Modifier.height(4.dp))
                action()
            }
        }
    }
}
