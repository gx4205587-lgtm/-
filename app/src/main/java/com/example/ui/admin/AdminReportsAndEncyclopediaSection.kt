package com.example.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.EncyclopediaBookDoc
import com.example.model.GroupKhatmahDoc
import com.example.model.UserReportDoc
import com.example.model.UserReportStatus
import com.example.model.UserReportType
import com.example.ui.MainViewModel
import com.example.ui.appStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminEncyclopediaSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val books by viewModel.encyclopedia.allBooksAdmin.collectAsStateWithLifecycle()
    val groupKhatmahs by viewModel.encyclopedia.allGroupKhatmahsAdmin.collectAsStateWithLifecycle()

    var editingBook by remember { mutableStateOf<EncyclopediaBookDoc?>(null) }
    var showBookDialog by remember { mutableStateOf(false) }
    var confirmDeleteGroup by remember { mutableStateOf<GroupKhatmahDoc?>(null) }

    var pendingDeleteBook by remember { mutableStateOf<EncyclopediaBookDoc?>(null) }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.LibraryBooks, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                if (isAr) "إدارة كتب الموسوعة الإسلامية" else "Islamic Encyclopedia Books",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = {
                                editingBook = EncyclopediaBookDoc(
                                    licenseInfo = "Public Domain — Waqf / Open Classical Text",
                                    licenseVerified = true,
                                    published = true
                                )
                                showBookDialog = true
                            },
                            modifier = Modifier.testTag("admin_add_book_btn")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isAr) "إضافة كتاب" else "Add Book")
                        }
                    }
                    Text(
                        if (isAr) "يتطلب نشر أي كتاب توثيق مصدره وحالة الترخيص (ملك عام / وقف علمي)."
                        else "Publishing any book requires source attribution and verified license info.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (books.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isAr) "لا توجد كتب سحابية مضافة بعد. الكتب الموثوقة المدمجة تعمل دون إنترنت تلقائياً."
                        else "No cloud books published yet. Built-in verified books work offline.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(books, key = { it.id }) { book ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("admin_book_${book.id}")
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(book.titleAr.ifBlank { book.titleEn }, fontWeight = FontWeight.Bold)
                                Text(
                                    "${book.authorAr.ifBlank { book.authorEn }} • ${book.categoryAr}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = {
                                        editingBook = book
                                        showBookDialog = true
                                    },
                                    modifier = Modifier.testTag("admin_edit_book_${book.id}")
                                ) {
                                    Icon(Icons.Filled.Edit, contentDescription = if (isAr) "تعديل الكتاب" else "Edit Book")
                                }
                                IconButton(
                                    onClick = { pendingDeleteBook = book },
                                    modifier = Modifier.testTag("admin_delete_book_${book.id}")
                                ) {
                                    Icon(
                                        Icons.Filled.Delete,
                                        contentDescription = if (isAr) "حذف الكتاب" else "Delete Book",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (book.published) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    if (book.published) (if (isAr) "منشور" else "Published")
                                    else (if (isAr) "مسودة" else "Draft"),
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Filled.Verified, contentDescription = null, modifier = Modifier.size(12.dp))
                                    Text(book.licenseInfo, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Filled.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    if (isAr) "إدارة الختمات الجماعية (${groupKhatmahs.size})"
                    else "Group Khatmah Moderation (${groupKhatmahs.size})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (groupKhatmahs.isEmpty()) {
            item {
                Text(
                    if (isAr) "لا توجد ختمات جماعية نشطة حالياً." else "No group Khatmahs created yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(groupKhatmahs, key = { it.id }) { gk ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().testTag("admin_gk_${gk.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(gk.title, fontWeight = FontWeight.Bold)
                            Text(
                                if (isAr) "الرمز: ${gk.inviteCode} • الأعضاء: ${gk.memberUids.size} • المنجز: ${gk.completedJuzCount}/30"
                                else "Code: ${gk.inviteCode} • Members: ${gk.memberUids.size} • Done: ${gk.completedJuzCount}/30",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { confirmDeleteGroup = gk },
                            modifier = Modifier.testTag("admin_delete_gk_${gk.id}")
                        ) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = if (isAr) "حذف الختمة" else "Delete Group",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDeleteBook?.let { book ->
        AdminConfirmDeleteDialog(
            isArabic = isAr,
            itemLabel = book.titleAr.ifBlank { book.titleEn },
            onConfirm = {
                viewModel.encyclopedia.deleteBookAdmin(book.id) { res ->
                    res.onSuccess {
                        viewModel.showToast(if (isAr) "تم حذف الكتاب" else "Book deleted")
                    }.onFailure {
                        viewModel.showToast(com.example.data.firestoreUserErrorMessage(it, isAr))
                    }
                }
                pendingDeleteBook = null
            },
            onDismiss = { pendingDeleteBook = null }
        )
    }

    if (showBookDialog && editingBook != null) {
        val initial = editingBook!!
        var titleAr by remember(initial.id) { mutableStateOf(initial.titleAr) }
        var titleEn by remember(initial.id) { mutableStateOf(initial.titleEn) }
        var authorAr by remember(initial.id) { mutableStateOf(initial.authorAr) }
        var authorEn by remember(initial.id) { mutableStateOf(initial.authorEn) }
        var categoryAr by remember(initial.id) { mutableStateOf(initial.categoryAr.ifBlank { "العقيدة والفقه" }) }
        var descriptionAr by remember(initial.id) { mutableStateOf(initial.descriptionAr) }
        var licenseInfo by remember(initial.id) { mutableStateOf(initial.licenseInfo) }
        var sourceUrl by remember(initial.id) { mutableStateOf(initial.sourceUrl) }
        var licenseVerified by remember(initial.id) { mutableStateOf(initial.licenseVerified) }
        var published by remember(initial.id) { mutableStateOf(initial.published) }

        AlertDialog(
            onDismissRequest = { showBookDialog = false },
            title = {
                Text(
                    if (initial.id.isBlank()) (if (isAr) "إضافة كتاب موثق" else "Add Verified Book")
                    else (if (isAr) "تعديل بيانات الكتاب" else "Edit Book")
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = titleAr,
                        onValueChange = { titleAr = it },
                        label = { Text(if (isAr) "عنوان الكتاب (عربي)*" else "Book Title (Arabic)*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = titleEn,
                        onValueChange = { titleEn = it },
                        label = { Text(if (isAr) "العنوان (إنجليزي)" else "Book Title (English)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = authorAr,
                        onValueChange = { authorAr = it },
                        label = { Text(if (isAr) "المؤلف*" else "Author*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = categoryAr,
                        onValueChange = { categoryAr = it },
                        label = { Text(if (isAr) "التصنيف" else "Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = licenseInfo,
                        onValueChange = { licenseInfo = it },
                        label = { Text(if (isAr) "الترخيص وحقوق النشر*" else "License / Attribution*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = descriptionAr,
                        onValueChange = { descriptionAr = it },
                        label = { Text(if (isAr) "وصف ومحتوى تمهيدي" else "Description") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = sourceUrl,
                        onValueChange = { sourceUrl = it },
                        label = { Text(if (isAr) "رابط المصدر الموثوق" else "Verified Source URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isAr) "الترخيص موثق" else "License Verified")
                        Switch(checked = licenseVerified, onCheckedChange = { licenseVerified = it })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isAr) "نشر للمستخدمين" else "Published")
                        Switch(checked = published, onCheckedChange = { published = it })
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = titleAr.isNotBlank() && authorAr.isNotBlank() && licenseInfo.isNotBlank(),
                    onClick = {
                        viewModel.encyclopedia.saveBookAdmin(
                            initial.copy(
                                titleAr = titleAr.trim(),
                                titleEn = titleEn.trim(),
                                authorAr = authorAr.trim(),
                                authorEn = authorEn.trim(),
                                categoryAr = categoryAr.trim(),
                                descriptionAr = descriptionAr.trim(),
                                licenseInfo = licenseInfo.trim(),
                                sourceUrl = sourceUrl.trim(),
                                licenseVerified = licenseVerified,
                                published = published
                            )
                        ) { res ->
                            res.onSuccess {
                                showBookDialog = false
                                viewModel.showToast(if (isAr) "تم حفظ الكتاب بنجاح" else "Book saved")
                            }.onFailure {
                                viewModel.showToast(it.localizedMessage ?: "Failed")
                            }
                        }
                    },
                    modifier = Modifier.testTag("admin_save_book_btn")
                ) {
                    Text(if (isAr) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showBookDialog = false }) {
                    Text(strings.closeBtn)
                }
            }
        )
    }

    confirmDeleteGroup?.let { gk ->
        AlertDialog(
            onDismissRequest = { confirmDeleteGroup = null },
            title = { Text(if (isAr) "حذف الختمة الجماعية" else "Delete Group Khatmah") },
            text = {
                Text(
                    if (isAr) "هل تريد حذف \"${gk.title}\"؟ لا يمكن التراجع عن ذلك."
                    else "Delete \"${gk.title}\"? This cannot be undone."
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.encyclopedia.deleteGroupKhatmah(gk.id) { res ->
                            res.onSuccess {
                                viewModel.showToast(if (isAr) "تم حذف الختمة" else "Group deleted")
                            }.onFailure {
                                viewModel.showToast(it.localizedMessage ?: "Failed")
                            }
                        }
                        confirmDeleteGroup = null
                    }
                ) {
                    Text(if (isAr) "حذف" else "Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteGroup = null }) {
                    Text(strings.closeBtn)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdminReportsSection(viewModel: MainViewModel) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val reports by viewModel.encyclopedia.allReportsAdmin.collectAsStateWithLifecycle()
    var filterStatus by remember { mutableStateOf("all") }
    var selectedReport by remember { mutableStateOf<UserReportDoc?>(null) }

    val filtered = remember(reports, filterStatus) {
        if (filterStatus == "all") reports else reports.filter { it.status == filterStatus }
    }
    val dateFormat = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Feedback, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            if (isAr) "بلاغات الأخطاء واقتراحات المستخدمين (${reports.size})"
                            else "User Reports & Suggestions (${reports.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = filterStatus == "all",
                            onClick = { filterStatus = "all" },
                            label = { Text(if (isAr) "الكل (${reports.size})" else "All (${reports.size})") }
                        )
                        UserReportStatus.entries.forEach { st ->
                            val count = reports.count { it.status == st.key }
                            FilterChip(
                                selected = filterStatus == st.key,
                                onClick = { filterStatus = st.key },
                                label = { Text("${if (isAr) st.labelAr else st.labelEn} ($count)") }
                            )
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isAr) "لا توجد بلاغات مطابقة للفلتر الحالي." else "No reports matching current filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id }) { rep ->
                val typeEnum = UserReportType.fromKey(rep.type)
                val statusEnum = UserReportStatus.fromKey(rep.status)
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth().testTag("admin_report_${rep.id}")
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                rep.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when (statusEnum) {
                                    UserReportStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer
                                    UserReportStatus.IN_REVIEW -> MaterialTheme.colorScheme.secondaryContainer
                                    UserReportStatus.RESOLVED -> MaterialTheme.colorScheme.primaryContainer
                                    UserReportStatus.DISMISSED -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            ) {
                                Text(
                                    if (isAr) statusEnum.labelAr else statusEnum.labelEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Text(
                            "${if (isAr) typeEnum.labelAr else typeEnum.labelEn} • ${rep.reporterName.ifBlank { rep.userId.take(8) }}" +
                                (rep.createdAt?.toDate()?.let { " • ${dateFormat.format(it)}" } ?: ""),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (rep.targetRef.isNotBlank()) {
                            Text(
                                if (isAr) "المرجع: ${rep.targetRef}" else "Ref: ${rep.targetRef}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(rep.description, style = MaterialTheme.typography.bodySmall)
                        if (rep.adminNote.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    if (isAr) "رد الإدارة: ${rep.adminNote}" else "Admin Note: ${rep.adminNote}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(
                                onClick = { selectedReport = rep },
                                modifier = Modifier.testTag("admin_triage_report_${rep.id}")
                            ) {
                                Text(if (isAr) "مراجعة وتحديث الحالة" else "Review & Update Status")
                            }
                        }
                    }
                }
            }
        }
    }

    selectedReport?.let { rep ->
        var chosenStatus by remember(rep.id) { mutableStateOf(UserReportStatus.fromKey(rep.status)) }
        var note by remember(rep.id) { mutableStateOf(rep.adminNote) }

        AlertDialog(
            onDismissRequest = { selectedReport = null },
            title = { Text(if (isAr) "معالجة البلاغ" else "Triage Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(rep.title, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        UserReportStatus.entries.forEach { st ->
                            FilterChip(
                                selected = chosenStatus == st,
                                onClick = { chosenStatus = st },
                                label = { Text(if (isAr) st.labelAr else st.labelEn) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text(if (isAr) "ملاحظة / رد للمستخدم" else "Reply / Admin Note") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.encyclopedia.triageReportAdmin(rep.id, chosenStatus, note.trim()) { res ->
                            res.onSuccess {
                                viewModel.showToast(if (isAr) "تم تحديث حالة البلاغ" else "Report updated")
                            }.onFailure {
                                viewModel.showToast(it.localizedMessage ?: "Failed")
                            }
                        }
                        selectedReport = null
                    },
                    modifier = Modifier.testTag("admin_save_report_triage_btn")
                ) {
                    Text(if (isAr) "حفظ" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedReport = null }) {
                    Text(strings.closeBtn)
                }
            }
        )
    }
}
