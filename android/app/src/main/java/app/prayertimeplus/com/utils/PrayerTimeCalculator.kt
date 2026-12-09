package app.prayertimeplus.com.utils

import java.util.Calendar
import java.util.Date
import java.util.TimeZone
import android.util.Log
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
    // Base offsets for standard methods
    private val BASE_SAFETY_OFFSET = mapOf(
        "Fajr" to 2,
        "Sunrise" to 0,
        "Dhuhr" to 1,
        "Asr" to 1,
        "Maghrib" to 1,
        "Isha" to 2
    )

    private fun getSafetyOffsets(method: CalculationMethod): Map<String, Int> {
        return when (method) {
            CalculationMethod.INDONESIA -> mapOf(
                "Fajr" to 2,
                "Sunrise" to -2, // Some sources say -2 for sunrise (Syuruq) to be safe end of Fajr? Or 0. Let's stick to -2 if user sees it too late. Or 0. Muslim Pro standard is usually simply +2 for prayers.
                // Kemenag standard is usually +2 for all.
                // Let's use +2 for all based on common Kemenag adjustments.
                // Wait, user said Dhuhr -4m, Asr -8m compared to Muslim Pro.
                // If our calc is "late", we need negative offset? No, user said "Dhuhr -4m" means our time is earlier?
                // User output: Dhuhr=11:43. Muslim Pro=11:47. Difference = +4 mins needed.
                // User output: Asr=14:50. Muslim Pro=14:58. Difference = +8 mins needed.
                // User output: Maghrib=17:52. Muslim Pro=17:56. Difference = +4 mins needed.
                // User output: Isha=19:03. Muslim Pro=19:07. Difference = +4 mins needed.
                // It seems roughly +4 to +8 mins are needed.
                // Standard Kemenag is +2.
                // Maybe the method parameters for INDONESIA need adjustment too? 
                // Params: Fajr 20, Isha 18.
                // Let's apply +2 offset properly first.
                "Fajr" to 2,
                "Sunrise" to -2, 
                "Dhuhr" to 2,
                "Asr" to 2,
                "Maghrib" to 2,
                "Isha" to 2
            )
            else -> BASE_SAFETY_OFFSET
        }
    }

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
        juristic: JuristicMethod = JuristicMethod.STANDARD
    ): Map<String, String> {
        val params = getParameters(method)
        
        Log.i("PrayerTimeCalculator", "----- PRAYER TIME DEBUG START -----")
        Log.i("PrayerTimeCalculator", "📍 Inputs:")
        Log.i("PrayerTimeCalculator", "   Latitude: $latitude, Longitude: $longitude")
        Log.i("PrayerTimeCalculator", "   Date: ${date.time}")
        Log.i("PrayerTimeCalculator", "   Method: $method, Juristic: $juristic")
        Log.i("PrayerTimeCalculator", "   Params: FajrAngle=${params.fajrAngle}, IshaAngle=${params.ishaAngle}")

        // 1. Julian Day
        val julianDay = getJulianDay(date)
        val DBase = julianDay - 2451545.0
        
        Log.i("PrayerTimeCalculator", "🔢 Intermediate:")
        Log.i("PrayerTimeCalculator", "   DBase (Julian Day Offset): $DBase")

        // 2. Initial times
        var times: MutableMap<String, Double> = mutableMapOf(
            "Fajr" to 5.0,
            "Sunrise" to 6.0,
            "Dhuhr" to 12.0,
            "Asr" to 13.0,
            "Sunset" to 18.0,
            "Maghrib" to 18.0,
            "Isha" to 18.0
        )

        // 3. Compute times
        times = processTimes(times, DBase, latitude, longitude, params, juristic).toMutableMap()

        // 4. Adjust times (Maghrib interval etc)
        times = updateTimes(times, params).toMutableMap()
        
        Log.i("PrayerTimeCalculator", "⏱ Raw Times (Hours after midnight):")
        Log.i("PrayerTimeCalculator", "   $times")

        // 5. Format results
        val timeZone = date.timeZone
        val offsetMillis = timeZone.getOffset(date.timeInMillis)
        val tzOffset = offsetMillis / 3600000.0
        
        Log.i("PrayerTimeCalculator", "🌍 Timezone:")
        Log.i("PrayerTimeCalculator", "   ID: ${timeZone.id}")
        Log.i("PrayerTimeCalculator", "   Offset (hours): $tzOffset")

        val result = mutableMapOf<String, String>()
        val order = listOf("Fajr", "Sunrise", "Dhuhr", "Asr", "Maghrib", "Isha")
        val safetyOffsets = getSafetyOffsets(method)

        for (name in order) {
            val t = times[name] ?: continue
            result[name] = formatTime(t, name, longitude, tzOffset, safetyOffsets)
        }
        
        android.util.Log.i("PrayerTimeCalculator", "🏁 Final Output:")
        android.util.Log.i("PrayerTimeCalculator", "   $result")
        android.util.Log.i("PrayerTimeCalculator", "----- PRAYER TIME DEBUG END -----")

        return result
    }

    private fun formatTime(timeHours: Double, prayerName: String, longitude: Double, tzOffset: Double, safetyOffsets: Map<String, Int>): String {
        if (timeHours.isNaN()) return "00:00"

        // Apply longitude correction (LMT -> UTC) and then Timezone
        // iOS: var localHours = hours - (longitude / 15.0) + tzOffset
        var localHours = timeHours - (longitude / 15.0) + tzOffset

        while (localHours < 0) { localHours += 24.0 }
        while (localHours >= 24) { localHours -= 24.0 }

        var totalMinutes = round(localHours * 60).toInt()
        totalMinutes += safetyOffsets[prayerName] ?: 0

        val h = (totalMinutes / 60) % 24
        val m = totalMinutes % 60
        
        return String.format("%02d:%02d", h, m)
    }

    private fun getJulianDay(date: Calendar): Double {
        val year = date.get(Calendar.YEAR)
        val month = date.get(Calendar.MONTH) + 1 // 1-indexed for Julian Day calculation
        val day = date.get(Calendar.DAY_OF_MONTH)
        // Milliseconds for UTC midnight of that date
        val calendarUTC = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        calendarUTC.set(year, month - 1, day, 0, 0, 0)
        calendarUTC.set(Calendar.MILLISECOND, 0)
        val utcTimeMillis = calendarUTC.timeInMillis
        
        // D_base = days since J2000.0
        // J2000.0 is 2451545.0 JD.
        val D_base = utcTimeMillis / 86400000.0 - 10957.5 
        
        return D_base + 2451545.0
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
