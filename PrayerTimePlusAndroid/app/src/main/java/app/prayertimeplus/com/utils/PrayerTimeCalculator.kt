package app.prayertimeplus.com.utils

import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import kotlin.math.*

/**
 * Android implementation of Prayer Times calculation using standard astronomical formulas.
 * Based on the PrayTimes algorithm.
 */

enum class CalculationMethod(val displayName: String) {
    MWL("Muslim World League"),
    ISNA("Islamic Society of North America"),
    EGYPT("Egyptian General Authority of Survey"),
    MAKKAH("Umm al-Qura University, Makkah"),
    KARACHI("University of Islamic Sciences, Karachi"),
    TEHRAN("Institute of Geophysics, University of Tehran"),
    JAFARI("Shia Ithna-Ashari, Leva Institute, Qum"),
    FRANCE("Muslims of France"),
    RUSSIA("Spiritual Administration of Muslims of Russia"),
    INDONESIA("Kemenag Indonesia"),
    MALAYSIA("JAKIM Malaysia"),
    SINGAPORE("MUIS Singapore"),
    GULF("Gulf Region"),
    KUWAIT("Kuwait"),
    QATAR("Qatar"),
    TURKEY("Diyanet İşleri Başkanlığı, Turkey"),
    DUBAI("Dubai"),
    TUNISIA("Tunisia"),
    ALGERIA("Algeria"),
    MOROCCO("Morocco"),
    PORTUGAL("Comunidade Islamica de Lisboa"),
    JORDAN("Ministry of Awqaf, Jordan")
}

enum class JuristicMethod {
    STANDARD, // Shafi, Maliki, Hanbali
    HANAFI // Hanafi
}

enum class HighLatitudeRule {
    NONE,
    MIDDLE_OF_NIGHT,
    SEVENTH_OF_NIGHT,
    TWILIGHT_ANGLE
}

data class CalculationParameters(
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaInterval: Int = 0, // Minutes after Maghrib (if angle is 0)
    val maghribAngle: Double = 0.0, // 0 usually imports sunset, but some methods usage angle
    val maghribInterval: Int = 0, // Minutes after Sunset
    val method: CalculationMethod,
    val adjustments: Map<String, Int> = emptyMap()
)

object PrayerTimeCalculator {

    // -------------------------------------------------------------------------
    // Configuration
    // -------------------------------------------------------------------------
    
    // Kehati-hatian (iḥtiyāṭ) - Safety offset in minutes to ensure prayer times are not too early
    private val SAFETY_OFFSET = mapOf(
        "Fajr" to 2,
        "Sunrise" to 0,
        "Dhuhr" to 1,
        "Asr" to 1,
        "Maghrib" to 1,
        "Isha" to 2
    )

    fun getParameters(method: CalculationMethod): CalculationParameters {
        return when (method) {
            CalculationMethod.MWL -> CalculationParameters(18.0, 17.0, method = method)
            CalculationMethod.ISNA -> CalculationParameters(15.0, 15.0, method = method)
            CalculationMethod.EGYPT -> CalculationParameters(19.5, 17.5, method = method)
            CalculationMethod.MAKKAH -> CalculationParameters(18.5, 0.0, ishaInterval = 90, method = method) // Note: Ramadan isha is 120, checking date not implemented yet for simplicity
            CalculationMethod.KARACHI -> CalculationParameters(18.0, 18.0, method = method)
            CalculationMethod.TEHRAN -> CalculationParameters(17.7, 14.0, maghribAngle = 4.5, method = method)
            CalculationMethod.JAFARI -> CalculationParameters(16.0, 14.0, maghribAngle = 4.0, method = method)
            CalculationMethod.FRANCE -> CalculationParameters(12.0, 12.0, method = method)
            CalculationMethod.RUSSIA -> CalculationParameters(16.0, 15.0, method = method)
            CalculationMethod.INDONESIA -> CalculationParameters(20.0, 18.0, method = method)
            CalculationMethod.MALAYSIA -> CalculationParameters(20.0, 18.0, maghribInterval = 2, method = method)
            CalculationMethod.SINGAPORE -> CalculationParameters(20.0, 18.0, maghribInterval = 2, method = method)
            CalculationMethod.GULF -> CalculationParameters(19.5, 0.0, ishaInterval = 90, method = method)
            CalculationMethod.KUWAIT -> CalculationParameters(18.0, 17.5, method = method)
            CalculationMethod.QATAR -> CalculationParameters(18.0, 0.0, ishaInterval = 90, method = method)
            CalculationMethod.TURKEY -> CalculationParameters(18.0, 17.0, method = method)
            CalculationMethod.DUBAI -> CalculationParameters(18.2, 18.2, method = method)
            CalculationMethod.TUNISIA -> CalculationParameters(18.0, 18.0, method = method)
            CalculationMethod.ALGERIA -> CalculationParameters(18.0, 17.0, method = method)
            CalculationMethod.MOROCCO -> CalculationParameters(19.0, 17.0, method = method)
            CalculationMethod.PORTUGAL -> CalculationParameters(18.0, 0.0, ishaInterval = 77, maghribInterval = 3, method = method)
            CalculationMethod.JORDAN -> CalculationParameters(18.0, 18.0, maghribInterval = 5, method = method)
        }
    }

