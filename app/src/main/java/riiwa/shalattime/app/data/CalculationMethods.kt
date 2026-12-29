package riiwa.shalattime.app.data

/**
 * Prayer calculation methods (0.0.5).
 *
 * Before 0.0.5 the UI only offered Kemenag / Sihat / Custom, and the
 * method preset was a bare string with the angles hard-coded in two
 * places (SettingsActivity and DayTimes.createCalculator). The jump
 * bug lived in that split: picking a preset set the sliders
 * programmatically, and the slider listeners — which never checked
 * `fromUser` — flipped the preset straight back to "custom".
 *
 * The table is now the single source of truth: Fajr/Isha angles for
 * the offline engine, the Aladhan method id for the online path, and
 * the label. Sihat and Custom cannot use an Aladhan method id
 * (Aladhan ignores custom angles — method 99 always returns 15°/15°,
 * verified in earlier releases), so they fetch method 20 (Kemenag)
 * and the caller applies the offline-engine delta on top.
 */
object CalculationMethods {

    data class Method(
        val key: String,
        val fajrAngle: Double,
        val ishaAngle: Double,
        /** Aladhan method id; 20 (Kemenag) for sihat/custom, see above. */
        val aladhanId: Int
    )

    val METHODS = listOf(
        Method("kemenag", 20.0, 18.0, 20),
        Method("sihat", 18.0, 18.0, 20),
        Method("mwl", 18.0, 17.0, 3),
        Method("isna", 15.0, 15.0, 2),
        Method("egypt", 19.5, 17.5, 5),
        Method("karachi", 18.0, 18.0, 1),
        Method("muis", 20.0, 18.0, 11),
        Method("custom", 0.0, 0.0, 20)
    )

    /** Unknown / stale stored keys fall back to Kemenag, never crash. */
    fun forKey(key: String?): Method =
        METHODS.find { it.key == key } ?: METHODS[0]

    /** Aladhan's angles can't be used for these — apply the offline delta. */
    fun usesOfflineDelta(key: String?): Boolean =
        key == "sihat" || key == "custom"
}
