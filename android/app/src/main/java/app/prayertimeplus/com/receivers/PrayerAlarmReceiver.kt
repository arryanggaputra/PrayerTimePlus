package app.prayertimeplus.com.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import app.prayertimeplus.com.utils.PrayerNotificationManager

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra("PRAYER_NAME") ?: "Prayer"
        val prayerTime = intent.getStringExtra("PRAYER_TIME") ?: ""
        
        Log.i("PrayerAlarmReceiver", "Alarm received for $prayerName at $prayerTime")
        
        PrayerNotificationManager.showNotification(
            context, 
            "$prayerName Time", 
            "It is now time for $prayerName ($prayerTime)"
        )
    }
}
