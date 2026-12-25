package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.RestoreSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BackupRestoreScreen(
    viewModel: MainViewModel,
    onRequestSignIn: () -> Unit,
    onBack: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()
    val bookmarksUi by viewModel.bookmarksState.collectAsStateWithLifecycle()
    val bookmarks = (bookmarksUi as? UiState.Success)?.data.orEmpty()
    val hadithBm by viewModel.encyclopedia.hadithBookmarks.collectAsStateWithLifecycle()
    val azkarFav by viewModel.encyclopedia.azkarFavorites.collectAsStateWithLifecycle()
    val libBm by viewModel.encyclopedia.libraryBookmarks.collectAsStateWithLifecycle()
    val zakatRecords by viewModel.encyclopedia.zakatRecords.collectAsStateWithLifecycle()
    val hifzItems by viewModel.hifzItemsFlow.collectAsStateWithLifecycle()
    val cloudBackups by viewModel.encyclopedia.cloudBackups.collectAsStateWithLifecycle()

    var isBusy by remember { mutableStateOf(false) }
    var restoreSummaryDialog by remember { mutableStateOf<RestoreSummary?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isBusy = true
        scope.launch {
            val built = viewModel.encyclopedia.buildBackupJson(profile, bookmarks)
            if (built == null) {
                isBusy = false
                viewModel.showToast(if (isAr) "تعذّر تجهيز النسخة" else "Failed to prepare backup")
                return@launch
            }
            val writeRes = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(built.second.toByteArray(Charsets.UTF_8))
                        os.flush()
                    } ?: error("Cannot open output stream")
                }
            }
            isBusy = false
            writeRes.onSuccess {
                viewModel.showToast(
                    if (isAr) "تم تصدير النسخة الاحتياطية (${built.first.totalItemsCount} عنصر)"
                    else "Backup exported (${built.first.totalItemsCount} items)"
                )
            }.onFailure { err ->
                viewModel.showToast(err.localizedMessage ?: "Export failed")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        isBusy = true
        scope.launch {
            val rawJson = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: error("Cannot read file")
                }
            }
            rawJson.onFailure { err ->
                isBusy = false
                viewModel.showToast(err.localizedMessage ?: "Cannot read backup file")
            }.onSuccess { text ->
                viewModel.restoreBackupNonDestructive(text) { res ->
                    isBusy = false
                    res.onSuccess { summary ->
                        restoreSummaryDialog = summary
                    }.onFailure { err ->
                        viewModel.showToast(err.localizedMessage ?: if (isAr) "ملف النسخة غير صالح" else "Invalid backup file")
                    }
                }
            }
        }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isAr) "النسخ الاحتياطي والاستعادة" else "Backup & Restore", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("backup_back_btn")) {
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
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = if (isAr) "استعادة آمنة وغير هدّامة" else "Safe Non-Destructive Merge",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (isAr) {
                                "عند استعادة أي نسخة احتياطية يتم دمج المفضلات والختمة وسجل الحفظ والزكاة دون حذف أي بيانات حالية على جهازك."
                            } else {
                                "Restoring merges missing bookmarks, Khatmah Juz progress, Hifz items, and Zakat logs without deleting current records."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            BackupCountPill(if (isAr) "${bookmarks.size} آية" else "${bookmarks.size} Ayahs")
                            BackupCountPill(if (isAr) "${hadithBm.size} حديث" else "${hadithBm.size} Hadiths")
                            BackupCountPill(if (isAr) "${azkarFav.size} ذكر" else "${azkarFav.size} Azkar")
                            BackupCountPill(if (isAr) "${libBm.size} مكتبة" else "${libBm.size} Library")
                            BackupCountPill(if (isAr) "${hifzItems.size} حفظ" else "${hifzItems.size} Hifz")
                            BackupCountPill(if (isAr) "${zakatRecords.size} زكاة" else "${zakatRecords.size} Zakat")
                            BackupCountPill(if (isAr) "${profile.khatmahCompletedJuz.size}/30 جزء" else "${profile.khatmahCompletedJuz.size}/30 Juz")
                        }
                    }
                }
            }

            if (isBusy) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(if (isAr) "جاري المعالجة..." else "Processing...")
                    }
                }
            }

            // Offline JSON File Export & Import
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isAr) "ملف JSON محلي (يعمل دون إنترنت)" else "Offline JSON Backup File",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAr) "احفظ نسخة احتياطية كاملة في ملف JSON على جهازك أو استعدها في أي وقت دون الحاجة لأي صلاحيات إضافية."
                            else "Export your complete data to a portable JSON file or import an existing backup anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                                    exportLauncher.launch("noor_al_hijrain_backup_$stamp.json")
                                },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).testTag("backup_export_json_btn")
                            ) {
                                Icon(Icons.Filled.Download, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "تصدير ملف" else "Export JSON")
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).testTag("backup_import_json_btn")
                            ) {
                                Icon(Icons.Filled.UploadFile, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "استعادة ملف" else "Import JSON")
                            }
                        }
                    }
                }
            }

            // Cloud Backups
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isAr) "النسخ الاحتياطي السحابي المشفّر لحسابك" else "Cloud Account Backup",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (viewModel.isGuest) {
                            Text(
                                text = if (isAr) "سجّل الدخول بحساب Google لمزامنة نسخك الاحتياطية على السحابة عبر أجهزتك."
                                else "Sign in with Google to store and restore cloud backups across your devices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = onRequestSignIn, modifier = Modifier.fillMaxWidth().testTag("backup_signin_btn")) {
                                Text(strings.signInWithGoogle)
                            }
                        } else {
                            Button(
                                onClick = {
                                    isBusy = true
                                    viewModel.encyclopedia.uploadCloudBackup(profile, bookmarks) { res ->
                                        isBusy = false
                                        res.onSuccess {
                                            viewModel.showToast(if (isAr) "تم رفع النسخة السحابية بنجاح" else "Cloud backup uploaded")
                                        }.onFailure { err ->
                                            viewModel.showToast(err.localizedMessage ?: "Upload failed")
                                        }
                                    }
                                },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth().testTag("backup_cloud_upload_btn")
                            ) {
                                Icon(Icons.Filled.CloudUpload, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (isAr) "إنشاء نسخة سحابية الآن" else "Create Cloud Backup Now")
                            }
                        }
                    }
                }
            }

            if (!viewModel.isGuest) {
                item {
                    Text(
                        text = if (isAr) "النسخ السحابية المحفوظة (${cloudBackups.size})" else "Saved Cloud Backups (${cloudBackups.size})",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (cloudBackups.isEmpty()) {
                    item {
                        Text(
                            text = if (isAr) "لا توجد نسخ سحابية مرفوعة بعد." else "No cloud backups saved yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(cloudBackups, key = { it.id }) { doc ->
                        val dateStr = doc.createdAt?.toDate()?.let {
                            SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(it)
                        } ?: "—"
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Filled.CloudDone, null, tint = MaterialTheme.colorScheme.primary)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(doc.summary.ifBlank { "${doc.itemsCount} items" }, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                                    Text(dateStr, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = {
                                        isBusy = true
                                        viewModel.restoreBackupNonDestructive(doc.payloadJson) { res ->
                                            isBusy = false
                                            res.onSuccess { restoreSummaryDialog = it }
                                                .onFailure { viewModel.showToast(it.localizedMessage ?: "Restore error") }
                                        }
                                    },
                                    modifier = Modifier.testTag("restore_cloud_${doc.id}")
                                ) {
                                    Icon(Icons.Filled.Restore, contentDescription = if (isAr) "استعادة" else "Restore", tint = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = { viewModel.encyclopedia.deleteCloudBackup(doc.id) },
                                    modifier = Modifier.testTag("delete_cloud_${doc.id}")
                                ) {
                                    Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف" else "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    restoreSummaryDialog?.let { sum ->
        AlertDialog(
            onDismissRequest = { restoreSummaryDialog = null },
            title = { Text(if (isAr) "تمت الاستعادة بنجاح" else "Restore Completed", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(if (isAr) "تم الدمج بأمان دون حذف أي بيانات قائمة:" else "Merged safely without overwriting existing data:")
                    Text("• ${if (isAr) "آيات مضافة" else "Added ayahs"}: ${sum.addedAyahBookmarks}")
                    Text("• ${if (isAr) "أحاديث مضافة" else "Added hadiths"}: ${sum.addedHadithBookmarks}")
                    Text("• ${if (isAr) "أذكار مفضلة" else "Added azkar"}: ${sum.addedAzkarFavorites}")
                    Text("• ${if (isAr) "إشارات مكتبة" else "Added library"}: ${sum.addedLibraryBookmarks}")
                    Text("• ${if (isAr) "عناصر حفظ مدمجة" else "Merged Hifz"}: ${sum.addedHifzItems}")
                    Text("• ${if (isAr) "سجلات زكاة مدمجة" else "Merged Zakat"}: ${sum.addedZakatRecords}")
                    Text("• ${if (isAr) "أجزاء الختمة الكلية" else "Total Khatmah Juz"}: ${sum.mergedKhatmahJuzCount}/30")
                }
            },
            confirmButton = {
                Button(onClick = { restoreSummaryDialog = null }) { Text(strings.closeBtn) }
            }
        )
    }
}

@Composable
private fun BackupCountPill(text: String) {
    Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surface) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
