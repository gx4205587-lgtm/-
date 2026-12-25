package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ShareCardCategory
import com.example.data.ShareHelper
import com.example.model.ShareCardTheme
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.QuranFontFamily

/**
 * Interactive Share Card Studio (#13) supporting 4 pro themes for Ayahs, Hadiths, Duas, Asma Allah & Library.
 */
@Composable
fun ShareCardStudioDialog(
    mainText: String,
    referenceText: String,
    subtitleText: String = "",
    isQuranAyah: Boolean = true,
    category: ShareCardCategory = if (isQuranAyah) ShareCardCategory.QURAN_AYAH else ShareCardCategory.DUA_AZKAR,
    initialTheme: ShareCardTheme = ShareCardTheme.EMERALD_GOLD,
    onThemeSelected: (ShareCardTheme) -> Unit = {},
    onDismiss: () -> Unit
) {
    val strings = appStrings()
    val context = LocalContext.current
    var selectedTheme by remember(initialTheme) { mutableStateOf(initialTheme) }
    var includeSubtitle by remember(subtitleText) { mutableStateOf(subtitleText.isNotBlank()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (strings.isArabic) "استوديو تصميم البطاقات" else "Share Card Studio",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Card Preview
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(selectedTheme.gradStart),
                                    Color(selectedTheme.gradMid),
                                    Color(selectedTheme.gradEnd)
                                )
                            )
                        )
                        .border(2.dp, Color(selectedTheme.borderColor), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                        .testTag("share_card_preview")
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "نور الهجرين • ${if (strings.isArabic) category.badgeAr else category.badgeEn}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(selectedTheme.accentColor)
                        )
                        Text(
                            text = when {
                                category == ShareCardCategory.QURAN_AYAH || isQuranAyah -> "﴿ $mainText ﴾"
                                category == ShareCardCategory.HADITH -> "« $mainText »"
                                else -> mainText
                            },
                            fontFamily = if (category == ShareCardCategory.QURAN_AYAH || isQuranAyah) QuranFontFamily else null,
                            fontSize = 16.sp,
                            lineHeight = 26.sp,
                            color = Color(selectedTheme.mainTextColor),
                            textAlign = TextAlign.Center,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (includeSubtitle && subtitleText.isNotBlank()) {
                            Text(
                                text = subtitleText,
                                fontSize = 11.sp,
                                color = Color(selectedTheme.subTextColor),
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = referenceText,
                            fontFamily = AmiriFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(selectedTheme.accentColor)
                        )
                    }
                }

                // Theme Swatches
                Text(
                    text = if (strings.isArabic) "اختر التصميم" else "Choose Theme",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ShareCardTheme.entries) { theme ->
                        val isSelected = selectedTheme == theme
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .clickable {
                                    selectedTheme = theme
                                    onThemeSelected(theme)
                                }
                                .testTag("share_theme_${theme.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(theme.gradStart), Color(theme.gradMid))
                                            )
                                        )
                                        .border(1.dp, Color(theme.borderColor), RoundedCornerShape(6.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = Color(theme.accentColor),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (strings.isArabic) theme.labelAr else theme.labelEn,
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }

                if (subtitleText.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (strings.isArabic) "تضمين الترجمة" else "Include Translation",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Switch(
                            checked = includeSubtitle,
                            onCheckedChange = { includeSubtitle = it },
                            modifier = Modifier.testTag("share_include_translation_switch")
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    ShareHelper.shareStyledCard(
                        context = context,
                        mainText = mainText,
                        referenceText = referenceText,
                        subtitleText = if (includeSubtitle) subtitleText else "",
                        theme = selectedTheme,
                        isQuranAyah = isQuranAyah,
                        category = category
                    )
                    onDismiss()
                },
                modifier = Modifier.testTag("share_card_export_btn")
            ) {
                Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (strings.isArabic) "مشاركة كصورة" else "Share Image")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("share_card_cancel_btn")) {
                Text(strings.cancelBtn)
            }
        }
    )
}
