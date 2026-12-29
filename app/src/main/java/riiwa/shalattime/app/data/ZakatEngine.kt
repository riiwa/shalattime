package riiwa.shalattime.app.data

/**
 * Pure zakat engine (no Android dependencies — unit-tested).
 *
 * Port of the rules in mihrab-phone's `lib/zakat/zakat_engine.dart`
 * (Mihrab Waqf Source-Available License — reference only, reimplemented
 * here in Kotlin; no code copied) + the Muslim-App baseline
 * (nisab = gold price × 85, zakat = wealth × 2.5%).
 *
 * Constants (religious/legal facts, not IP): gold nisab 85 g, silver
 * nisab 595 g, rate 2.5%. Rules table is data-driven: each madhhab names
 * its nisab basis. Default for Indonesia: Shafii, gold basis.
 *
 * Scope note: the UI collects one total-wealth figure, not per-class
 * amounts (cash / gold / silver separately), so the per-class ratio
 * tests collapse: Shafii/Maliki/Hanbali test the total against the gold
 * nisab; Hanafi pools all wealth and tests against the lower of the two
 * nisabs (the position that benefits recipients). Debts, hawl, karat
 * adjustment and worn-jewellery rules from the mihrab-phone engine are
 * NOT implemented — they need per-class inputs this UI does not collect.
 *
 * Fitrah is separate: 1 sha' ≈ 2.5–2.7 kg of staple food (rice) per
 * person (Shafii position); the Indonesian MUI convention uses 2.5 kg.
 * No fitrah formula was found in either reference repo; the constant
 * comes from the fiqh position, stated in-app.
 */
object ZakatEngine {

    const val GOLD_NISAB_GRAMS = 85.0
    const val SILVER_NISAB_GRAMS = 595.0
    const val ZAKAT_RATE = 0.025 // 2.5%

    /** 1 sha' of rice, kg per person (MUI: 2.5 kg; Shafii range 2.5–2.7). */
    const val FITRAH_KG_PER_PERSON = 2.5

    enum class NisabBasis { GOLD, SILVER, LOWER_OF_TWO }

    enum class Madhhab(val basis: NisabBasis) {
        SHAFII(NisabBasis.GOLD),
        MALIKI(NisabBasis.GOLD),
        HANBALI(NisabBasis.GOLD),
        HANAFI(NisabBasis.LOWER_OF_TWO)
    }

    data class MaalResult(
        val nisabGold: Long,
        val nisabSilver: Long,
        val nisabUsed: Long,
        val wealth: Long,
        val due: Boolean,
        /** 2.5% of wealth when due, else 0. */
        val zakat: Long
    )

    data class FitrahResult(
        val people: Long,
        val kgTotal: Double,
        val pricePerKg: Long,
        val total: Long
    )

    fun nisabGold(goldPricePerGram: Long): Long =
        (GOLD_NISAB_GRAMS * goldPricePerGram).toLong()

    fun nisabSilver(silverPricePerGram: Long): Long =
        (SILVER_NISAB_GRAMS * silverPricePerGram).toLong()

    fun calcMaal(
        wealth: Long,
        goldPricePerGram: Long,
        silverPricePerGram: Long,
        madhhab: Madhhab = Madhhab.SHAFII
    ): MaalResult {
        val nGold = if (goldPricePerGram > 0) nisabGold(goldPricePerGram) else 0L
        val nSilver = if (silverPricePerGram > 0) nisabSilver(silverPricePerGram) else 0L
        val nisabUsed = when (madhhab.basis) {
            NisabBasis.GOLD -> nGold
            NisabBasis.SILVER -> nSilver
            NisabBasis.LOWER_OF_TWO -> listOf(nGold, nSilver).filter { it > 0 }.minOrNull() ?: 0L
        }
        val due = nisabUsed > 0 && wealth >= nisabUsed
        val zakat = if (due) (wealth * 25 / 1000) else 0L // 2.5%
        return MaalResult(nGold, nSilver, nisabUsed, wealth, due, zakat)
    }

    fun calcFitrah(people: Long, ricePricePerKg: Long): FitrahResult {
        val kg = people * FITRAH_KG_PER_PERSON
        val total = (people * 25 * ricePricePerKg) / 10
        return FitrahResult(people, kg, ricePricePerKg, total)
    }
}
