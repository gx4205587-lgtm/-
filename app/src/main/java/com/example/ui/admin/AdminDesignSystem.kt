package com.example.ui.admin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class AdminBadgeTone {
    EMERALD, GOLD, INFO, WARNING, DANGER, NEUTRAL
}

enum class AdminFeedbackType {
    SUCCESS, ERROR, WARNING, INFO
}

data class AdminFeedbackMessage(
    val text: String,
    val type: AdminFeedbackType
)

/**
 * Large, executive KPI statistic card for Admin Overview & Dashboard sections.
 */
@Composable
fun AdminKpiCard(
    value: String,
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tone: AdminBadgeTone = AdminBadgeTone.EMERALD,
    goldAccent: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val (badgeBg, badgeTint) = when (tone) {
        AdminBadgeTone.EMERALD -> AdminColors.EmeraldSoft to AdminColors.EmeraldPrimary
        AdminBadgeTone.GOLD -> AdminColors.GoldSoft to AdminColors.GoldDark
        AdminBadgeTone.INFO -> AdminColors.InfoSoft to AdminColors.Info
        AdminBadgeTone.WARNING -> AdminColors.WarningSoft to AdminColors.Warning
        AdminBadgeTone.DANGER -> AdminColors.DangerSoft to AdminColors.Danger
        AdminBadgeTone.NEUTRAL -> AdminColors.TableHeaderBg to AdminColors.InkSecondary
    }
    val borderColor = if (goldAccent) AdminColors.GoldBorder else AdminColors.BorderHairline

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AdminColors.SurfaceCard,
        border = BorderStroke(if (goldAccent) 1.4.dp else 1.dp, borderColor),
        shadowElevation = 2.dp,
        modifier = modifier
            .heightIn(min = 122.dp)
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(23.dp)
                    )
                }
                if (goldAccent) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(AdminColors.GoldPrimary)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold,
                color = if (tone == AdminBadgeTone.DANGER) AdminColors.Danger else AdminColors.InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = AdminColors.InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeTint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Elevated pure-white card used across all redesigned Admin sections.
 */
