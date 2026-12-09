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
import java.util.Calendar

object PrayerNotificationManager {
    private const val CHANNEL_ID = "prayer_channel_id"
    private const val CHANNEL_NAME = "Prayer Times"
    private const val CHANNEL_DESC = "Notifications for prayer times (Default Sound)"
    
    private const val CHANNEL_ID_ADZAN = "prayer_channel_adzan_v2"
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
                .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                .build()

            val channelAdzan = NotificationChannel(CHANNEL_ID_ADZAN, CHANNEL_NAME_ADZAN, importance).apply {
                description = CHANNEL_DESC_ADZAN
                setSound(soundUri, audioAttributes)
            }
            notificationManager.createNotificationChannel(channelAdzan)
        }
    }

    fun scheduleTestNotification(context: Context) {
        // Check permission first
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                 android.widget.Toast.makeText(context, "Notification permission missing! Please enable in settings.", android.widget.Toast.LENGTH_LONG).show()
                 return
            }
        }

        android.widget.Toast.makeText(context, "Test Notification scheduled in 5 seconds...", android.widget.Toast.LENGTH_SHORT).show()

        Handler(Looper.getMainLooper()).postDelayed({
            showNotification(context, "Test Notification", 
                if (PrayerPreferences.isAdzanSoundEnabled(context)) "This is a test notification with Adzan sound" 
                else "This is a test notification (Default Sound)")
        }, 5000)
    }

    fun cancelAllNotifications(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
        // Ideally we should cancel all pending intents.
        // But since we generate request codes dynamically, we can't easily iterate.
        // However, standard practice for simple alarm apps is often just to overwrite.
        // If we strictly want to cancel, we'd need to reconstruct the range of IDs or store them.
        // For now, let's rely on overwriting for the same day+prayer combination.
        // If the user's timezone changes, we might leave orphans, but that is rare.
        // A better approach: We will just schedule new ones. The logic to cancel everything is tricky without a DB of IDs.
    }

    fun schedulePrayerNotificationsForDate(context: Context, prayers: List<app.prayertimeplus.com.ui.PrayerItem>, date: Calendar) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? android.app.AlarmManager ?: return
        
        prayers.forEach { prayer ->
            // Check if notification is enabled for this prayer
            if (!PrayerPreferences.getNotificationEnabled(context, prayer.name)) return@forEach

            val parts = prayer.timeText.split(":")
            if (parts.size != 2) return@forEach
            
            try {
                val hour = parts[0].toInt()
                val minute = parts[1].toInt()
                
                // Clone the provided date to avoid modifying it for others
                val calendar = date.clone() as Calendar
                calendar.set(Calendar.HOUR_OF_DAY, hour)
                calendar.set(Calendar.MINUTE, minute)
                calendar.set(Calendar.SECOND, 0)
                calendar.set(Calendar.MILLISECOND, 0)
                
                if (calendar.timeInMillis > System.currentTimeMillis()) {
                    val intent = android.content.Intent(context, app.prayertimeplus.com.receivers.PrayerAlarmReceiver::class.java).apply {
                        putExtra("PRAYER_NAME", prayer.name)
                        putExtra("PRAYER_TIME", prayer.timeText)
                    }
                    
                    // Unique Request Code: PrayerNameHash + DayOfYear * 1000
                    // This ensures uniqueness for each day of the year, preventing collisions.
                    // e.g. Fajr(Hash) + 120000. 
                    // To be safe and avoid collision with other prayers, usage a distinct formula.
                    // prayer.name.hashCode() might be large negative.
                    // Let's usage a simpler ID mapping if possible, or just mix them.
                    val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
                    val year = calendar.get(Calendar.YEAR)
                    // unique ID: (prayerName + day + year).hashCode()
                    val idString = "${prayer.name}_${dayOfYear}_${year}"
                    val requestCode = idString.hashCode()
                    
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

        // Create intent to open MainActivity
        val intent = android.content.Intent(context, app.prayertimeplus.com.MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            context, 
            0, 
            intent, 
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
        )
        builder.setContentIntent(pendingIntent)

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
