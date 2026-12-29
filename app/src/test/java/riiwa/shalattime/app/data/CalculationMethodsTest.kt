package riiwa.shalattime.app.data

import org.junit.Assert.*
import org.junit.Test

/**
 * Calculation methods (0.0.5): one table, used by the offline engine
 * (angles), the online path (Aladhan ids), and the Settings selector.
 * The jump bug was the angles living in two places with listeners
 * that fired on programmatic changes; the table + fromUser guard
 * replace that.
 */
class CalculationMethodsTest {

    @Test
    fun `Kemenag is 20 and 18, Aladhan method 20`() {
        val m = CalculationMethods.forKey("kemenag")
        assertEquals(20.0, m.fajrAngle, 0.0)
        assertEquals(18.0, m.ishaAngle, 0.0)
        assertEquals(20, m.aladhanId)
    }

    @Test
    fun `Sihat is 18 and 18 and uses the offline delta`() {
        val m = CalculationMethods.forKey("sihat")
        assertEquals(18.0, m.fajrAngle, 0.0)
        assertEquals(18.0, m.ishaAngle, 0.0)
        assertEquals(20, m.aladhanId)
        assertTrue(CalculationMethods.usesOfflineDelta("sihat"))
    }

    @Test
    fun `MWL ISNA Egypt Karachi MUIS angles and Aladhan ids`() {
        assertEquals(18.0, CalculationMethods.forKey("mwl").fajrAngle, 0.0)
        assertEquals(17.0, CalculationMethods.forKey("mwl").ishaAngle, 0.0)
        assertEquals(3, CalculationMethods.forKey("mwl").aladhanId)
        assertEquals(15.0, CalculationMethods.forKey("isna").fajrAngle, 0.0)
        assertEquals(15.0, CalculationMethods.forKey("isna").ishaAngle, 0.0)
        assertEquals(2, CalculationMethods.forKey("isna").aladhanId)
        assertEquals(19.5, CalculationMethods.forKey("egypt").fajrAngle, 0.0)
        assertEquals(17.5, CalculationMethods.forKey("egypt").ishaAngle, 0.0)
        assertEquals(5, CalculationMethods.forKey("egypt").aladhanId)
        assertEquals(18.0, CalculationMethods.forKey("karachi").fajrAngle, 0.0)
        assertEquals(18.0, CalculationMethods.forKey("karachi").ishaAngle, 0.0)
        assertEquals(1, CalculationMethods.forKey("karachi").aladhanId)
        assertEquals(20.0, CalculationMethods.forKey("muis").fajrAngle, 0.0)
        assertEquals(18.0, CalculationMethods.forKey("muis").ishaAngle, 0.0)
        assertEquals(11, CalculationMethods.forKey("muis").aladhanId)
    }

    @Test
    fun `named methods do not use the offline delta, custom does`() {
        for (key in listOf("kemenag", "mwl", "isna", "egypt", "karachi", "muis")) {
            assertFalse(key, CalculationMethods.usesOfflineDelta(key))
        }
        assertTrue(CalculationMethods.usesOfflineDelta("custom"))
    }

    @Test
    fun `unknown key falls back to Kemenag, keys are unique`() {
        assertEquals("kemenag", CalculationMethods.forKey("bogus").key)
        assertEquals("kemenag", CalculationMethods.forKey(null).key)
        val keys = CalculationMethods.METHODS.map { it.key }
        assertEquals(keys.size, keys.toSet().size)
        assertEquals(8, keys.size)
    }
}
