package riiwa.shalattime.app.data

import org.junit.Assert.*
import org.junit.Test

class ZakatEngineTest {

    @Test
    fun `gold nisab is 85 grams times price`() {
        assertEquals(85_000_000L, ZakatEngine.nisabGold(1_000_000L))
        assertEquals(119_000_000L, ZakatEngine.nisabSilver(200_000L))
    }

    @Test
    fun `Shafii zakat due at gold nisab at 2_5 percent`() {
        val r = ZakatEngine.calcMaal(
            wealth = 100_000_000L, goldPricePerGram = 1_000_000L,
            silverPricePerGram = 20_000L, madhhab = ZakatEngine.Madhhab.SHAFII
        )
        assertEquals(85_000_000L, r.nisabGold)
        assertEquals(11_900_000L, r.nisabSilver)
        assertEquals(85_000_000L, r.nisabUsed)
        assertTrue(r.due)
        assertEquals(2_500_000L, r.zakat)
    }

    @Test
    fun `below nisab nothing is due`() {
        val r = ZakatEngine.calcMaal(
            wealth = 84_999_999L, goldPricePerGram = 1_000_000L,
            silverPricePerGram = 20_000L
        )
        assertFalse(r.due)
        assertEquals(0L, r.zakat)
    }

    @Test
    fun `Hanafi uses the lower of the two nisabs`() {
        // Wealth 50m is above the silver nisab (11.9m) but below gold (85m):
        // Shafii says not due, Hanafi says due.
        val wealth = 50_000_000L
        val shafii = ZakatEngine.calcMaal(wealth, 1_000_000L, 20_000L, ZakatEngine.Madhhab.SHAFII)
        val hanafi = ZakatEngine.calcMaal(wealth, 1_000_000L, 20_000L, ZakatEngine.Madhhab.HANAFI)
        assertFalse(shafii.due)
        assertTrue(hanafi.due)
        assertEquals(11_900_000L, hanafi.nisabUsed)
        assertEquals(1_250_000L, hanafi.zakat)
    }

    @Test
    fun `no price means no nisab and nothing due`() {
        val r = ZakatEngine.calcMaal(wealth = 100_000_000L, goldPricePerGram = 0L, silverPricePerGram = 0L)
        assertEquals(0L, r.nisabUsed)
        assertFalse(r.due)
    }

    @Test
    fun `fitrah is 2_5 kg per person times rice price`() {
        val r = ZakatEngine.calcFitrah(people = 4L, ricePricePerKg = 15_000L)
        assertEquals(10.0, r.kgTotal, 0.001)
        assertEquals(150_000L, r.total)
    }
}
