package app.prayertimeplus.com.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.prayertimeplus.com.R

object PrayerNotificationManager {
    private const val CHANNEL_ID = "prayer_channel_id"
    private const val CHANNEL_NAME = "Prayer Times"
    private const val CHANNEL_DESC = "Notifications for prayer times (Default Sound)"
    
    private const val CHANNEL_ID_ADZAN = "prayer_channel_adzan"
    private const val CHANNEL_NAME_ADZAN = "Prayer Times (Adzan)"
    private const val CHANNEL_DESC_ADZAN = "Notifications for prayer times with Adzan sound"
    
    private const val NOTIFICATION_ID_TEST = 999

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager: NotificationManager =
                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // 1. Default Channel
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, CHANNEL_NAME, importance).apply {
                description = CHANNEL_DESC
            }
            notificationManager.createNotificationChannel(channel)

            // 2. Adzan Channel
            val soundUri = android.net.Uri.parse("android.resource://" + context.packageName + "/" + R.raw.adzan_short)
            val audioAttributes = android.media.AudioAttributes.Builder()
                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(android.media.AudioAttributes.USAGE_NOTIFICATION)
                .build()

            val channelAdzan = NotificationChannel(CHANNEL_ID_ADZAN, CHANNEL_NAME_ADZAN, importance).apply {
                description = CHANNEL_DESC_ADZAN
                setSound(soundUri, audioAttributes)
            }
            notificationManager.createNotificationChannel(channelAdzan)
        }
    }

    fun scheduleTestNotification(context: Context) {
        Handler(Looper.getMainLooper()).postDelayed({
            showNotification(context, "Test Notification", 
                if (PrayerPreferences.isAdzanSoundEnabled(context)) "This is a test notification with Adzan sound" 
                else "This is a test notification (Default Sound)")
        }, 5000)
    }

    fun schedulePrayerNotifications(context: Context, prayers: List<app.prayertimeplus.com.ui.PrayerItem>) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
        
        prayers.forEach { prayer ->
            // Check if notification is enabled for this prayer
            if (!PrayerPreferences.getNotificationEnabled(context, prayer.name)) return@forEach

            val parts = prayer.timeText.split(":")
            if (parts.size != 2) return@forEach
            
            try {
                val hour = parts[0].toInt()
                val minute = parts[1].toInt()
                
                val calendar = java.util.Calendar.getInstance()
                calendar.set(java.util.Calendar.HOUR_OF_DAY, hour)
                calendar.set(java.util.Calendar.MINUTE, minute)
                calendar.set(java.util.Calendar.SECOND, 0)
                
                if (calendar.timeInMillis > System.currentTimeMillis()) {
                    val intent = android.content.Intent(context, app.prayertimeplus.com.receivers.PrayerAlarmReceiver::class.java).apply {
                        putExtra("PRAYER_NAME", prayer.name)
                        putExtra("PRAYER_TIME", prayer.timeText)
                    }
                    
                    val requestCode = prayer.name.hashCode()
                    val pendingIntent = android.app.PendingIntent.getBroadcast(
                        context, 
                        requestCode, 
                        intent, 
                        android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
                    )
                    
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                         if (alarmManager.canScheduleExactAlarms()) {
                             alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                         } else {
                             // Fallback to inexact if permission missing, or just log warning
                             alarmManager.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                         }
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        alarmManager.setExactAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                    } else {
                        alarmManager.setExact(android.app.AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun showNotification(context: Context, title: String, message: String) {
        val useAdzan = PrayerPreferences.isAdzanSoundEnabled(context)
        val channelId = if (useAdzan) CHANNEL_ID_ADZAN else CHANNEL_ID
        
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        // For pre-Oreo devices, set sound on builder manually
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && useAdzan) {
             val soundUri = android.net.Uri.parse("android.resource://" + context.packageName + "/" + R.raw.adzan_short)
             builder.setSound(soundUri)
        }

        try {
            with(NotificationManagerCompat.from(context)) {
                notify(System.currentTimeMillis().toInt(), builder.build())
            }
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }
}
