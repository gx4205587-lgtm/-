package com.example.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Reusable luxury confirmation dialog shown before any destructive delete or
 * sensitive operation across the Admin Dashboard.
 */
@Composable
fun AdminConfirmDeleteDialog(
    isArabic: Boolean,
    itemLabel: String,
    title: String = if (isArabic) "تأكيد الحذف" else "Confirm Deletion",
    message: String = if (isArabic) {
        "هل أنت متأكد من حذف «$itemLabel»؟ يُرجى التأكد قبل تنفيذ هذه العملية الحساسة."
    } else {
        "Are you sure you want to delete \"$itemLabel\"?"
    },
    confirmLabel: String = if (isArabic) "حذف نهائي" else "Delete",
    cancelLabel: String = if (isArabic) "إلغاء" else "Cancel",
    isProcessing: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isProcessing) onDismiss() },
        containerColor = AdminColors.SurfaceCard,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AdminColors.DangerSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.WarningAmber,
                        contentDescription = null,
                        tint = AdminColors.Danger,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = AdminColors.InkPrimary
                )
            }
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = AdminColors.InkSecondary
            )
        },
        confirmButton = {
            Button(
                onClick = { if (!isProcessing) onConfirm() },
                enabled = !isProcessing,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AdminColors.Danger,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("confirm_delete_dialog_ok_btn")
            ) {
                if (isProcessing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = Color.White
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = { if (!isProcessing) onDismiss() },
                enabled = !isProcessing,
                modifier = Modifier.testTag("confirm_delete_dialog_cancel_btn")
            ) {
                Text(cancelLabel, color = AdminColors.InkSecondary, fontWeight = FontWeight.Bold)
            }
        }
    )
}