@Composable
fun AdminSectionCard(
    modifier: Modifier = Modifier,
    goldBorder: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AdminColors.SurfaceCard,
        border = BorderStroke(
            width = if (goldBorder) 1.3.dp else 1.dp,
            color = if (goldBorder) AdminColors.GoldBorder else AdminColors.BorderHairline
        ),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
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
 * Crisp executive section header with emerald icon badge, title, subtitle & optional trailing slot.
 */
@Composable
fun AdminToolbarHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(AdminColors.EmeraldSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = AdminColors.EmeraldPrimary,
                    modifier = Modifier.size(23.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = AdminColors.InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!badgeText.isNullOrBlank()) {
                        AdminStatusBadge(text = badgeText, tone = AdminBadgeTone.GOLD)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = AdminColors.InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

/**
 * Unified compact pill badge for statuses, roles, and counts.
 */
@Composable
fun AdminStatusBadge(
    text: String,
    tone: AdminBadgeTone = AdminBadgeTone.EMERALD,
    modifier: Modifier = Modifier
) {
    val (bg, fg) = when (tone) {
        AdminBadgeTone.EMERALD -> AdminColors.SuccessSoft to AdminColors.Success
        AdminBadgeTone.GOLD -> AdminColors.GoldSoft to AdminColors.GoldDark
        AdminBadgeTone.INFO -> AdminColors.InfoSoft to AdminColors.Info
        AdminBadgeTone.WARNING -> AdminColors.WarningSoft to AdminColors.Warning
        AdminBadgeTone.DANGER -> AdminColors.DangerSoft to AdminColors.Danger
        AdminBadgeTone.NEUTRAL -> AdminColors.TableHeaderBg to AdminColors.InkSecondary
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(0.8.dp, fg.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Unified primary button with loading spinner and automatic duplicate-tap prevention.
 */
@Composable
fun AdminActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    isDanger: Boolean = false,
    isGold: Boolean = false
) {
    val containerColor = when {
        isDanger -> AdminColors.Danger
        isGold -> AdminColors.GoldPrimary
        else -> AdminColors.EmeraldPrimary
    }
    val contentColor = if (isGold) AdminColors.SidebarDeep else Color.White
    Button(
        onClick = { if (!isLoading && enabled) onClick() },
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.45f),
            disabledContentColor = contentColor.copy(alpha = 0.78f)
        ),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = contentColor
            )
            Spacer(Modifier.width(8.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Unified outlined button with loading spinner and duplicate-tap protection.
 */
@Composable
fun AdminOutlinedActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    isLoading: Boolean = false,
    enabled: Boolean = true,
    isDanger: Boolean = false
) {
    val tint = if (isDanger) AdminColors.Danger else AdminColors.EmeraldPrimary
    OutlinedButton(
        onClick = { if (!isLoading && enabled) onClick() },
        enabled = enabled && !isLoading,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, tint.copy(alpha = if (enabled) 0.55f else 0.25f)),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = tint),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = tint)
            Spacer(Modifier.width(6.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Reusable Search + Filter Chips + Sort toggle bar for Admin data tables.
 */
@Composable
fun AdminSearchFilterSortBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    searchPlaceholder: String,
    filterOptions: List<Pair<String, String>>,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    modifier: Modifier = Modifier,
    sortLabel: String? = null,
    onCycleSort: (() -> Unit)? = null,
    searchTag: String = "admin_table_search"
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text(searchPlaceholder, color = AdminColors.InkMuted) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = AdminColors.EmeraldPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = "مسح البحث", modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AdminColors.EmeraldPrimary,
                    unfocusedBorderColor = AdminColors.BorderHairline,
                    focusedContainerColor = AdminColors.SurfaceCard,
                    unfocusedContainerColor = AdminColors.SurfaceCard
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag(searchTag)
            )
            if (sortLabel != null && onCycleSort != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AdminColors.GoldSoft,
                    border = BorderStroke(1.dp, AdminColors.GoldBorder),
                    onClick = onCycleSort,
                    modifier = Modifier.heightIn(min = 52.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Sort,
                            contentDescription = null,
                            tint = AdminColors.GoldDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = sortLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = AdminColors.GoldDark,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (filterOptions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterOptions.forEach { (key, label) ->
                    val selected = selectedFilter == key
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectFilter(key) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AdminColors.EmeraldPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = AdminColors.SurfaceCard,
                            labelColor = AdminColors.InkSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = AdminColors.BorderHairline,
                            selectedBorderColor = AdminColors.EmeraldPrimary
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }
    }
}

/**
 * Header row for wide-screen multi-column Admin data tables.
 */
@Composable
fun AdminTableHeaderBar(
    columns: List<Pair<String, Float>>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AdminColors.TableHeaderBg,
        border = BorderStroke(1.dp, AdminColors.BorderHairline),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            columns.forEach { (title, weight) ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = AdminColors.EmeraldPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(weight)
                )
            }
        }
    }
}

/**
 * Prominent feedback banner shown after DB-confirmed success, error, warning, or info events.
 */
@Composable
fun AdminFeedbackBanner(
    message: AdminFeedbackMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = message != null, modifier = modifier) {
        message?.let { msg ->
            val (bg, fg, icon) = when (msg.type) {
                AdminFeedbackType.SUCCESS -> Triple(AdminColors.SuccessSoft, AdminColors.Success, Icons.Filled.CheckCircle)
                AdminFeedbackType.ERROR -> Triple(AdminColors.DangerSoft, AdminColors.Danger, Icons.Filled.ErrorOutline)
                AdminFeedbackType.WARNING -> Triple(AdminColors.WarningSoft, AdminColors.Warning, Icons.Filled.WarningAmber)
                AdminFeedbackType.INFO -> Triple(AdminColors.InfoSoft, AdminColors.Info, Icons.Filled.Info)
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(1.dp, fg.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
                    Text(
                        text = msg.text,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = fg,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "إغلاق التنبيه", tint = fg, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

/**
 * Unsaved-changes toolbar with Preview, Discard, and Save/Publish actions.
 */
@Composable
fun AdminUnsavedChangesBar(
    isAr: Boolean,
    hasUnsavedChanges: Boolean,
    isSaving: Boolean,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onPreview: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (hasUnsavedChanges) AdminColors.GoldSoft else AdminColors.SurfaceSubtle,
        border = BorderStroke(
            width = 1.2.dp,
            color = if (hasUnsavedChanges) AdminColors.GoldPrimary else AdminColors.BorderHairline
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (hasUnsavedChanges) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = AdminColors.GoldDark, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isAr) "لديك تعديلات غير محفوظة — يمكنك معاينتها أو التراجع عنها قبل النشر"
                        else "You have unsaved changes — preview or discard before publishing",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AdminColors.GoldDark
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onPreview != null) {
                    AdminOutlinedActionButton(
                        text = if (isAr) "معاينة" else "Preview",
                        icon = Icons.Filled.Preview,
                        onClick = onPreview,
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (hasUnsavedChanges) {
                    TextButton(
                        onClick = onDiscard,
                        enabled = !isSaving,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null, tint = AdminColors.Danger, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isAr) "تراجع" else "Discard",
                            color = AdminColors.Danger,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                AdminActionButton(
                    text = if (isAr) "حفظ ونشر" else "Save & Publish",
                    icon = Icons.Filled.Save,
                    onClick = onSave,
                    isLoading = isSaving,
                    enabled = !isSaving,
                    modifier = Modifier.weight(1.2f)
                )
            }
        }
    }
}

@Composable
fun AdminEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    minHeight: Dp = 140.dp
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AdminColors.SurfaceSubtle,
        border = BorderStroke(1.dp, AdminColors.BorderHairline),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = AdminColors.InkMuted, modifier = Modifier.size(34.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = AdminColors.InkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AdminColors.InkSecondary)
        }
    }
}

@Composable
fun AdminGoldDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = AdminColors.BorderHairline
    )
}
