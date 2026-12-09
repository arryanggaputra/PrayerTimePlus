package app.prayertimeplus.com.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.prayertimeplus.com.ui.PrayerItem
import app.prayertimeplus.com.utils.CalculationMethod
import app.prayertimeplus.com.utils.JuristicMethod
import app.prayertimeplus.com.utils.PrayerNotificationManager
import app.prayertimeplus.com.utils.PrayerPreferences
import app.prayertimeplus.com.utils.PrayerTimeCalculator
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            android.util.Log.i("BootReceiver", "Boot completed, rescheduling prayer notifications...")
            
            // Re-schedule for 10 days
            reschedulePrayers(context)
        }
    }

    private fun reschedulePrayers(context: Context) {
        val lat = PrayerPreferences.getLatitude(context)
        val lon = PrayerPreferences.getLongitude(context)
        
        if (lat == 0.0 && lon == 0.0) return

        val calcMethodStr = PrayerPreferences.getCalculationMethod(context)
        val juristicStr = PrayerPreferences.getJuristicMethod(context)
        
        val calcMethod = try {
             CalculationMethod.valueOf(calcMethodStr)
        } catch (e: Exception) {
             CalculationMethod.MWL
        }

        val juristicMethod = try {
             JuristicMethod.valueOf(juristicStr)
        } catch (e: Exception) {
             JuristicMethod.STANDARD
        }
        
        // Resolve timezone
        val storedTzId = PrayerPreferences.getTimeZoneId(context)
        val effectiveTimeZone = if (storedTzId != null) TimeZone.getTimeZone(storedTzId) else TimeZone.getDefault()
        
        // Loop for 10 days
        for (i in 0 until 10) {
            val calendar = Calendar.getInstance(effectiveTimeZone)
            calendar.add(Calendar.DAY_OF_YEAR, i)
            
            val rawMap = PrayerTimeCalculator.calculate(
                lat,
                lon,
                calendar,
                calcMethod,
                juristicMethod
            )
            
            if (rawMap.isNotEmpty()) {
                val order = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
                val listItems = order.mapNotNull { name ->
                    val rawTime = rawMap[name]
                    if (rawTime == null) null else {
                        val correctedTime = applyCorrection(context, rawTime, name)
                        PrayerItem(name = name, timeText = correctedTime)
                    }
                }
                
                PrayerNotificationManager.schedulePrayerNotificationsForDate(context, listItems, calendar)
            }
        }
    }

    private fun applyCorrection(context: Context, originalTime: String, prayerName: String): String {
        try {
            val parts = originalTime.split(":")
            if (parts.size != 2) return originalTime

            val hour = parts[0].toInt()
            val minute = parts[1].toInt()

            val correction = PrayerPreferences.getCorrection(context, prayerName)
            if (correction == 0) return originalTime

            val cal = Calendar.getInstance()
            cal.set(Calendar.HOUR_OF_DAY, hour)
            cal.set(Calendar.MINUTE, minute)
            cal.add(Calendar.MINUTE, correction)

            val newHour = cal.get(Calendar.HOUR_OF_DAY)
            val newMinute = cal.get(Calendar.MINUTE)

            return String.format(Locale.getDefault(), "%02d:%02d", newHour, newMinute)
        } catch (e: Exception) {
            return originalTime
        }
    }
}
