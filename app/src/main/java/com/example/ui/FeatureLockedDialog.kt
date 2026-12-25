package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.FeatureAccessState
import com.example.model.FeatureEvaluationResult

/**
 * Displays the admin-configured locked message when a user taps a restricted or disabled feature.
 */
@Composable
fun FeatureLockedDialog(
    evaluation: FeatureEvaluationResult,
    isArabic: Boolean,
    onSignInClick: () -> Unit,
    onDismiss: () -> Unit
) {
    val message = if (isArabic) evaluation.messageAr else evaluation.messageEn
    val title = if (isArabic) evaluation.feature.titleAr else evaluation.feature.titleEn
    val requiresSignIn = evaluation.access == FeatureAccessState.LOCKED_AUTH_REQUIRED

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("feature_locked_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            if (requiresSignIn) {
                Button(
                    onClick = {
                        onDismiss()
                        onSignInClick()
                    },
                    modifier = Modifier.testTag("feature_locked_signin_btn")
                ) {
                    Text(if (isArabic) "تسجيل الدخول" else "Sign In")
                }
            } else {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("feature_locked_ok_btn")
                ) {
                    Text(if (isArabic) "حسناً" else "OK")
                }
            }
        },
        dismissButton = {
            if (requiresSignIn) {
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("feature_locked_dismiss_btn")
                ) {
                    Text(if (isArabic) "لاحقاً" else "Later")
                }
            }
        }
    )
}
