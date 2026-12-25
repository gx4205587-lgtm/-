package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.data.LocalUse24Hour
import com.example.data.NotificationInboxEntity
import com.example.data.TimeDateFormatter
import com.example.model.NotificationCategory
import com.example.model.NotificationTargetSection
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun categoryIcon(cat: NotificationCategory): ImageVector = when (cat) {
    NotificationCategory.PRAYER -> Icons.Filled.Mosque
    NotificationCategory.QURAN -> Icons.Filled.MenuBook
    NotificationCategory.AZKAR -> Icons.Filled.AutoAwesome
    NotificationCategory.OCCASIONS -> Icons.Filled.EventAvailable
    NotificationCategory.DAILY_CONTENT -> Icons.Filled.WbSunny
    NotificationCategory.WEATHER -> Icons.Filled.Thunderstorm
    NotificationCategory.ADMIN -> Icons.Filled.Campaign
}

private fun formatInboxTimestamp(epochMs: Long, isArabic: Boolean, use24Hour: Boolean): String {
    val dateFmt = SimpleDateFormat("dd/MM", Locale.US)
    val time24Fmt = SimpleDateFormat("HH:mm", Locale.US)
    val d = Date(epochMs)
    return "${dateFmt.format(d)} • ${TimeDateFormatter.formatTime24String(time24Fmt.format(d), use24Hour = use24Hour, isArabic = isArabic)}"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateTarget: (targetSection: String, targetArg: String) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    BackHandler { onBack() }

    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val use24Hour = LocalUse24Hour.current

    val inbox by viewModel.notificationInbox.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()

    var filterKey by remember { mutableStateOf("all") }
    var confirmClearAll by remember { mutableStateOf(false) }

    val filtered = remember(inbox, filterKey) {
        when (filterKey) {
            "all" -> inbox
            "unread" -> inbox.filter { !it.isRead }
            "important" -> inbox.filter { it.isImportant }
            else -> inbox.filter { it.category == filterKey }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isAr) "مركز الإشعارات" else "Notification Center",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isAr) {
                                if (unreadCount > 0) "لديك $unreadCount إشعاراً غير مقروء" else "جميع الإشعارات مقروءة"
                            } else {
                                if (unreadCount > 0) "$unreadCount unread notifications" else "All caught up"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("notif_center_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = if (isAr) "رجوع" else "Back")
                    }
                },
                actions = {
                    if (unreadCount > 0) {
                        IconButton(
                            onClick = { viewModel.markAllNotificationsRead() },
                            modifier = Modifier.testTag("notif_mark_all_read_btn")
                        ) {
                            Icon(
                                Icons.Filled.DoneAll,
                                contentDescription = if (isAr) "تحديد الكل كمقروء" else "Mark all read",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("notif_center_open_settings_btn")
                    ) {
                        Icon(
                            Icons.Filled.Settings,
                            contentDescription = if (isAr) "إعدادات التنبيهات" else "Notification Settings"
                        )
                    }
                    if (inbox.isNotEmpty()) {
                        IconButton(
                            onClick = { confirmClearAll = true },
                            modifier = Modifier.testTag("notif_clear_all_btn")
                        ) {
                            Icon(
                                Icons.Filled.DeleteSweep,
                                contentDescription = if (isAr) "حذف جميع الإشعارات" else "Clear all",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Filter bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterKey == "all",
                    onClick = { filterKey = "all" },
                    label = { Text(if (isAr) "الكل (${inbox.size})" else "All (${inbox.size})") },
                    modifier = Modifier.testTag("notif_filter_all")
                )
                FilterChip(
                    selected = filterKey == "unread",
                    onClick = { filterKey = "unread" },
                    label = { Text(if (isAr) "غير المقروءة ($unreadCount)" else "Unread ($unreadCount)") },
                    modifier = Modifier.testTag("notif_filter_unread")
                )
                FilterChip(
                    selected = filterKey == "important",
                    onClick = { filterKey = "important" },
                    label = { Text(if (isAr) "المهمة" else "Important") },
                    modifier = Modifier.testTag("notif_filter_important")
                )
                NotificationCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = filterKey == cat.id,
                        onClick = { filterKey = cat.id },
                        label = { Text(if (isAr) cat.labelAr else cat.labelEn) }
                    )
                }
            }

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Filled.NotificationsNone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                if (isAr) "لا توجد إشعارات في هذا التصنيف حالياً" else "No notifications here yet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                if (isAr) "ستظهر هنا تنبيهات مواقيت الصلاة، الأذكار، الختمة، المناسبات الإسلامية وإشعارات الإدارة."
                                else "Prayer alerts, Azkar, Khatmah reminders, Islamic occasions, and announcements appear here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = onOpenSettings) {
                                    Text(if (isAr) "ضبط التنبيهات" else "Settings")
                                }
                                Button(onClick = { viewModel.testNotificationAndSound(context) }) {
                                    Text(if (isAr) "إرسال تنبيه تجريبي" else "Send Test")
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp, 6.dp, 16.dp, 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        NotificationInboxCard(
                            item = item,
                            isArabic = isAr,
                            use24Hour = use24Hour,
                            onClick = {
                                viewModel.markNotificationRead(item.id)
                                onNavigateTarget(item.targetSection, item.targetArg)
                            },
                            onToggleImportant = {
                                viewModel.toggleNotificationImportant(item.id, !item.isImportant)
                            },
                            onDelete = {
                                viewModel.deleteNotification(item.id)
                            }
                        )
                    }
                }
            }
        }
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text(if (isAr) "حذف جميع الإشعارات؟" else "Clear all notifications?") },
            text = {
                Text(
                    if (isAr) "سيتم حذف جميع الإشعارات المحفوظة في مركز الإشعارات على هذا الجهاز."
                    else "This removes all saved notifications from your local inbox."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClearAll = false
                        viewModel.clearAllNotifications()
                    }
                ) {
                    Text(if (isAr) "حذف الكل" else "Clear All", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) {
                    Text(strings.closeBtn)
                }
            }
        )
    }
}

@Composable
private fun NotificationInboxCard(
    item: NotificationInboxEntity,
    isArabic: Boolean,
    use24Hour: Boolean,
    onClick: () -> Unit,
    onToggleImportant: () -> Unit,
    onDelete: () -> Unit
) {
    val category = NotificationCategory.fromId(item.category)
    val destination = NotificationTargetSection.fromId(item.targetSection)
    val containerColor = if (!item.isRead) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(
            width = if (!item.isRead) 1.2.dp else 1.dp,
            color = if (!item.isRead) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("notif_item_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (!item.isRead) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = if (isArabic) category.labelAr else category.labelEn,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isArabic) category.labelAr else category.labelEn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        text = formatInboxTimestamp(item.createdAtMs, isArabic, use24Hour),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onToggleImportant,
                        modifier = Modifier.testTag("notif_star_${item.id}")
                    ) {
                        Icon(
                            imageVector = if (item.isImportant) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (isArabic) "تحديد كمهم" else "Bookmark important",
                            tint = if (item.isImportant) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("notif_delete_${item.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = if (isArabic) "حذف الإشعار" else "Delete notification",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            if (item.imageUrl.startsWith("https://", ignoreCase = true)) {
                AsyncImage(
                    model = item.imageUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (!item.isRead) FontWeight.Bold else FontWeight.SemiBold
            )
            Text(
                text = item.body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "فتح: ${destination.labelAr}" else "Open: ${destination.labelEn}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                if (item.source == "admin") {
                    Text(
                        text = if (isArabic) "من الإدارة" else "Official",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}