    // -------------------------------------------------------------------------
    // Main Calculation
    // -------------------------------------------------------------------------

    fun calculate(
        latitude: Double,
        longitude: Double,
        date: Calendar,
        method: CalculationMethod = CalculationMethod.MWL,
        juristic: JuristicMethod = JuristicMethod.STANDARD,
        highLatitudeRule: HighLatitudeRule = HighLatitudeRule.NONE
    ): Map<String, String> {

        val params = getParameters(method)
        
        // 1. Setup Date / Loop
        // We will match the JS "computeTimes" logic.
        // JS uses defaults: Fajr 5, Sunrise 6, Dhuhr 12, Asr 13, Sunset 18, Maghrib 18, Isha 18
        var times = mutableMapOf(
            "Fajr" to 5.0,
            "Sunrise" to 6.0,
            "Dhuhr" to 12.0,
            "Asr" to 13.0,
            "Sunset" to 18.0,
            "Maghrib" to 18.0,
            "Isha" to 18.0
        )

        // JDate Reference (days since J2000.0) for the start of the day (00:00 UTC? No, JS uses local date components to build UTC timestamp)
        // JS: this.utcTime = Date.UTC(date[0], date[1] - 1, date[2]);
        // JS: const D = this.utcTime / 864e5 - 10957.5 + ...
        
        // We need D corresponding to 00:00 of the given date in UTC?
        // Actually the JS takes the input date components (year, month, day) and treats them as UTC components for the base checking.
        // Let's replicate this.
        val year = date.get(Calendar.YEAR)
        val month = date.get(Calendar.MONTH) // 0-indexed in Java/Kotlin Calendar
        val day = date.get(Calendar.DAY_OF_MONTH)
        
        // Milliseconds for UTC midnight of that date
        val calendarUTC = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendarUTC.set(year, month, day, 0, 0, 0)
        calendarUTC.set(Calendar.MILLISECOND, 0)
        val utcTimeMillis = calendarUTC.timeInMillis
        
        // D_base = days since J2000.0
        // J2000.0 is 2451545.0 JD.
        // 1970 epoch is 2440587.5 JD.
        // Diff is 10957.5
        val D_base = utcTimeMillis / 86400000.0 - 10957.5 

        // 1 Iteration is default in JS
        val iterations = 1
        for (i in 0 until iterations) {
            times = processTimes(times, D_base, latitude, longitude, params, juristic).toMutableMap()
        }
        
        // Adjust High Latitudes (skip for now unless critical, JS has it in 'adjustHighLats')
        
        // Update Times (Maghrib/Isha/Dhuhr adjustments)
        times = updateTimes(times, params).toMutableMap()
        
        // Output Formatting
        // JS: Convert to local time
        // JS "convertTimes": time = time - lng/15. timestamp = utcTime + time * 36e5. round.
        
        // In our ViewModel we assumed the library returns local "HH:MM".
        // The JS library allows formatting to 24h string.
        // It uses: date = new Date(timestamp + (utcOffset)*6e4). toLocaleTimeString.
        
        // Our 'times' map currently holds values like 5.5 (5:30) but calculated effectively in "UTC-ish" context relative to the sun position logic which uses local time guess.
        
        // Wait, the sunPosition formula: this.value(time) / 24 - lng / 360
        // 'time' is hours passed in. 'lng' is longitude.
        // This calculates the sun position at that universal time?
        // D is effectively "Days since J2000 + fraction of day".
        // If 'time' is 12 (noon) and 'lng' is 0 (Greenwich), fraction is 0.5. Correct.
        // If 'time' is 12 (noon) and 'lng' is 180 (East), fraction is 0.5 - 0.5 = 0.
        // So 'time' represents "Local Solar Time" estimation passed into 'sunPosition'.
        // The result of 'computeTimes' is in strictly "Hours" (Local Solar Time? No).
        
        // Let's trace JS 'convertTimes':
        // const lng = this.settings.location[1];
        // for (let i in times) {
        //     const time = times[i] - lng / 15;
        //     const timestamp = this.utcTime + Math.floor(time * 36e5); 
        //     times[i] = this.roundTime(timestamp);
        // }
        // 'times[i]' comes out of 'processTimes'. 
        // 'angleTime' returns 'midDay + diff'. 'midDay' is '12 - eqt'. 
        // So these times are essentially "Local Mean Time" (LMT) + equation of time adjustments.
        // Subtracting 'lng / 15' converts LMT to GMT/UTC.
        // Then adding to 'utcTime' (midnight UTC of the day) gives the timestamp.
        
        val timezoneOffsetHours = date.timeZone.getOffset(date.timeInMillis) / 3600000.0
        
        val formatter = { timeHours: Double, prayerName: String ->
            // JS Logic: 
            // 1. time - lng/15 -> UTC Hours
            val timeUTC = timeHours - longitude / 15.0
            
            // 2. Add to base UTC date -> Timestamp
            // val timestamp = utcTimeMillis + (timeUTC * 3600000.0).toLong()
            
            // 3. Rounding (nearest minute)
            // round(timestamp / 60000) * 60000
            // We can just round the hours
            
            // 4. Timezone adjust
            // The timestamp is absolute time. To display, we wrap it in a Calendar with local timezone.
            // Or simpler: resultHours = timeUTC + timezoneOffsetHours
            
            var localHours = timeUTC + timezoneOffsetHours
            
            // Normalize
            while (localHours < 0) localHours += 24.0
            while (localHours >= 24) localHours -= 24.0
            
            // Rounding Strategy: Standard rounding + safety offset (matching iOS)
            var totalMinutes = round(localHours * 60).toInt()
            totalMinutes += SAFETY_OFFSET[prayerName] ?: 0
            
            val h = totalMinutes / 60
            val m = totalMinutes % 60
            
            // Format
            String.format("%02d:%02d", h % 24, m)
        }

        return mapOf(
            "Fajr" to formatter((times["Fajr"] ?: 0.0) + (params.adjustments["Fajr"] ?: 0) / 60.0, "Fajr"),
            "Sunrise" to formatter((times["Sunrise"] ?: 0.0) + (params.adjustments["Sunrise"] ?: 0) / 60.0, "Sunrise"),
            "Dhuhr" to formatter((times["Dhuhr"] ?: 0.0) + (params.adjustments["Dhuhr"] ?: 0) / 60.0, "Dhuhr"),
            "Asr" to formatter((times["Asr"] ?: 0.0) + (params.adjustments["Asr"] ?: 0) / 60.0, "Asr"),
            "Maghrib" to formatter((times["Maghrib"] ?: 0.0) + (params.adjustments["Maghrib"] ?: 0) / 60.0, "Maghrib"),
            "Isha" to formatter((times["Isha"] ?: 0.0) + (params.adjustments["Isha"] ?: 0) / 60.0, "Isha")
        )
    }

