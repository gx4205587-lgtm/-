package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AssistantResponse
import kotlinx.coroutines.launch

private data class AssistantMessage(
    val id: Long,
    val question: String,
    val response: AssistantResponse
)

/**
 * Source-Grounded Quranic Assistant (#6).
 * Routed strictly through [QuranAssistantRepository].
 * Displays an explicit notice that live generative AI (Gemini) requires enabling
 * Firebase AI Logic in AI Studio (user declined setup). Zero fake AI or embedded keys.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranAssistantScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val strings = appStrings()
    val repo = remember(viewModel) { viewModel.getAssistantRepository() }
    val topics = remember(strings.isArabic) { repo.suggestedTopics(strings.isArabic) }
    val scope = rememberCoroutineScope()

    var input by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    val history = remember { mutableStateListOf<AssistantMessage>() }

    fun submitQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty() || isSearching) return
        input = ""
        isSearching = true
        scope.launch {
            val cachedAyahs = viewModel.getCachedAyahsForAssistant(500)
            val reply = repo.ask(trimmed, strings.isArabic, cachedAyahs)
            history.add(0, AssistantMessage(System.currentTimeMillis(), trimmed, reply))
            isSearching = false
        }
    }

    BackHandler(onBack = onBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (strings.isArabic) "المساعد القرآني بالمراجع" else "Source-Grounded Assistant",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("assistant_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.cancelBtn)
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                if (strings.isArabic) "اسأل عن موضوع قرآني أو ابحث في المراجع..."
                                else "Ask a Quranic topic or search references..."
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.weight(1f).testTag("assistant_input")
                    )
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = { submitQuery(input) },
                        enabled = input.isNotBlank() && !isSearching,
                        modifier = Modifier.size(48.dp).testTag("assistant_send_btn")
                    ) {
                        if (isSearching) CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        else Icon(Icons.AutoMirrored.Filled.Send, contentDescription = strings.searchQuranBtn)
                    }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Honest AI Status Notice (User declined Firebase AI Logic)
            if (!repo.isLiveAiConnected) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        modifier = Modifier.fillMaxWidth().testTag("assistant_offline_notice")
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                            Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (strings.isArabic)
                                    "الوضع الحالي: بحث محلي موثّق بالمصادر (القرآن الكريم والتفاسير المحفوظة والأحاديث الصحيحة). الأسئلة المفتوحة بالذكاء الاصطناعي المباشر تتطلب تفعيل Firebase AI Logic من لوحة AI Studio."
                                else "Current Mode: Offline source-grounded lookup (Quran, cached Tafsirs & Sahih Hadith). Open-ended generative AI requires enabling Firebase AI Logic in AI Studio.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Suggested Verified Topic Chips
            item {
                Text(
                    text = if (strings.isArabic) "موضوعات موثقة سريعة:" else "Quick Verified Topics:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(topics) { topic ->
                        AssistChip(
                            onClick = { submitQuery(topic) },
                            label = { Text(topic) },
                            leadingIcon = { Icon(Icons.Filled.MenuBook, null, modifier = Modifier.size(16.dp)) },
                            modifier = Modifier.testTag("assistant_topic_chip")
                        )
                    }
                }
            }

            if (history.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (strings.isArabic) "اسأل بثقة مع ذكر المرجع دائماً" else "Source-First Answers With Citations",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (strings.isArabic)
                                    "كل إجابة تُرفق بنص الآية ورقم السورة والآية أو مرجع الحديث الصحيح، ولا يولّد هذا الوضع فتاوى أو معلومات غير موثقة."
                                else "Every answer cites exact Surah:Ayah or Sahih Hadith references. This offline mode never fabricates rulings or unverified text.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(history, key = { it.id }) { msg ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp))
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = msg.question,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (strings.isArabic) msg.response.answerAr else msg.response.answerEn,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            msg.response.citations.forEach { cite ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.Verified, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = "${cite.sourceTitle} • ${cite.reference}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(cite.excerpt, style = MaterialTheme.typography.bodySmall)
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
