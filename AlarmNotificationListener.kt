package com.sleeptrack.app

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification
import android.content.Intent

class AlarmNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val n=sbn.notification
        // Android does not provide a universal, guaranteed signal for every alarm app.
        // CATEGORY_ALARM is the strongest standard notification hint.
        if(n.category == Notification.CATEGORY_ALARM) {
            val p=getSharedPreferences("sleeptrack", MODE_PRIVATE)
            if(p.getBoolean("tracking",false)) {
                p.edit().putBoolean("tracking",false)
                    .putLong("lastAlarm",System.currentTimeMillis()).apply()
                stopService(Intent(this,TrackingService::class.java))
            }
        }
    }
}