    private fun processTimes(
        times: Map<String, Double>,
        DBase: Double,
        lat: Double,
        lng: Double,
        params: CalculationParameters,
        juristic: JuristicMethod
    ): Map<String, Double> {
        // We need a helper to get sun position for a given time
        val getSun = { t: Double -> sunPosition(DBase, t, lng) }
        val getMidDay = { t: Double -> 
            val eqt = getSun(t).equationOfTime
            fixHour(12.0 - eqt)
        }
        val getAngleTime = { angle: Double, t: Double, dir: Int ->
            val decl = getSun(t).declination
            val mid = getMidDay(t)
            val top = -sin(dtr(angle)) - sin(dtr(lat)) * sin(dtr(decl))
            val bottom = cos(dtr(lat)) * cos(dtr(decl))
            val v = top / bottom
            
            val diff = if (abs(v) <= 1.0) rtd(acos(v)) / 15.0 else 0.0 // Handle non-event
            // If v > 1 (always visible/invisible), JS arccos returns NaN usually? 
            // The JS code doesn't explicitly handle NaN in angleTime but earlier check might catch.
            // We'll assume simple 0 diff if unreachable for now or handle NaN.
            
            mid + diff * dir
        }
        
        val getAsrAngle = { t: Double ->
            val factor = if (juristic == JuristicMethod.HANAFI) 2.0 else 1.0
            val decl = getSun(t).declination
            val angle = -rtd(atan(1.0 / (factor + tan(dtr(abs(lat - decl))))))
            angle
        }

        val newTimes = times.toMutableMap()
        newTimes["Fajr"] = getAngleTime(params.fajrAngle, times["Fajr"]!!, -1)
        newTimes["Sunrise"] = getAngleTime(0.833, times["Sunrise"]!!, -1)
        newTimes["Dhuhr"] = getMidDay(times["Dhuhr"]!!)
        newTimes["Asr"] = getAngleTime(getAsrAngle(times["Asr"]!!), times["Asr"]!!, 1) // direction 1 (afternoon)
        newTimes["Sunset"] = getAngleTime(0.833, times["Sunset"]!!, 1)
        
        // If Maghrib angle is 0, it means "Sunset" (Visual) not Geometric (0.0)
        if (params.maghribAngle == 0.0) {
            newTimes["Maghrib"] = newTimes["Sunset"]!!
        } else {
            newTimes["Maghrib"] = getAngleTime(params.maghribAngle, times["Maghrib"]!!, 1)
        }
        
        newTimes["Isha"] = getAngleTime(params.ishaAngle, times["Isha"]!!, 1)

        return newTimes
    }
    
