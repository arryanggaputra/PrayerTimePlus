package app.prayertimeplus.com.utils

import android.content.Context
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

/**
 * Manages prayer completion logs with offline-first storage
 * Storage format: {"2026-01-24": {"Fajr": true, "Dhuhr": false, ...}}
 */
class PrayerLogManager(private val context: Context) {
    
    companion object {
        private const val STORAGE_KEY = "prayer_logs"
    }
    
    private val prefs = PrayerPreferences
    
    // MARK: - Data Structure
    // Storage format: [dateString: [prayerName: isCompleted]]
    
    private fun loadLogs(): Map<String, Map<String, Boolean>> {
        val jsonString = prefs.getPrayerLogs(context)
        if (jsonString.isEmpty()) return emptyMap()
        
        return try {
            val result = mutableMapOf<String, Map<String, Boolean>>()
            val json = JSONObject(jsonString)
            
            json.keys().forEach { dateKey ->
                val dayObj = json.getJSONObject(dateKey)
                val dayMap = mutableMapOf<String, Boolean>()
                
                dayObj.keys().forEach { prayerKey ->
                    dayMap[prayerKey] = dayObj.getBoolean(prayerKey)
                }
                
                result[dateKey] = dayMap
            }
            
            result
        } catch (e: Exception) {
            emptyMap()
        }
    }
    
    private fun saveLogs(logs: Map<String, Map<String, Boolean>>) {
        try {
            val json = JSONObject()
            
            logs.forEach { (dateKey, dayMap) ->
                val dayObj = JSONObject()
                dayMap.forEach { (prayerKey, isCompleted) ->
                    dayObj.put(prayerKey, isCompleted)
                }
                json.put(dateKey, dayObj)
            }
            
            prefs.savePrayerLogs(context, json.toString())
        } catch (e: Exception) {
            // Log error but don't crash
        }
    }
    
    // MARK: - Public Methods
    
    /**
     * Check if a prayer is completed for a specific date
     */
    fun isCompleted(prayer: String, date: Date = Date()): Boolean {
        val dateKey = dateString(date)
        val logs = loadLogs()
        return logs[dateKey]?.get(prayer) ?: false
    }
    
    /**
     * Toggle completion status for a prayer on a specific date
     */
    fun toggleCompletion(prayer: String, date: Date = Date()) {
        val dateKey = dateString(date)
        val logs = loadLogs().toMutableMap()
        
        // Initialize date entry if needed
        if (!logs.containsKey(dateKey)) {
            logs[dateKey] = emptyMap()
        }
        
        // Toggle the prayer status
        val dayMap = logs[dateKey]!!.toMutableMap()
        val currentStatus = dayMap[prayer] ?: false
        dayMap[prayer] = !currentStatus
        logs[dateKey] = dayMap
        
        saveLogs(logs)
    }
    
    /**
     * Get completion count for a specific date
     */
    fun getCompletionCount(date: Date = Date()): Int {
        val dateKey = dateString(date)
        val logs = loadLogs()
        val dayLogs = logs[dateKey] ?: return 0
        return dayLogs.values.count { it }
    }
    
    /**
     * Get all completions for a specific date
     */
    fun getCompletions(date: Date = Date()): Map<String, Boolean> {
        val dateKey = dateString(date)
        val logs = loadLogs()
        return logs[dateKey] ?: emptyMap()
    }
    
    // MARK: - Helpers
    
    private fun dateString(date: Date): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        formatter.timeZone = TimeZone.getDefault()
        return formatter.format(date)
    }
    
    // MARK: - Cleanup (Optional)
    
    /**
     * Remove logs older than specified days (for privacy/storage management)
     */
    fun cleanupOldLogs(olderThanDays: Int = 90) {
        val logs = loadLogs().toMutableMap()
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_MONTH, -olderThanDays)
        val cutoffDate = calendar.time
        val cutoffKey = dateString(cutoffDate)
        
        val filtered = logs.filterKeys { dateKey ->
            dateKey >= cutoffKey
        }
        
        saveLogs(filtered)
    }
}
