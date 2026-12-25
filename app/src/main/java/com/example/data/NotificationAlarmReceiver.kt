package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.R
import com.example.model.NotificationCategory
import com.example.model.NotificationTargetSection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class NotificationAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra("title") ?: context.getString(R.string.app_name)
        val body = intent.getStringExtra("body").orEmpty()
        val category = NotificationCategory.fromId(intent.getStringExtra("categoryId"))
        val targetSection = intent.getStringExtra("targetSection") ?: NotificationTargetSection.HOME.id
        val dedupeKey = intent.getStringExtra("dedupeKey").orEmpty()
        val notifId = intent.getIntExtra("notifId", (System.currentTimeMillis() % 800_000L).toInt() + 10_000)

        val pending: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                NoorNotificationOrchestrator.dispatchNotification(
                    context = context,
                    title = title,
                    body = body,
                    category = category,
                    targetSection = targetSection,
                    source = "local",
                    dedupeKey = dedupeKey,
                    notifId = notifId
                )
                NoorNotificationOrchestrator.rescheduleAllOffline(
                    context = context,
                    reason = "after_alarm_${category.id}"
                )
            } finally {
                pending?.finish()
            }
        }
    }
}
