package app.prayertimeplus.com.utils

import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.*

class PrayerTimeCalculatorTest {

    @Test
    fun testJakartaCalculation() {
        // Test Data for Jakarta, Indonesia
        // Lat: -6.1751, Lon: 106.8650
        // Date: Jan 10, 2026
        // Method: Indonesia (Sihat Kemenag) => Fajr 20, Isha 18, Maghrib +1 check
        
        val lat = -6.1751
        val lon = 106.8650
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Jakarta"))
        cal.set(2026, Calendar.JANUARY, 10)
        
        val method = CalculationMethod.INDONESIA
        val result = PrayerTimeCalculator.calculate(lat, lon, cal, method)
        
        println("Jakarta 10 Jan 2026 (Indonesia Method): $result")
        
        // Basic assertion - check for keys
        assertTrue(result.containsKey("Fajr"))
        assertTrue(result.containsKey("Sunrise"))
        assertTrue(result.containsKey("Maghrib"))
        
        // Sanity check times (approximate)
        // Fajr ~ 04:something
        assertTrue(result["Fajr"]!!.startsWith("04:"))
        // Maghrib ~ 18:something
        assertTrue(result["Maghrib"]!!.startsWith("18:"))
    }
    
    @Test
    fun testMeccaCalculation() {
        // Lat: 21.4225, Lon: 39.8262
        // Method: Umm Al Qura
        
        val lat = 21.4225
        val lon = 39.8262
        val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh"))
        cal.set(2026, Calendar.JANUARY, 10)
        
        val method = CalculationMethod.MAKKAH
        val result = PrayerTimeCalculator.calculate(lat, lon, cal, method)
        
        println("Mecca 10 Jan 2026 (Umm Al Qura): $result")
        
        assertTrue(result.containsKey("Fajr"))
    }
}
