package riiwa.shalattime.app.data

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/**
 * Advanced calculation parameters (0.0.7): the pure CalcParams →
 * engine mapping. Proves the advanced Settings values actually change
 * the computed times — and that the Sihat preset reproduces the
 * original's Grobogan times for Dec 29, 2026.
 */
class CalcParamsTest {

    private val tz = TimeZone.getTimeZone("Asia/Jakarta")

    private fun date(): Calendar = Calendar.getInstance(tz).apply {
        set(2026, Calendar.DECEMBER, 29, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }

    /** Sihat Kemenag: 19.5°/17.5° + the original's tune as offsets. */
    private fun sihatParams() = DayTimes.CalcParams(
        fajrAngle = 19.5, ishaAngle = 17.5, asrFactor = 1,
        maghribMinutes = 0, maghribAngle = 0.833, maghribMode = "time",
        ishaMinutes = 0, ishaMode = "angle", highLat = "none",
        fajrOffset = 0, sunriseOffset = -3, dhuhrOffset = 3,
        asrOffset = 2, maghribOffset = 3, ishaOffset = 4
    )

    private fun minutesSinceMidnight(millis: Long): Int {
        val c = Calendar.getInstance(tz).apply { timeInMillis = millis }
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }

    @Test
    fun `changed Fajr angle moves Fajr`() {
        val a = DayTimes.createCalculator(sihatParams()).calculate(-7.02, 110.92, date())
        val b = DayTimes.createCalculator(sihatParams().copy(fajrAngle = 20.0))
            .calculate(-7.02, 110.92, date())
        // A steeper angle = earlier Fajr, by at least a minute.
        assertTrue(b.fajr < a.fajr)
        assertTrue(a.fajr - b.fajr >= 60_000L)
        // Nothing else moves.
        assertEquals(a.sunrise, b.sunrise)
        assertEquals(a.dhuhr, b.dhuhr)
        assertEquals(a.isha, b.isha)
    }

    @Test
    fun `changed Isha angle moves Isha only`() {
        val a = DayTimes.createCalculator(sihatParams()).calculate(-7.02, 110.92, date())
        val b = DayTimes.createCalculator(sihatParams().copy(ishaAngle = 18.0))
            .calculate(-7.02, 110.92, date())
        assertTrue(b.isha > a.isha)
        assertEquals(a.fajr, b.fajr)
        assertEquals(a.maghrib, b.maghrib)
    }

    @Test
    fun `Maghrib minutes shift Maghrib by exactly that many minutes`() {
        val a = DayTimes.createCalculator(sihatParams()).calculate(-7.02, 110.92, date())
        val b = DayTimes.createCalculator(sihatParams().copy(maghribMinutes = 10))
            .calculate(-7.02, 110.92, date())
        assertEquals(10 * 60_000L, b.maghrib - a.maghrib)
        assertEquals(a.isha, b.isha) // angle-based Isha is independent of Maghrib
    }

    @Test
    fun `time-based Isha is Maghrib plus the given minutes`() {
        // Zero the offsets: the engine adds ishaOffset to Isha and
        // maghribOffset to Maghrib after the Maghrib + minutes rule,
        // so with the Sihat tune (isha +4, maghrib +3) the raw gap
        // would be 91 minutes, not 90.
        val t = DayTimes.createCalculator(
            sihatParams().copy(ishaMode = "time", ishaMinutes = 90, ishaOffset = 0, maghribOffset = 0)
        ).calculate(-7.02, 110.92, date())
        assertEquals(90 * 60_000L, t.isha - t.maghrib)
    }

    @Test
    fun `angle-based Maghrib moves Maghrib off sunset`() {
        val a = DayTimes.createCalculator(sihatParams()).calculate(-7.02, 110.92, date())
        val b = DayTimes.createCalculator(
            sihatParams().copy(maghribMode = "angle", maghribAngle = 2.0)
        ).calculate(-7.02, 110.92, date())
        assertTrue(b.maghrib > a.maghrib) // 2° below horizon is later than sunset
    }

    @Test
    fun `high-latitude adjustment is a no-op near the equator`() {
        val base = DayTimes.createCalculator(sihatParams()).calculate(-7.02, 110.92, date())
        for (hl in listOf("middle", "seventh", "angle")) {
            val t = DayTimes.createCalculator(sihatParams().copy(highLat = hl))
                .calculate(-7.02, 110.92, date())
            assertEquals("highLat=$hl fajr", base.fajr, t.fajr)
            assertEquals("highLat=$hl isha", base.isha, t.isha)
            assertEquals("highLat=$hl maghrib", base.maghrib, t.maghrib)
        }
    }

    @Test
    fun `Sihat preset reproduces the original Grobogan times within 2 minutes`() {
        // Reference (original APK, Kecamatan Grobogan, Dec 29 2026):
        // Subuh 03:59, Terbit 05:19, Zuhur 11:41, Asar 15:07,
        // Magrib 17:57, Isya 19:12.
        val t = DayTimes.createCalculator(sihatParams()).calculate(-7.02, 110.92, date())
        fun within(actual: Long, expectedMinutes: Int) {
            val diff = kotlin.math.abs(minutesSinceMidnight(actual) - expectedMinutes)
            assertTrue("expected ~$expectedMinutes, got ${minutesSinceMidnight(actual)}", diff <= 2)
        }
        within(t.fajr, 3 * 60 + 59)
        within(t.sunrise, 5 * 60 + 19)
        within(t.dhuhr, 11 * 60 + 41)
        within(t.asr, 15 * 60 + 7)
        within(t.maghrib, 17 * 60 + 57)
        within(t.isha, 19 * 60 + 12)
    }
}
