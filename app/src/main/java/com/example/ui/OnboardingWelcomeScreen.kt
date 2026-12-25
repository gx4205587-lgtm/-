package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Gold300
import com.example.ui.theme.Gold400

/**
 * First-launch onboarding & welcome experience for Noor Al-Hijrain.
 * Requests permissions step-by-step with clear context and NEVER forces account creation.
 */
@Composable
fun OnboardingWelcomeScreen(
    currentLanguage: String,
    onLanguageSelected: (String) -> Unit,
    onEnterAsGuest: () -> Unit,
    onOpenSignIn: (initialMode: AuthFormMode) -> Unit,
    onLocationPermissionResult: (Boolean) -> Unit = {},
    onNotificationPermissionResult: (Boolean) -> Unit = {}
) {
    var step by remember { mutableIntStateOf(0) }
    var locationStatusMsg by remember { mutableStateOf<String?>(null) }
    var notifStatusMsg by remember { mutableStateOf<String?>(null) }
    val isArabic = currentLanguage == "ar"

    BackHandler(enabled = step > 0) { step-- }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onLocationPermissionResult(granted)
        locationStatusMsg = if (granted) {
            if (isArabic) "تم تفعيل الموقع لحساب المواقيت بدقة" else "Location enabled for accurate prayer times"
        } else {
            if (isArabic) "يمكنك اختيار مدينتك يدوياً من صفحة المواقيت في أي وقت" else "You can select your city manually anytime"
        }
        step = 2
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotificationPermissionResult(granted)
        notifStatusMsg = if (granted) {
            if (isArabic) "تم تفعيل الإشعارات والتنبيهات بنجاح" else "Notifications enabled"
        } else {
            if (isArabic) "يمكنك تفعيل التنبيهات لاحقاً من الإعدادات" else "You can enable alerts later in Settings"
        }
        step = 3
    }

    val accent = Gold400
    val onAccent = Emerald950
    val heroDark = Emerald950
    val textOnHero = Color(0xFFE7F3EE)
    val textOnHeroMuted = Color(0xFFD9EDE5)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Emerald950, Emerald900, Emerald950)))
            .testTag("onboarding_welcome_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top step indicator dots + Skip button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(4) { idx ->
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (idx == step) 26.dp else 8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (idx == step) accent else accent.copy(alpha = 0.30f))
                        )
                    }
                }
                if (step < 3) {
                    TextButton(
                        onClick = { step = 3 },
                        modifier = Modifier.testTag("onboarding_skip_btn")
                    ) {
                        Text(
                            text = if (isArabic) "تخطي" else "Skip",
                            color = accent
                        )
                    }
                }
            }

            // Main step content
            AnimatedContent(
                targetState = step,
                label = "onboarding_step",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    when (currentStep) {
                        0 -> {
                            Box(
                                modifier = Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, accent, CircleShape)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_noor_foreground),
                                    contentDescription = stringResource(R.string.content_desc_app_icon),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = if (isArabic) "أهلاً بك في نور الهجرين" else "Welcome to Noor Al-Hijrain",
                                fontFamily = if (isArabic) AmiriFontFamily else null,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = if (isArabic) "رفيقك للقرآن الكريم والعبادة اليومية" else "Your companion for the Holy Quran & daily worship",
                                style = MaterialTheme.typography.bodyLarge,
                                color = textOnHero,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(22.dp))
                            OnboardingHighlightRow(
                                Icons.Filled.MenuBook,
                                if (isArabic) "مصحف المدينة المنورة والتفسير الموثق" else "Madinah Mushaf & verified Tafsir",
                                heroDark,
                                accent
                            )
                            OnboardingHighlightRow(
                                Icons.Filled.Mosque,
                                if (isArabic) "مواقيت الصلاة والأذان والقبلة والطقس" else "Prayer times, Adhan, Qibla & Weather",
                                heroDark,
                                accent
                            )
                            OnboardingHighlightRow(
                                Icons.Filled.AutoAwesome,
                                if (isArabic) "الأذكار اليومية والحفظ وخطط الختمة" else "Daily Azkar, Hifz & Khatmah plans",
                                heroDark,
                                accent
                            )
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = if (isArabic) "اختر لغة التطبيق" else "Choose App Language",
                                style = MaterialTheme.typography.labelLarge,
                                color = accent
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                FilterChip(
                                    selected = isArabic,
                                    onClick = { onLanguageSelected("ar") },
                                    label = { Text("العربية") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent,
                                        selectedLabelColor = onAccent,
                                        labelColor = textOnHero
                                    ),
                                    modifier = Modifier.testTag("onboarding_lang_ar_btn")
                                )
                                FilterChip(
                                    selected = !isArabic,
                                    onClick = { onLanguageSelected("en") },
                                    label = { Text("English") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = accent,
                                        selectedLabelColor = onAccent,
                                        labelColor = textOnHero
                                    ),
                                    modifier = Modifier.testTag("onboarding_lang_en_btn")
                                )
                            }
                        }

                        1 -> {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.16f),
                                modifier = Modifier.size(84.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.LocationOn,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = if (isArabic) "دقة مواقيت الصلاة والقبلة" else "Accurate Prayer Times & Qibla",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (isArabic) {
                                    "نستخدم موقعك فقط لحساب مواقيت الصلاة واتجاه القبلة وحالة الطقس لمدينتك. إذا فضّلت عدم مشاركة الموقع، يمكنك اختيار المدينة يدوياً بكل سهولة."
                                } else {
                                    "We use your location only for prayer times, Qibla direction, and local weather. You can always pick your city manually instead."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = textOnHero,
                                textAlign = TextAlign.Center,
                                lineHeight = 24.sp
                            )
                            locationStatusMsg?.let { msg ->
                                Spacer(Modifier.height(12.dp))
                                Text(msg, color = accent, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                            }
                        }

                        2 -> {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.16f),
                                modifier = Modifier.size(84.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.NotificationsActive,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(20.dp))
                            Text(
                                text = if (isArabic) "تنبيهات الأذان والورد اليومي" else "Adhan & Daily Quran Alerts",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (isArabic) {
                                    "تتيح لك الإشعارات تلقي تنبيه دخول وقت الصلاة، وتذكير قراءة القرآن، وأذكار الصباح والمساء في وقتها. يمكنك تخصيص أو إيقاف أي تنبيه متى شئت."
                                } else {
                                    "Notifications let you receive prayer time alerts, daily Quran reminders, and morning/evening Azkar. You can customize or mute any alert anytime."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = textOnHero,
                                textAlign = TextAlign.Center,
                                lineHeight = 24.sp
                            )
                            notifStatusMsg?.let { msg ->
                                Spacer(Modifier.height(12.dp))
                                Text(msg, color = accent, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
                            }
                        }

                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, accent, CircleShape)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_noor_foreground),
                                    contentDescription = stringResource(R.string.content_desc_app_icon),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = if (isArabic) "ابدأ رحلتك الإيمانية" else "Begin Your Journey",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                textAlign = TextAlign.Center
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = if (isArabic) {
                                    "يمكنك الدخول مباشرة كزائر دون تسجيل، أو تسجيل الدخول لمزامنة علاماتك وخطط الختمة عبر أجهزتك."
                                } else {
                                    "Enter directly as a guest with no sign-up, or sign in to sync bookmarks and Khatmah plans across devices."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = textOnHeroMuted,
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }
            }

            // Bottom action buttons per step
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (step) {
                    0 -> {
                        Button(
                            onClick = { step = 1 },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_next_btn")
                        ) {
                            Text(if (isArabic) "متابعة" else "Continue", fontWeight = FontWeight.Bold)
                        }
                    }
                    1 -> {
                        Button(
                            onClick = {
                                locationLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_allow_location_btn")
                        ) {
                            Text(if (isArabic) "تفعيل الموقع التلقائي" else "Enable Location", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                onLocationPermissionResult(false)
                                step = 2
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("onboarding_manual_city_btn")
                        ) {
                            Text(if (isArabic) "اختيار المدينة يدوياً لاحقاً" else "Choose City Manually", color = accent)
                        }
                    }
                    2 -> {
                        Button(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onNotificationPermissionResult(true)
                                    step = 3
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_allow_notif_btn")
                        ) {
                            Text(if (isArabic) "تفعيل التنبيهات" else "Enable Notifications", fontWeight = FontWeight.Bold)
                        }
                        TextButton(
                            onClick = {
                                onNotificationPermissionResult(false)
                                step = 3
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("onboarding_skip_notif_btn")
                        ) {
                            Text(if (isArabic) "تخطي حالياً" else "Not Now", color = textOnHeroMuted)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onEnterAsGuest,
                            colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("onboarding_enter_guest_btn")
                        ) {
                            Text(
                                if (isArabic) "الدخول إلى التطبيق كزائر" else "Enter App as Guest",
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenSignIn(AuthFormMode.SIGN_IN) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("onboarding_sign_in_btn")
                            ) {
                                Text(if (isArabic) "تسجيل الدخول" else "Sign In", color = accent, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = { onOpenSignIn(AuthFormMode.SIGN_UP) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("onboarding_sign_up_btn")
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isArabic) "إنشاء حساب" else "Sign Up", color = accent, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingHighlightRow(
    icon: ImageVector,
    text: String,
    cardBase: Color,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = cardBase.copy(alpha = 0.52f),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .border(1.dp, accent.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Text(text, color = Color.White.copy(alpha = 0.94f), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