    private fun updateTimes(times: MutableMap<String, Double>, params: CalculationParameters): Map<String, Double> {
        // Maghrib
        if (params.maghribAngle == 0.0 || params.method == CalculationMethod.INDONESIA) { 
             // Logic: If angle is used (params.maghribAngle != 0), it's calculated in processTimes.
             // If interval (min) is used, we add to Sunset.
             // JS: if (isMin(maghrib)) maghrib = sunset + val/60
             // In our structure, we use maghribInterval!=0 to imply interval mode usually, 
             // but `params.maghribAngle` might be 0.0 for methods that strictly usage minutes (like Makkah usually? No Makkah uses angle? No Defaults uses 1 min).
             // Let's rely on params.
             if (params.method == CalculationMethod.MWL || params.method == CalculationMethod.ISNA || params.method == CalculationMethod.KARACHI || params.method == CalculationMethod.JAFARI || params.method == CalculationMethod.TEHRAN) {
                 // These primarily use angles, so times["Maghrib"] from processTimes is correct.
             }
             
             // Special overrides or interval based:
             if (params.maghribInterval != 0) {
                 times["Maghrib"] = times["Sunset"]!! + params.maghribInterval / 60.0
             }
         }
         
         // Isha
         if (params.ishaAngle == 0.0) {
              times["Isha"] = times["Maghrib"]!! + params.ishaInterval / 60.0
         }
         
         // Dhuhr adjustment? JS adds 'dhuhr' settings (usually 0).
         
         return times
    }

    // -------------------------------------------------------------------------
    // Astronomical Formulas
    // -------------------------------------------------------------------------
    
    // Not needed: julianDate (JS does D calc directly)

    private data class SunPosition(val declination: Double, val equationOfTime: Double)

    private fun sunPosition(DBase: Double, time: Double, lng: Double): SunPosition {
        // JS: const D = this.utcTime / 864e5 - 10957.5 + this.value(time) / 24 - lng / 360;
        val D = DBase + time / 24.0 - lng / 360.0
        
        val g = fixAngle(357.529 + 0.98560028 * D)
        val q = fixAngle(280.459 + 0.98564736 * D)
        val L = fixAngle(q + 1.915 * sin(dtr(g)) + 0.020 * sin(dtr(2 * g)))
        val e = 23.439 - 0.00000036 * D
        
        val RA = rtd(atan2(cos(dtr(e)) * sin(dtr(L)), cos(dtr(L)))) / 15.0
        val ra = fixHour(RA)
        
        val decl = rtd(asin(sin(dtr(e)) * sin(dtr(L))))
        val eqt = q / 15.0 - ra
        
        return SunPosition(decl, eqt)
    }
    

    // -------------------------------------------------------------------------
    // Math Helpers
    // -------------------------------------------------------------------------

    private fun dtr(d: Double): Double = Math.toRadians(d)
    private fun rtd(r: Double): Double = Math.toDegrees(r)

    private fun fixAngle(a: Double): Double {
        var angle = a - 360.0 * floor(a / 360.0)
        if (angle < 0) angle += 360.0
        return angle
    }

    private fun fixHour(h: Double): Double {
        var hour = h - 24.0 * floor(h / 24.0)
        if (hour < 0) hour += 24.0
        return hour
    }
}
