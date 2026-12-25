package com.example.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mosque
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.model.AuthFormValidator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.Emerald900
import com.example.ui.theme.Emerald950
import com.example.ui.theme.Gold400

enum class AuthFormMode {
    SIGN_IN,
    SIGN_UP,
    RESET_PASSWORD
}

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onBack: (() -> Unit)? = null,
    autoAttemptSignIn: Boolean = false,
    initialMode: AuthFormMode = AuthFormMode.SIGN_IN
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = appStrings()
    val isAr = strings.isArabic
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoBanner by remember { mutableStateOf<String?>(null) }
    var mode by remember(initialMode) { mutableStateOf(initialMode) }

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }

    if (onBack != null) {
        BackHandler { onBack() }
    }

    LaunchedEffect(autoAttemptSignIn) {
        if (autoAttemptSignIn) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val heroStart = Emerald950
    val heroEnd = Emerald900
    val accent = Gold400
    val onAccent = Emerald950

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = accent,
        unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedLabelColor = accent,
        unfocusedLabelColor = Color.White.copy(alpha = 0.80f),
        cursorColor = accent,
        errorBorderColor = Color(0xFFFFB4AB),
        errorLabelColor = Color(0xFFFFB4AB),
        errorSupportingTextColor = Color(0xFFFFDAD6)
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_emerald),
            contentDescription = stringResource(R.string.content_desc_hero_banner),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            heroStart.copy(alpha = 0.68f),
                            heroEnd.copy(alpha = 0.86f),
                            heroStart.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (onBack != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.size(48.dp).testTag("auth_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (isAr) "رجوع" else "Back",
                            tint = accent
                        )
                    }
                }
            }

            val authLogoConfig by com.example.model.BrandLogoStore.config.collectAsState()
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                NoorAnimatedLogo(
                    config = authLogoConfig,
                    emblemSize = 100.dp,
                    showTitle = true,
                    showEnglishSubtitle = false,
                    titleFontFamily = AmiriFontFamily,
                    titleFontSize = 36.sp,
                    titleColor = accent,
                    isArabic = isAr
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isAr) "رفيقك للقرآن الكريم والعبادة اليومية" else "Your companion for the Holy Quran & daily worship",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center
                )
            }

            // Main luxury card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = heroStart.copy(alpha = 0.78f),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, accent.copy(alpha = 0.40f), RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        AuthFeatureChip(Icons.Filled.Book, if (isAr) "114 سورة" else "114 Surahs", accent)
                        AuthFeatureChip(Icons.Filled.GraphicEq, if (isAr) "تلاوات" else "Audio", accent)
                        AuthFeatureChip(Icons.Filled.Mosque, if (isAr) "القبلة" else "Qibla", accent)
                    }

                    // Primary real cloud sign-in button (Google Credential Manager)
                    Button(
                        onClick = {
                            if (isLoading) return@Button
                            isLoading = true
                            errorMessage = null
                            infoBanner = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                scope = scope,
                                onAuthCancelled = { isLoading = false }
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = onAccent,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Filled.AccountCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = strings.signInWithGoogle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Divider
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = accent.copy(alpha = 0.28f))
                        Text(
                            text = if (isAr) " أو عبر البريد الإلكتروني " else " or with Email ",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.80f)
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = accent.copy(alpha = 0.28f))
                    }

                    // Mode selector chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
                    ) {
                        FilterChip(
                            selected = mode == AuthFormMode.SIGN_IN,
                            onClick = {
                                mode = AuthFormMode.SIGN_IN
                                emailError = null; passwordError = null; confirmPasswordError = null; infoBanner = null
                            },
                            label = { Text(if (isAr) "دخول" else "Sign In", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.24f),
                                selectedLabelColor = accent,
                                labelColor = Color.White.copy(alpha = 0.82f)
                            ),
                            modifier = Modifier.testTag("auth_mode_signin_chip")
                        )
                        FilterChip(
                            selected = mode == AuthFormMode.SIGN_UP,
                            onClick = {
                                mode = AuthFormMode.SIGN_UP
                                emailError = null; passwordError = null; confirmPasswordError = null; infoBanner = null
                            },
                            label = { Text(if (isAr) "حساب جديد" else "Sign Up", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.24f),
                                selectedLabelColor = accent,
                                labelColor = Color.White.copy(alpha = 0.82f)
                            ),
                            modifier = Modifier.testTag("auth_mode_signup_chip")
                        )
                        FilterChip(
                            selected = mode == AuthFormMode.RESET_PASSWORD,
                            onClick = {
                                mode = AuthFormMode.RESET_PASSWORD
                                emailError = null; passwordError = null; confirmPasswordError = null; infoBanner = null
                            },
                            label = { Text(if (isAr) "استعادة" else "Reset", maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = accent.copy(alpha = 0.24f),
                                selectedLabelColor = accent,
                                labelColor = Color.White.copy(alpha = 0.82f)
                            ),
                            modifier = Modifier.testTag("auth_mode_reset_chip")
                        )
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it; emailError = null },
                        label = { Text(if (isAr) "البريد الإلكتروني" else "Email") },
                        leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null, tint = accent) },
                        isError = emailError != null,
                        supportingText = emailError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth().testTag("auth_email_input")
                    )

                    if (mode != AuthFormMode.RESET_PASSWORD) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; passwordError = null },
                            label = { Text(if (isAr) "كلمة المرور" else "Password") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = accent) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.testTag("auth_toggle_password_btn")
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (passwordVisible) {
                                            if (isAr) "إخفاء كلمة المرور" else "Hide password"
                                        } else {
                                            if (isAr) "إظهار كلمة المرور" else "Show password"
                                        },
                                        tint = accent
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            isError = passwordError != null,
                            supportingText = passwordError?.let { { Text(it) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("auth_password_input")
                        )
                    }

                    if (mode == AuthFormMode.SIGN_UP) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it; confirmPasswordError = null },
                            label = { Text(if (isAr) "تأكيد كلمة المرور" else "Confirm Password") },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = accent) },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            isError = confirmPasswordError != null,
                            supportingText = confirmPasswordError?.let { { Text(it) } },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("auth_confirm_password_input")
                        )
                    }

                    Button(
                        onClick = {
                            if (isLoading) return@Button
                            errorMessage = null
                            val res = when (mode) {
                                AuthFormMode.SIGN_IN -> AuthFormValidator.validateSignIn(email, password, isAr)
                                AuthFormMode.SIGN_UP -> AuthFormValidator.validateSignUp(email, password, confirmPassword, isAr)
                                AuthFormMode.RESET_PASSWORD -> AuthFormValidator.validateReset(email, isAr)
                            }
                            emailError = res.emailError
                            passwordError = res.passwordError
                            confirmPasswordError = res.confirmPasswordError
                            if (res.isValid) {
                                // Honest status notice: only Google Sign-In is provisioned on this backend.
                                infoBanner = if (isAr) {
                                    "الدخول بالبريد الإلكتروني وكلمة المرور يتطلب تفعيل موفّر Email/Password في إعدادات Firebase أولاً. يمكنك المتابعة فوراً عبر حساب Google أعلاه أو الدخول كزائر."
                                } else {
                                    "Email/Password sign-in requires enabling the Email/Password provider in Firebase Console first. Use Google Sign-In above or continue as Guest."
                                }
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = heroEnd,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                            .testTag("auth_email_submit_btn")
                    ) {
                        Text(
                            text = when (mode) {
                                AuthFormMode.SIGN_IN -> if (isAr) "تسجيل الدخول" else "Sign In"
                                AuthFormMode.SIGN_UP -> if (isAr) "إنشاء حساب جديد" else "Create Account"
                                AuthFormMode.RESET_PASSWORD -> if (isAr) "إرسال رابط الاستعادة" else "Send Reset Link"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (errorMessage != null) {
                        Text(
                            text = errorMessage ?: "",
                            color = Color(0xFFFFDAD6),
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.testTag("auth_error_text")
                        )
                    }

                    if (infoBanner != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                .testTag("auth_info_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Filled.Info, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                Text(
                                    text = infoBanner ?: "",
                                    color = Color.White.copy(alpha = 0.92f),
                                    style = MaterialTheme.typography.bodySmall,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    if (onBack != null) {
                        TextButton(
                            onClick = onBack,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("continue_as_guest_button")
                        ) {
                            Text(
                                text = if (isAr) "الدخول إلى التطبيق كزائر" else "Enter App as Guest",
                                color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    Text(
                        text = if (isAr) "ملاحظة: تسجيل الدخول عبر Apple يتوفر في نسخة iOS." else "Note: Sign in with Apple is available on iOS builds.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.68f),
                        textAlign = TextAlign.Center
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isAr) {
                                "سيتم نقل بياناتك المحلية تلقائياً لحسابك دون فقدان"
                            } else {
                                "Your local guest data transfers safely without loss"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.78f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthFeatureChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = accent.copy(alpha = 0.16f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.92f))
    }
}
