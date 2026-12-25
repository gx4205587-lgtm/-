package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.GroupKhatmahDoc
import com.example.model.toArabicDigits
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun KhatmahHubScreen(
    viewModel: MainViewModel,
    onOpenJuzInMushaf: (Int) -> Unit,
    onRequestSignIn: () -> Unit,
    onBack: () -> Unit
) {
    val strings = appStrings()
    val isAr = strings.isArabic
    val context = LocalContext.current
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: viewModel.currentProfile()
    val myGroups by viewModel.encyclopedia.myGroupKhatmahs.collectAsStateWithLifecycle()

    var activeTab by remember { mutableIntStateOf(0) }
    var customDaysInput by remember(profile.khatmahTargetDays) { mutableStateOf(profile.khatmahTargetDays.toString()) }
    var showCreateGroupDialog by remember { mutableStateOf(false) }
    var inviteCodeInput by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<GroupKhatmahDoc?>(null) }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            if (isAr) "ختمات القرآن الفردية والجماعية" else "Personal & Group Khatmahs",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isAr) "خطة مخصصة • متابعة الأجزاء • ختمة جماعية برمز دعوة"
                            else "Custom Schedule • 30-Juz Progress • Collaborative Groups",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("khatmah_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.closeBtn)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            PrimaryTabRow(selectedTabIndex = activeTab) {
                Tab(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    icon = { Icon(Icons.Filled.Person, null, modifier = Modifier.size(18.dp)) },
                    text = { Text(if (isAr) "ختمتي الفردية" else "Personal Khatmah", maxLines = 1) },
                    modifier = Modifier.testTag("khatmah_tab_personal")
                )
                Tab(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    icon = { Icon(Icons.Filled.Groups, null, modifier = Modifier.size(18.dp)) },
                    text = { Text(if (isAr) "الختمة الجماعية" else "Group Khatmah", maxLines = 1) },
                    modifier = Modifier.testTag("khatmah_tab_group")
                )
            }

            if (activeTab == 0) {
                val completedJuz = profile.khatmahCompletedJuz.toSet()
                val targetDays = profile.khatmahTargetDays.toInt().coerceIn(1, 365)
                val remainingJuz = (30 - completedJuz.size).coerceAtLeast(0)
                val pagesPerDay = ceil((604.0 / targetDays)).toInt().coerceAtLeast(1)
                val progress = (completedJuz.size / 30f).coerceIn(0f, 1f)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (isAr) "الإنجاز: ${completedJuz.size.toArabicDigits()} من ٣٠ جزءاً"
                                    else "Progress: ${completedJuz.size} / 30 Juz",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (isAr) "$pagesPerDay صفحة/يوم" else "$pagesPerDay pages/day",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                if (isAr) "المدة المستهدفة: $targetDays يوماً • المتبقي: $remainingJuz أجزاء"
                                else "Target: $targetDays days • Remaining: $remainingJuz Juz",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(7, 15, 30, 60, 90).forEach { days ->
                            FilterChip(
                                selected = targetDays == days,
                                onClick = {
                                    customDaysInput = days.toString()
                                    viewModel.updateKhatmahTarget(days)
                                },
                                label = { Text(if (isAr) "$days يوم" else "$days d") },
                                modifier = Modifier.testTag("khatmah_days_$days")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = customDaysInput,
                            onValueChange = { txt -> customDaysInput = txt.filter { it.isDigit() }.take(3) },
                            label = { Text(if (isAr) "مدة مخصصة بالأيام (1-365)" else "Custom Days (1-365)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("khatmah_custom_days_input")
                        )
                        Button(
                            onClick = {
                                val parsed = customDaysInput.toIntOrNull()?.coerceIn(1, 365) ?: 30
                                customDaysInput = parsed.toString()
                                viewModel.updateKhatmahTarget(parsed)
                                viewModel.showToast(if (isAr) "تم تحديث مدة الختمة: $parsed يوم" else "Target set to $parsed days")
                            },
                            modifier = Modifier.testTag("khatmah_save_days_btn")
                        ) {
                            Text(if (isAr) "حفظ" else "Set")
                        }
                    }

                    Text(
                        if (isAr) "اضغط على رقم الجزء لتمييزه منجزاً، أو افتحه مباشرة في المصحف:"
                        else "Tap a Juz to mark completed, or jump directly in Mushaf:",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    val nextUnfinished = (1..30).firstOrNull { it.toLong() !in completedJuz } ?: 1
                    OutlinedButton(
                        onClick = { onOpenJuzInMushaf(nextUnfinished) },
                        modifier = Modifier.fillMaxWidth().testTag("khatmah_open_next_juz_btn")
                    ) {
                        Text(
                            if (isAr) "متابعة الجزء التالي (الجزء ${nextUnfinished.toArabicDigits()}) في المصحف"
                            else "Open Next Unfinished Juz (#$nextUnfinished) in Mushaf"
                        )
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items((1..30).toList()) { juz ->
                            val done = juz.toLong() in completedJuz
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (done) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerLow
                                    )
                                    .border(
                                        1.dp,
                                        if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { viewModel.toggleKhatmahJuz(juz) }
                                    .testTag("khatmah_personal_juz_$juz")
                            ) {
                                Text(
                                    text = if (isAr) juz.toArabicDigits() else juz.toString(),
                                    fontWeight = FontWeight.Bold,
                                    color = if (done) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                // Collaborative Group Khatmah
                LazyColumn(
                    contentPadding = PaddingValues(16.dp, 12.dp, 16.dp, 100.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (viewModel.isGuest) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        if (isAr) "سجّل الدخول بحساب Google للمشاركة في الختمات الجماعية"
                                        else "Sign in with Google for Collaborative Group Khatmahs",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        if (isAr) "تتيح الختمة الجماعية إنشاء مجموعة، ومشاركة رمز الدعوة، وحجز الأجزاء ومتابعة الإنجاز مع العائلة والأصدقاء عبر السحابة."
                                        else "Create groups, share invite codes, and claim/complete Juz with family & friends in real time.",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Button(
                                        onClick = onRequestSignIn,
                                        modifier = Modifier.testTag("khatmah_group_signin_btn")
                                    ) {
                                        Text(if (isAr) "تسجيل الدخول عبر Google" else "Sign in with Google")
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            if (isAr) "مجموعات الختمة (${myGroups.size})" else "My Groups (${myGroups.size})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Button(
                                            onClick = { showCreateGroupDialog = true },
                                            modifier = Modifier.testTag("khatmah_create_group_btn")
                                        ) {
                                            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (isAr) "إنشاء ختمة" else "New Group")
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = inviteCodeInput,
                                            onValueChange = { inviteCodeInput = it.uppercase().take(10) },
                                            label = { Text(if (isAr) "رمز الدعوة للانضمام" else "Invite Code") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f).testTag("khatmah_invite_input")
                                        )
                                        OutlinedButton(
                                            enabled = inviteCodeInput.trim().length >= 4,
                                            onClick = {
                                                viewModel.encyclopedia.joinGroupKhatmah(inviteCodeInput) { res ->
                                                    res.onSuccess { joined ->
                                                        inviteCodeInput = ""
                                                        selectedGroup = joined
                                                        viewModel.showToast(if (isAr) "تم الانضمام إلى ${joined.title}" else "Joined ${joined.title}")
                                                    }.onFailure { err ->
                                                        viewModel.showToast(err.localizedMessage ?: "Not found")
                                                    }
                                                }
                                            },
                                            modifier = Modifier.testTag("khatmah_join_btn")
                                        ) {
                                            Text(if (isAr) "انضمام" else "Join")
                                        }
                                    }
                                }
                            }
                        }

                        if (myGroups.isEmpty()) {
                            item {
                                Text(
                                    if (isAr) "لم تنضم إلى أي ختمة جماعية بعد. أنشئ ختمة وشارك رمزها مع عائلتك."
                                    else "No group Khatmahs yet. Create one or enter an invite code.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            items(myGroups, key = { it.id }) { gk ->
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
                                        .clickable { selectedGroup = gk }
                                        .testTag("group_khatmah_card_${gk.id}")
                                ) {
                                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(gk.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    gk.inviteCode,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (gk.description.isNotBlank()) {
                                            Text(gk.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        LinearProgressIndicator(
                                            progress = { (gk.completedJuzCount / 30f).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                if (isAr) "المشاركون: ${gk.memberUids.size} • المنجز: ${gk.completedJuzCount}/30"
                                                else "Members: ${gk.memberUids.size} • Done: ${gk.completedJuzCount}/30",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Row {
                                                IconButton(
                                                    onClick = {
                                                        val msg = if (isAr) "شاركنا ختمة القرآن الجماعية \"${gk.title}\" عبر تطبيق نور الهجرين!\nرمز الدعوة: ${gk.inviteCode}"
                                                        else "Join our Group Khatmah \"${gk.title}\" in Noor Al-Hijrain!\nInvite Code: ${gk.inviteCode}"
                                                        context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
                                                            type = "text/plain"
                                                            putExtra(Intent.EXTRA_TEXT, msg)
                                                        }, if (isAr) "مشاركة رمز الختمة" else "Share Invite"))
                                                    }
                                                ) {
                                                    Icon(Icons.Filled.Share, contentDescription = strings.shareTextBtn)
                                                }
                                                if (gk.ownerUid == viewModel.currentUserId) {
                                                    IconButton(
                                                        onClick = {
                                                            viewModel.encyclopedia.deleteGroupKhatmah(gk.id)
                                                        }
                                                    ) {
                                                        Icon(Icons.Filled.Delete, contentDescription = if (isAr) "حذف الختمة" else "Delete Group", tint = MaterialTheme.colorScheme.error)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateGroupDialog) {
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var daysText by remember { mutableStateOf("30") }

        AlertDialog(
            onDismissRequest = { showCreateGroupDialog = false },
            title = { Text(if (isAr) "إنشاء ختمة جماعية جديدة" else "New Group Khatmah") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(if (isAr) "اسم الختمة*" else "Group Name*") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("khatmah_new_title_input")
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        label = { Text(if (isAr) "وصف أو نية الختمة" else "Description") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = daysText,
                        onValueChange = { daysText = it.filter { c -> c.isDigit() }.take(3) },
                        label = { Text(if (isAr) "المدة بالأيام" else "Target Days") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = title.trim().length >= 2,
                    onClick = {
                        viewModel.encyclopedia.createGroupKhatmah(
                            title = title.trim(),
                            desc = desc.trim(),
                            targetDays = daysText.toIntOrNull()?.coerceIn(1, 365) ?: 30,
                            ownerName = profile.displayName.ifBlank { "مسلم" }
                        ) { res ->
                            res.onSuccess { created ->
                                showCreateGroupDialog = false
                                selectedGroup = created
                                viewModel.showToast(if (isAr) "تم إنشاء الختمة • الرمز: ${created.inviteCode}" else "Created! Code: ${created.inviteCode}")
                            }.onFailure { err ->
                                viewModel.showToast(err.localizedMessage ?: "Failed")
                            }
                        }
                    },
                    modifier = Modifier.testTag("khatmah_new_confirm_btn")
                ) {
                    Text(if (isAr) "إنشاء" else "Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateGroupDialog = false }) { Text(strings.closeBtn) }
            }
        )
    }

    selectedGroup?.let { gk ->
        val claims by remember(gk.id) {
            viewModel.encyclopedia.observeJuzClaims(gk.id)
        }.collectAsStateWithLifecycle(initialValue = emptyList())
        val claimMap = remember(claims) { claims.associateBy { it.juzNumber.toInt() } }

        AlertDialog(
            onDismissRequest = { selectedGroup = null },
            title = {
                Column {
                    Text(gk.title, fontWeight = FontWeight.Bold)
                    Text(
                        if (isAr) "رمز الدعوة: ${gk.inviteCode} • اضغط على جزء لحجزه أو إتمامه"
                        else "Code: ${gk.inviteCode} • Tap a Juz to claim or complete",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val doneCount = claims.count { it.completed }
                    Text(
                        if (isAr) "المنجز: $doneCount / ٣٠ • المحجوز: ${claims.size} / ٣٠"
                        else "Completed: $doneCount / 30 • Claimed: ${claims.size} / 30",
                        style = MaterialTheme.typography.labelMedium
                    )
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.height(270.dp)
                    ) {
                        items((1..30).toList()) { juz ->
                            val claim = claimMap[juz]
                            val isDone = claim?.completed == true
                            val isMine = claim?.claimedByUid == viewModel.currentUserId
                            val isTakenByOther = claim != null && !isMine && !isDone
                            val bg = when {
                                isDone -> MaterialTheme.colorScheme.primary
                                isMine -> MaterialTheme.colorScheme.secondaryContainer
                                claim != null -> MaterialTheme.colorScheme.surfaceVariant
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(bg)
                                    .clickable {
                                        if (isTakenByOther) {
                                            viewModel.showToast(
                                                if (isAr) "محجوز بواسطة ${claim?.claimedByName}"
                                                else "Claimed by ${claim?.claimedByName}"
                                            )
                                        } else {
                                            viewModel.encyclopedia.toggleGroupJuz(
                                                khatmahId = gk.id,
                                                juzNumber = juz,
                                                participantName = profile.displayName.ifBlank { "مسلم" },
                                                existing = claim
                                            )
                                        }
                                    }
                            ) {
                                Text(
                                    text = if (isAr) juz.toArabicDigits() else juz.toString(),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (isDone) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isDone) {
                                    Icon(Icons.Filled.CheckCircle, null, modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onPrimary)
                                } else if (claim != null) {
                                    Text(
                                        claim.claimedByName.take(4),
                                        fontSize = 9.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedGroup = null }) { Text(strings.closeBtn) }
            }
        )
    }
}
