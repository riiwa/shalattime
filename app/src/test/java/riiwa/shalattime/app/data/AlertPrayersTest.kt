package riiwa.shalattime.app.data

import org.junit.Assert.*
import org.junit.Test

/**
 * "Alert notification" multi-select dialog (0.0.7): the default set is
 * the single source of truth — the dialog writes it, the per-prayer
 * screen reads it through effectiveAlertEnabled, and the alarm
 * scheduler reads it through scheduledPrayers.
 */
class AlertPrayersTest {

    @Test
    fun `defaults match the original exactly`() {
        // Original default_solat {1,2,4,6,7,8} = Subuh, Terbit, Zuhur,
        // Asar, Magrib, Isya; Imsak, Duha, Jumat unchecked.
        assertEquals(
            setOf(
                Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR,
                Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA
            ),
            AlertPrayers.DEFAULTS
        )
        assertFalse(Prayer.IMSAK in AlertPrayers.DEFAULTS)
        assertFalse(Prayer.DUHA in AlertPrayers.DEFAULTS)
        assertFalse(Prayer.JUMUAH in AlertPrayers.DEFAULTS)
    }

    @Test
    fun `parse and toCsv round-trip in stable dialog order`() {
        val set = setOf(Prayer.ISHA, Prayer.FAJR, Prayer.MAGHRIB)
        assertEquals("FAJR,MAGHRIB,ISHA", AlertPrayers.toCsv(set))
        assertEquals(set, AlertPrayers.parse(AlertPrayers.toCsv(set)))
        assertEquals(AlertPrayers.DEFAULTS, AlertPrayers.parse(AlertPrayers.toCsv(AlertPrayers.DEFAULTS)))
        assertTrue(AlertPrayers.parse("FAJR,BOGUS,ISHA").contains(Prayer.FAJR))
        assertTrue(AlertPrayers.parse("FAJR,BOGUS,ISHA").contains(Prayer.ISHA))
        assertTrue(AlertPrayers.parse(null).isEmpty())
        assertTrue(AlertPrayers.parse("").isEmpty())
    }

    @Test
    fun `effective follows the set when using defaults, the stored flag otherwise`() {
        val set = AlertPrayers.DEFAULTS
        assertTrue(AlertPrayers.effectiveAlertEnabled(Prayer.FAJR, true, false, set))
        assertFalse(AlertPrayers.effectiveAlertEnabled(Prayer.IMSAK, true, true, set))
        assertFalse(AlertPrayers.effectiveAlertEnabled(Prayer.DUHA, true, true, set))
        assertFalse(AlertPrayers.effectiveAlertEnabled(Prayer.FAJR, false, false, set))
        assertTrue(AlertPrayers.effectiveAlertEnabled(Prayer.FAJR, false, true, set))
    }

    @Test
    fun `Jumuah is looked up as itself - Friday alerts only if Jumat is checked`() {
        val set = AlertPrayers.DEFAULTS
        assertFalse(AlertPrayers.effectiveAlertEnabled(Prayer.JUMUAH, true, true, set))
        val withJumuah = set + Prayer.JUMUAH - Prayer.DHUHR
        assertTrue(AlertPrayers.effectiveAlertEnabled(Prayer.JUMUAH, true, false, withJumuah))
        assertFalse(AlertPrayers.effectiveAlertEnabled(Prayer.DHUHR, true, false, withJumuah))
    }

    @Test
    fun `the selection drives which prayers are scheduled for alerts`() {
        val effective: (Prayer) -> Boolean = { p ->
            AlertPrayers.effectiveAlertEnabled(p, true, false, AlertPrayers.DEFAULTS)
        }
        assertEquals(
            listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA),
            AlertPrayers.scheduledPrayers(false, effective)
        )
        // Friday with showJumuah=true: Jumuah replaces Dhuhr — and Jumat
        // is unchecked by default, so the Friday slot does NOT alert.
        assertEquals(
            listOf(Prayer.FAJR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA),
            AlertPrayers.scheduledPrayers(true, effective)
        )
        // Checking Jumat in the dialog adds the Friday alarm.
        val withJumuah: (Prayer) -> Boolean = { p ->
            AlertPrayers.effectiveAlertEnabled(p, true, false, AlertPrayers.DEFAULTS + Prayer.JUMUAH)
        }
        assertEquals(
            listOf(Prayer.FAJR, Prayer.JUMUAH, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA),
            AlertPrayers.scheduledPrayers(true, withJumuah)
        )
        // Unchecking everything schedules nothing.
        assertTrue(AlertPrayers.scheduledPrayers(false) { false }.isEmpty())
    }

    @Test
    fun `showJumuah OFF means Friday shows DHUHR for alerts`() {
        val effective: (Prayer) -> Boolean = { p ->
            AlertPrayers.effectiveAlertEnabled(p, true, false, AlertPrayers.DEFAULTS)
        }
        // effectiveIsFriday = false (showJumuah OFF): Friday shows DHUHR,
        // and Dhuhr is checked by default, so the alert fires.
        assertEquals(
            listOf(Prayer.FAJR, Prayer.DHUHR, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA),
            AlertPrayers.scheduledPrayers(false, effective)
        )
    }
}
