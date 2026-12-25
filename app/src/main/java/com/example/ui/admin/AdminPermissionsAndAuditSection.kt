package com.example.ui.admin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AdminAuditLogDoc
import com.example.model.AdminMemberDoc
import com.example.model.AdminSection
import com.example.model.AdminUndoHelper
import com.example.ui.MainViewModel
import com.example.ui.UiState
import com.example.ui.appStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminPermissionsAndUsersSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val users by viewModel.adminUsers.collectAsStateWithLifecycle()
    val membersUi by viewModel.adminMembersState.collectAsStateWithLifecycle()
    val members = (membersUi as? UiState.Success)?.data.orEmpty()

    var targetUid by remember { mutableStateOf("") }
    var targetEmail by remember { mutableStateOf("") }
    var targetName by remember { mutableStateOf("") }
    var selectedPerms by remember { mutableStateOf<Set<String>>(emptySet()) }
    var memberEnabled by remember { mutableStateOf(true) }
    var isSavingPerms by remember { mutableStateOf(false) }
    var pendingDeleteMember by remember { mutableStateOf<AdminMemberDoc?>(null) }
    var pendingRoleChange by remember { mutableStateOf<Triple<String, String, String>?>(null) } // uid, name, newRole
    var feedback by remember { mutableStateOf<AdminFeedbackMessage?>(null) }

    // Search, Filter & Sort for Users Table
    var searchQuery by remember { mutableStateOf("") }
    var roleFilter by remember { mutableStateOf("all") }
    var sortMode by remember { mutableIntStateOf(0) } // 0=Name, 1=Pages read desc

    val filteredUsers = remember(users, searchQuery, roleFilter, sortMode) {
        val q = searchQuery.trim().lowercase()
        val matched = users.filter { u ->
            val hitsQ = q.isBlank() ||
                u.displayName.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.userId.lowercase().contains(q)
            val hitsRole = roleFilter == "all" || u.role == roleFilter
            hitsQ && hitsRole
        }
        if (sortMode == 1) matched.sortedByDescending { it.totalPagesRead }
        else matched.sortedBy { it.displayName.ifBlank { it.email } }
    }

    val hasFormDraft = targetUid.isNotBlank() || targetEmail.isNotBlank() || selectedPerms.isNotEmpty()

    fun resetForm() {
        targetUid = ""; targetEmail = ""; targetName = ""
        selectedPerms = emptySet(); memberEnabled = true
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminColors.Canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { AdminFeedbackBanner(message = feedback, onDismiss = { feedback = null }) }

        // KPI Summary Row
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AdminKpiCard(
                    value = "${users.size}",
                    label = if (isAr) "إجمالي المستخدمين" else "Total Users",
                    icon = Icons.Filled.Groups,
                    tone = AdminBadgeTone.EMERALD,
                    modifier = Modifier.weight(1f)
                )
                AdminKpiCard(
                    value = "${members.count { it.enabled }}",
                    label = if (isAr) "مشرفون نشطون" else "Active Admins",
                    icon = Icons.Filled.AdminPanelSettings,
                    tone = AdminBadgeTone.GOLD,
                    goldAccent = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Per-Section Permissions Form
        item {
            AdminSectionCard(goldBorder = hasFormDraft) {
                AdminToolbarHeader(
                    icon = Icons.Filled.AdminPanelSettings,
                    title = if (isAr) "إدارة صلاحيات الأقسام للمشرفين" else "Per-Section Admin Permissions",
                    subtitle = if (isAr) "اختر مستخدماً أو أدخل UID لتحديد الأقسام المسموح له بإدارتها في قواعد Firestore"
                    else "Assign granular section permissions enforced by Firestore rules",
                    trailing = if (hasFormDraft) {
                        {
                            TextButton(onClick = { resetForm() }) {
                                Icon(Icons.Filled.RestartAlt, null, tint = AdminColors.Danger, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isAr) "تراجع" else "Discard", color = AdminColors.Danger, fontWeight = FontWeight.Bold)
                            }
                        }
                    } else null
                )

                OutlinedTextField(
                    value = targetUid,
                    onValueChange = { targetUid = it },
                    label = { Text("Firebase UID") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = AdminColors.EmeraldPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = targetEmail,
                        onValueChange = { targetEmail = it },
                        label = { Text("Email") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetName,
                        onValueChange = { targetName = it },
                        label = { Text(if (isAr) "الاسم" else "Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = "all" in selectedPerms,
                        onClick = { selectedPerms = if ("all" in selectedPerms) emptySet() else setOf("all") },
                        label = { Text(if (isAr) "كل الأقسام" else "All Sections", style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AdminColors.GoldPrimary,
                            selectedLabelColor = AdminColors.SidebarDeep
                        )
                    )
                    AdminSection.entries.forEach { sec ->
                        val active = sec.key in selectedPerms || "all" in selectedPerms
                        FilterChip(
                            selected = active,
                            onClick = {
                                val next = selectedPerms.toMutableSet().apply { remove("all") }
                                if (sec.key in next) next.remove(sec.key) else next.add(sec.key)
                                selectedPerms = next
                            },
                            label = { Text(AdminHubCategories.displayTitle(sec, isAr), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AdminColors.EmeraldPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (isAr) "حساب المشرف مفعّل" else "Admin account active", fontWeight = FontWeight.SemiBold)
                    Switch(
                        checked = memberEnabled,
                        onCheckedChange = { memberEnabled = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = AdminColors.EmeraldPrimary, checkedThumbColor = Color.White)
                    )
                }
                AdminActionButton(
                    text = if (isAr) "حفظ الصلاحيات" else "Save Permissions",
                    icon = Icons.Filled.Save,
                    isLoading = isSavingPerms,
                    onClick = {
                        if (isSavingPerms) return@AdminActionButton
                        if (targetUid.isBlank() || selectedPerms.isEmpty()) {
                            feedback = AdminFeedbackMessage(
                                text = if (isAr) "أدخل UID واختر قسماً واحداً على الأقل." else "Provide UID & permissions.",
                                type = AdminFeedbackType.WARNING
                            )
                            return@AdminActionButton
                        }
                        isSavingPerms = true
                        feedback = null
                        viewModel.saveAdminMemberPermissions(
                            uid = targetUid.trim(),
                            email = targetEmail.trim(),
                            displayName = targetName.trim(),
                            permissions = selectedPerms.toList(),
                            enabled = memberEnabled
                        ) { ok ->
                            isSavingPerms = false
                            if (ok) {
                                feedback = AdminFeedbackMessage(
                                    text = if (isAr) "تم تأكيد تحديث صلاحيات المشرف في قاعدة البيانات بنجاح." else "Permissions saved.",
                                    type = AdminFeedbackType.SUCCESS
                                )
                                resetForm()
                            } else {
                                feedback = AdminFeedbackMessage(
                                    text = if (isAr) "فشل حفظ الصلاحيات في Firestore. تحقّق من معرّف المستخدم وصلاحياتك." else "Save failed.",
                                    type = AdminFeedbackType.ERROR
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("admin_save_member_perms_btn")
                )
            }
        }

        // Assigned Admin Members List
        if (members.isNotEmpty()) {
            item {
                Text(
                    if (isAr) "المشرفون المعيّنون (${members.size})" else "Assigned Admins (${members.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = AdminColors.InkPrimary
                )
            }
            items(members, key = { it.id }) { m ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.GoldBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(m.displayName.ifBlank { m.email.ifBlank { m.id } }, fontWeight = FontWeight.ExtraBold)
                                AdminStatusBadge(
                                    text = if (m.enabled) (if (isAr) "مفعّل" else "Active") else (if (isAr) "موقوف" else "Disabled"),
                                    tone = if (m.enabled) AdminBadgeTone.EMERALD else AdminBadgeTone.DANGER
                                )
                            }
                            Text(m.email.ifBlank { m.id }, style = MaterialTheme.typography.labelSmall, color = AdminColors.InkSecondary)
                            Text(
                                text = if ("all" in m.permissions) (if (isAr) "كل الأقسام" else "All sections")
                                else m.permissions.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = AdminColors.EmeraldPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row {
                            IconButton(onClick = {
                                targetUid = m.id; targetEmail = m.email; targetName = m.displayName
                                selectedPerms = m.permissions.toSet(); memberEnabled = m.enabled
                            }) { Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = AdminColors.GoldDark) }
                            IconButton(onClick = { pendingDeleteMember = m }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Revoke", tint = AdminColors.Danger)
                            }
                        }
                    }
                }
            }
        }

        // Registered Users Search / Filter / Sort Table
        item {
            AdminSectionCard {
                AdminToolbarHeader(
                    icon = Icons.Filled.Groups,
                    title = if (isAr) "المستخدمون المسجلون (${users.size})" else "Registered Users (${users.size})",
                    subtitle = if (isAr) "ابحث وصفّ حسب الدور مع تأكيد قبل تغيير الصلاحية" else "Search & filter with role-change confirmation"
                )
                AdminSearchFilterSortBar(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    searchPlaceholder = if (isAr) "ابحث بالاسم أو البريد أو UID..." else "Search users...",
                    filterOptions = listOf(
                        "all" to (if (isAr) "الكل" else "All"),
                        "user" to "user",
                        "editor" to "editor",
                        "moderator" to "moderator",
                        "admin" to "admin"
                    ),
                    selectedFilter = roleFilter,
                    onSelectFilter = { roleFilter = it },
                    sortLabel = if (sortMode == 1) (if (isAr) "الأكثر قراءة" else "Pages ↓") else (if (isAr) "الاسم أ-ي" else "Name"),
                    onCycleSort = { sortMode = if (sortMode == 0) 1 else 0 },
                    searchTag = "admin_users_search"
                )
            }
        }

        if (filteredUsers.isEmpty()) {
            item {
                AdminEmptyStateCard(
                    icon = Icons.Filled.Groups,
                    title = if (isAr) "لا يوجد مستخدمون مطابقون" else "No matching users",
                    subtitle = if (isAr) "عدّل البحث أو أعد التصفية لعرض جميع الحسابات." else "Adjust search/filter."
                )
            }
        } else {
            items(filteredUsers, key = { it.userId }) { u ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(u.displayName.ifBlank { u.email }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold)
                                Text("${u.email} • ${strings.totalPages}: ${u.totalPagesRead}", style = MaterialTheme.typography.labelSmall, color = AdminColors.InkSecondary)
                            }
                            AdminOutlinedActionButton(
                                text = if (isAr) "منح أقسام" else "Assign",
                                onClick = {
                                    val existing = members.firstOrNull { it.id == u.userId }
                                    targetUid = u.userId
                                    targetEmail = u.email
                                    targetName = u.displayName
                                    selectedPerms = existing?.permissions?.toSet() ?: setOf(AdminSection.CITIES.key)
                                    memberEnabled = existing?.enabled ?: true
                                }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("user", "editor", "moderator", "admin").forEach { role ->
                                val selected = u.role == role
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        if (!selected) {
                                            pendingRoleChange = Triple(u.userId, u.displayName.ifBlank { u.email }, role)
                                        }
                                    },
                                    label = { Text(role, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = if (role == "admin") AdminColors.GoldPrimary else AdminColors.EmeraldPrimary,
                                        selectedLabelColor = if (role == "admin") AdminColors.SidebarDeep else Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    pendingRoleChange?.let { (uid, name, newRole) ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = "$name → $newRole",
            title = if (isAr) "تأكيد تغيير دور المستخدم" else "Confirm Role Change",
            message = if (isAr) "هل أنت متأكد من تغيير دور «$name» إلى «$newRole»؟"
            else "Change role of \"$name\" to \"$newRole\"?",
            confirmLabel = if (isAr) "تأكيد التغيير" else "Confirm",
            onConfirm = {
                viewModel.updateUserRoleAdmin(uid, newRole)
                pendingRoleChange = null
                feedback = AdminFeedbackMessage(
                    text = if (isAr) "تم إرسال طلب تحديث الدور إلى قاعدة البيانات." else "Role update sent.",
                    type = AdminFeedbackType.INFO
                )
            },
            onDismiss = { pendingRoleChange = null }
        )
    }

    pendingDeleteMember?.let { m ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = m.displayName.ifBlank { m.email.ifBlank { m.id } },
            title = if (isAr) "إلغاء صلاحيات المشرف" else "Revoke Admin Access",
            confirmLabel = if (isAr) "إلغاء الصلاحيات" else "Revoke",
            onConfirm = {
                viewModel.deleteAdminMember(m.id, m.email)
                pendingDeleteMember = null
            },
            onDismiss = { pendingDeleteMember = null }
        )
    }
}

@Composable
fun AdminAuditLogSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val adminLogsUi by viewModel.adminLogsState.collectAsStateWithLifecycle()
    val adminLogs = (adminLogsUi as? UiState.Success)?.data.orEmpty()
    val latestUndoable by viewModel.latestUndoableLog.collectAsStateWithLifecycle()
    val undoneIds = remember(adminLogs) { AdminUndoHelper.undoneLogIds(adminLogs) }
    var filterSection by remember { mutableStateOf("all") }
    var searchQuery by remember { mutableStateOf("") }
    var confirmUndoLog by remember { mutableStateOf<AdminAuditLogDoc?>(null) }

    val filteredLogs = remember(adminLogs, filterSection, searchQuery) {
        val q = searchQuery.trim().lowercase()
        adminLogs.filter { log ->
            val hitsSection = filterSection == "all" || log.section == filterSection
            val hitsQ = q.isBlank() ||
                log.action.lowercase().contains(q) ||
                log.target.lowercase().contains(q) ||
                log.actorEmail.lowercase().contains(q)
            hitsSection && hitsQ
        }
    }
    val dateFmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(AdminColors.Canvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminSectionCard(goldBorder = true) {
                AdminToolbarHeader(
                    icon = Icons.Filled.History,
                    title = if (isAr) "سجل نشاط المديرين (${adminLogs.size})" else "Admin Activity Log (${adminLogs.size})",
                    subtitle = if (isAr) "سجل غير قابل للحذف أو التلاعب مع دعم التراجع السريع عن التعديل"
                    else "Immutable audit trail with one-tap rollback",
                    trailing = latestUndoable?.let { log ->
                        {
                            AdminActionButton(
                                text = if (isAr) "تراجع" else "Undo",
                                icon = Icons.AutoMirrored.Filled.Undo,
                                isGold = true,
                                onClick = { confirmUndoLog = log },
                                modifier = Modifier.testTag("admin_undo_latest_btn")
                            )
                        }
                    }
                )
            }
        }

        item {
            AdminSectionCard {
                AdminSearchFilterSortBar(
                    searchQuery = searchQuery,
                    onSearchChange = { searchQuery = it },
                    searchPlaceholder = if (isAr) "ابحث في العمليات أو البريد أو الهدف..." else "Search audit logs...",
                    filterOptions = listOf("all" to (if (isAr) "الكل" else "All")) +
                        AdminSection.entries.filter { it.key != "audit" }.map { it.key to AdminHubCategories.displayTitle(it, isAr) },
                    selectedFilter = filterSection,
                    onSelectFilter = { filterSection = it },
                    searchTag = "admin_audit_search"
                )
            }
        }

        if (filteredLogs.isEmpty()) {
            item {
                AdminEmptyStateCard(
                    icon = Icons.Filled.History,
                    title = if (isAr) "لا توجد سجلات مطابقة" else "No matching records",
                    subtitle = if (isAr) "جرّب تغيير البحث أو تصفية القسم." else "Adjust search or section filter."
                )
            }
        } else {
            items(filteredLogs, key = { it.id }) { log ->
                val wasUndone = log.id in undoneIds
                val canOfferUndo = log.canUndo && !wasUndone && log.action != "undo_change" &&
                    log.targetCollection in AdminUndoHelper.VALID_COLLECTIONS && log.previousSnapshotJson.isNotBlank()
                val timeStr = log.createdAt?.toDate()?.let { dateFmt.format(Date(it.time)) }.orEmpty()

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AdminColors.SurfaceCard,
                    border = BorderStroke(1.dp, AdminColors.BorderHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (wasUndone) AdminColors.DangerSoft else AdminColors.EmeraldSoft),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (wasUndone) Icons.AutoMirrored.Filled.Undo else Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = if (wasUndone) AdminColors.Danger else AdminColors.EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(log.action, fontWeight = FontWeight.ExtraBold, color = AdminColors.InkPrimary)
                                    if (log.section.isNotBlank()) {
                                        AdminStatusBadge(text = log.section, tone = AdminBadgeTone.GOLD)
                                    }
                                    if (wasUndone) {
                                        AdminStatusBadge(text = if (isAr) "تم التراجع" else "Undone", tone = AdminBadgeTone.DANGER)
                                    }
                                }
                                Text("${if (isAr) "الهدف" else "Target"}: ${log.target}", style = MaterialTheme.typography.bodySmall, color = AdminColors.InkPrimary)
                                Text(
                                    "${log.actorEmail.ifBlank { log.actorUid }}${if (timeStr.isNotBlank()) " • $timeStr" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AdminColors.InkMuted
                                )
                            }
                        }
                        if (canOfferUndo) {
                            AdminOutlinedActionButton(
                                text = if (isAr) "تراجع" else "Undo",
                                icon = Icons.AutoMirrored.Filled.Undo,
                                onClick = { confirmUndoLog = log }
                            )
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    confirmUndoLog?.let { log ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = "${log.action} (${log.target})",
            title = if (isAr) "تأكيد التراجع عن التعديل" else "Confirm Rollback",
            message = if (isAr) "هل تريد استعادة الحالة السابقة للعملية:\n${log.action}\nالهدف: ${log.target}؟"
            else "Restore previous snapshot for:\n${log.action} (${log.target})?",
            confirmLabel = if (isAr) "تأكيد التراجع" else "Rollback",
            onConfirm = {
                viewModel.undoAdminChange(log)
                confirmUndoLog = null
            },
            onDismiss = { confirmUndoLog = null }
        )
    }
}
