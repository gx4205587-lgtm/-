package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.example.model.UserReportStatus
import com.example.model.UserReportType

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UserReportsScreen(
    viewModel: MainViewModel,
    initialTargetRef: String = "",
    onRequestSignIn: () -> Unit,
    onBack: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val myReports by viewModel.encyclopedia.myReports.collectAsStateWithLifecycle()
    val localReports by viewModel.encyclopedia.localReports.collectAsStateWithLifecycle()

    var selectedType by remember { mutableStateOf(if (initialTargetRef.isNotBlank()) UserReportType.CONTENT_ERROR else UserReportType.SUGGESTION) }
    var targetRef by remember(initialTargetRef) { mutableStateOf(initialTargetRef) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isAr) "البلاغات والاقتراحات" else "Reports & Feedback", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reports_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeBtn)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Feedback, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isAr) "أرسل بلاغ تصحيح أو اقتراح تطوير" else "Submit Correction or Feedback",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            UserReportType.entries.forEach { t ->
                                FilterChip(
                                    selected = selectedType == t,
                                    onClick = { selectedType = t },
                                    label = { Text(if (isAr) t.labelAr else t.labelEn) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = targetRef,
                            onValueChange = { targetRef = it },
                            label = { Text(if (isAr) "المرجع (اختياري: سورة/آية/حديث)" else "Reference (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("report_ref_input")
                        )
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text(if (isAr) "عنوان البلاغ أو الاقتراح" else "Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("report_title_input")
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text(if (isAr) "التفاصيل" else "Details") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth().testTag("report_desc_input")
                        )
                        Button(
                            onClick = {
                                val t = title.trim()
                                val d = description.trim()
                                if (t.length < 3 || d.length < 5) {
                                    viewModel.showToast(if (isAr) "يرجى كتابة عنوان وتفاصيل واضحة" else "Please enter title & description")
                                    return@Button
                                }
                                isSubmitting = true
                                viewModel.encyclopedia.submitReport(
                                    type = selectedType,
                                    targetRef = targetRef.trim(),
                                    title = t,
                                    description = d,
                                    reporterName = viewModel.currentProfile().displayName.ifBlank { if (isAr) "مستخدم" else "User" }
                                ) { res ->
                                    isSubmitting = false
                                    res.onSuccess {
                                        title = ""
                                        description = ""
                                        targetRef = ""
                                        viewModel.showToast(
                                            if (viewModel.isGuest) {
                                                if (isAr) "تم حفظ المسودة محلياً — سجّل الدخول لإرسالها للمراجعة"
                                                else "Draft saved locally — sign in to sync"
                                            } else {
                                                if (isAr) "تم إرسال البلاغ بنجاح" else "Report submitted"
                                            }
                                        )
                                    }.onFailure { err ->
                                        viewModel.showToast(err.localizedMessage ?: "Failed")
                                    }
                                }
                            },
                            enabled = !isSubmitting,
                            modifier = Modifier.fillMaxWidth().testTag("report_submit_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isAr) "إرسال" else "Submit")
                        }
                    }
                }
            }

            if (viewModel.isGuest) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.CloudOff, null)
                                Text(
                                    text = if (isAr) "في وضع الزائر تُحفظ البلاغات كمسودات محلية" else "Guest Mode saves reports locally",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            OutlinedButton(onClick = onRequestSignIn, modifier = Modifier.fillMaxWidth()) {
                                Text(strings.signInWithGoogle)
                            }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = if (isAr) "بلاغاتي المرسلة (${myReports.size})" else "My Submitted Reports (${myReports.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(myReports, key = { it.id }) { r ->
                    val statusEnum = UserReportStatus.fromKey(r.status)
                    val typeEnum = UserReportType.fromKey(r.type)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(if (isAr) typeEnum.labelAr else typeEnum.labelEn, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                    Text(
                                        text = if (isAr) statusEnum.labelAr else statusEnum.labelEn,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(r.title, fontWeight = FontWeight.Bold)
                            if (r.targetRef.isNotBlank()) {
                                Text(r.targetRef, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                            }
                            Text(r.description, style = MaterialTheme.typography.bodySmall)
                            if (r.adminNote.isNotBlank()) {
                                Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = (if (isAr) "رد الإدارة: " else "Admin Reply: ") + r.adminNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (localReports.isNotEmpty()) {
                item {
                    Text(
                        text = if (isAr) "المحفوظة محلياً على الجهاز (${localReports.size})" else "Saved Locally (${localReports.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(localReports, key = { it.id }) { draft ->
                    val typeEnum = UserReportType.fromKey(draft.type)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${if (isAr) typeEnum.labelAr else typeEnum.labelEn} • ${draft.title}", fontWeight = FontWeight.SemiBold)
                            Text(draft.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
