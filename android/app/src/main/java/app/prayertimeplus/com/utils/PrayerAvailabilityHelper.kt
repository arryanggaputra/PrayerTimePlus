package app.prayertimeplus.com.utils

import java.util.*

/**
 * Utility functions for prayer time availability logic
 */
object PrayerAvailabilityHelper {
    
    /**
     * Check if a prayer time has passed or is current
     */
    fun isPrayerAvailable(prayerTime: String, currentTime: Date = Date()): Boolean {
        val prayerMinutes = timeToMinutes(prayerTime)
        val currentMinutes = timeToMinutes(currentTime)
        return prayerMinutes <= currentMinutes
    }
    
    /**
     * Get the currently active prayer from a list
     */
    fun getCurrentPrayer(prayers: List<Pair<String, String>>, currentTime: Date = Date()): Pair<String, String>? {
        val currentMinutes = timeToMinutes(currentTime)
        
        // Find the last prayer that has passed
        val foundIndex = prayers.indexOfLast { (_, time) ->
            timeToMinutes(time) <= currentMinutes
        }
        
        // If no prayer has passed (early morning before Fajr), return Isha (last prayer)
        return if (foundIndex == -1 && prayers.isNotEmpty()) {
            prayers.last()
        } else if (foundIndex >= 0) {
            prayers[foundIndex]
        } else {
            null
        }
    }
    
    /**
     * Check if a prayer can be toggled (not Sunrise, and time has passed)
     */
    fun canTogglePrayer(prayerName: String, prayerTime: String, currentTime: Date = Date()): Boolean {
        // Sunrise is never toggleable
        if (prayerName.lowercase(Locale.getDefault()) == "sunrise") {
            return false
        }
        
        // Only allow toggling if prayer time has passed or is current
        return isPrayerAvailable(prayerTime, currentTime)
    }
    
    /**
     * Convert time string "HH:mm" to minutes since midnight
     */
    fun timeToMinutes(timeString: String): Int {
        val parts = timeString.split(":")
        val hours = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val minutes = parts.getOrNull(1)?.toIntOrNull() ?: 0
        return hours * 60 + minutes
    }
    
    /**
     * Convert Date to minutes since midnight
     */
    fun timeToMinutes(date: Date): Int {
        val calendar = Calendar.getInstance()
        calendar.time = date
        val hours = calendar.get(Calendar.HOUR_OF_DAY)
        val minutes = calendar.get(Calendar.MINUTE)
        return hours * 60 + minutes
    }
    
    /**
     * Check if a prayer time has passed (strictly past, not current)
     */
    fun hasPrayerPassed(prayerTime: String, currentTime: Date = Date()): Boolean {
        val prayerMinutes = timeToMinutes(prayerTime)
        val currentMinutes = timeToMinutes(currentTime)
        return prayerMinutes < currentMinutes
    }
}
