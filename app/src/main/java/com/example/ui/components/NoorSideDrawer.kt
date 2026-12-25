package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalLibrary
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.QuestionAnswer
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Badge
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalSeasonalThemeSpec

/**
 * Organized, spacious luxury Emerald & Gold side drawer giving fast access to every extra module.
 */
@Composable
fun NoorSideDrawerContent(
    appName: String,
    userName: String,
    isGuest: Boolean,
    isAdmin: Boolean,
    isArabic: Boolean,
    unreadNotifCount: Int,
    onClose: () -> Unit,
    onOpenAudioLibrary: () -> Unit,
    onOpenRadio: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHadith: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenKhatmah: () -> Unit,
    onOpenHifz: () -> Unit,
    onOpenTafsir: () -> Unit,
    onOpenAssistant: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeather: () -> Unit,
    onOpenZakat: () -> Unit,
    onOpenDeeds: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenReports: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenCustomizeInterface: () -> Unit = {},
    onOpenAdmin: () -> Unit
) {
    val seasonSpec = LocalSeasonalThemeSpec.current
    val heroStart = seasonSpec.heroStartColor
    val heroEnd = seasonSpec.heroEndColor
    val accent = seasonSpec.accentColor

    ModalDrawerSheet(
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
        drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
        modifier = Modifier
            .fillMaxHeight()
            .width(324.dp)
            .testTag("noor_side_drawer")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            // Luxury Emerald & Gold Drawer Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(heroStart, heroEnd)))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = heroStart,
                            border = BorderStroke(2.dp, accent),
                            modifier = Modifier.size(62.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_noor_foreground),
                                contentDescription = appName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(CircleShape)
                            )
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.testTag("drawer_close_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = if (isArabic) "إغلاق القائمة" else "Close menu",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = appName,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = when {
                                    isAdmin -> if (isArabic) "مدير المنصة • ${userName.ifBlank { appName }}" else "Admin"
                                    isGuest -> if (isArabic) "وضع الزائر" else "Guest Mode"
                                    else -> userName.ifBlank { if (isArabic) "مستخدم مسجل" else "Signed In" }
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (isAdmin) {
                    DrawerHighlightItem(
                        icon = Icons.Filled.AdminPanelSettings,
                        label = if (isArabic) "لوحة الإدارة التنفيذية" else "Executive Admin Hub",
                        onClick = { onClose(); onOpenAdmin() }
                    )
                    Spacer(Modifier.height(6.dp))
                }

                DrawerHighlightItem(
                    icon = Icons.Filled.Palette,
                    label = if (isArabic) "تخصيص واجهتي" else "Customize Interface",
                    onClick = { onClose(); onOpenCustomizeInterface() },
                    modifier = Modifier.testTag("drawer_customize_btn")
                )
                Spacer(Modifier.height(6.dp))

                DrawerSectionLabel(if (isArabic) "الصوتيات والتنزيلات" else "Audio & Downloads")
                DrawerItemRow(Icons.Filled.Headphones, if (isArabic) "القراء والتلاوات" else "Reciters & Audio") { onClose(); onOpenAudioLibrary() }
                DrawerItemRow(Icons.Filled.Radio, if (isArabic) "الإذاعات المباشرة" else "Islamic Radio") { onClose(); onOpenRadio() }
                DrawerItemRow(Icons.Filled.CloudDownload, if (isArabic) "مدير التنزيلات" else "Download Manager") { onClose(); onOpenDownloads() }

                DrawerDivider()
                DrawerSectionLabel(if (isArabic) "الموسوعة والتعلم" else "Encyclopedia & Learning")
                DrawerItemRow(Icons.Filled.Search, if (isArabic) "البحث الشامل" else "Unified Search") { onClose(); onOpenSearch() }
                DrawerItemRow(Icons.Filled.MenuBook, if (isArabic) "موسوعة الحديث النبوي" else "Hadith Encyclopedia") { onClose(); onOpenHadith() }
                DrawerItemRow(Icons.Filled.LocalLibrary, if (isArabic) "المكتبة الإسلامية" else "Islamic Library") { onClose(); onOpenLibrary() }
                DrawerItemRow(Icons.Filled.Groups, if (isArabic) "الختمات والمتابعة" else "Khatmah Plans") { onClose(); onOpenKhatmah() }
                DrawerItemRow(Icons.Filled.School, if (isArabic) "الحفظ والتسميع" else "Hifz & Tasmee") { onClose(); onOpenHifz() }
                DrawerItemRow(Icons.Filled.Translate, if (isArabic) "التفاسير والترجمات" else "Tafsir & Translations") { onClose(); onOpenTafsir() }
                DrawerItemRow(Icons.Filled.QuestionAnswer, if (isArabic) "المساعد القرآني" else "Quran Assistant") { onClose(); onOpenAssistant() }

                DrawerDivider()
                DrawerSectionLabel(if (isArabic) "الخدمات الإسلامية" else "Islamic Services")
                DrawerItemRow(Icons.Filled.CalendarMonth, if (isArabic) "التقويم الهجري والمواسم" else "Hijri Calendar") { onClose(); onOpenCalendar() }
                DrawerItemRow(Icons.Filled.WbSunny, if (isArabic) "الطقس والتوقعات" else "Weather & Forecast") { onClose(); onOpenWeather() }
                DrawerItemRow(Icons.Filled.Calculate, if (isArabic) "حاسبة الزكاة" else "Zakat Calculator") { onClose(); onOpenZakat() }
                DrawerItemRow(Icons.Filled.EmojiEvents, if (isArabic) "الأعمال الصالحة والشارات" else "Deeds & Badges") { onClose(); onOpenDeeds() }

                DrawerDivider()
                DrawerSectionLabel(if (isArabic) "التطبيق والتواصل" else "App & Support")
                DrawerItemRow(
                    icon = Icons.Filled.Notifications,
                    label = if (isArabic) "مركز الإشعارات" else "Notifications",
                    badgeCount = unreadNotifCount
                ) { onClose(); onOpenNotifications() }
                DrawerItemRow(Icons.Filled.SystemUpdate, if (isArabic) "التحديثات والمشاركة" else "Updates & Share") { onClose(); onOpenUpdates() }
                DrawerItemRow(Icons.Filled.Feedback, if (isArabic) "الملاحظات والبلاغات" else "Reports & Feedback") { onClose(); onOpenReports() }
                DrawerItemRow(Icons.Filled.Info, if (isArabic) "عن تطبيق نور الهجرين" else "About App") { onClose(); onOpenAbout() }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
    )
}

@Composable
private fun DrawerDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    )
}

@Composable
private fun DrawerHighlightItem(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            NoorIconBadge(
                icon = icon,
                size = 40.dp,
                iconSize = 22.dp,
                shapeCorner = 12.dp,
                containerColor = MaterialTheme.colorScheme.primary,
                tint = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DrawerItemRow(
    icon: ImageVector,
    label: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (badgeCount > 0) {
            Badge {
                Text(if (badgeCount > 99) "99+" else "$badgeCount")
            }
        }
    }
}
