package riiwa.shalattime.app.data

/**
 * The default alert set (0.0.7, the original's Default Alert dialog).
 *
 * Pure, no Android dependency, so it is unit-testable. The single source
 * of truth for which prayers alert when they use the defaults: the
 * multi-select dialog in Settings writes this set ([Prefs.defaultAlertSet]),
 * and the per-prayer screen shows the same value through
 * [Prefs.effectiveAlertEnabled] — one stored set, two views of it.
 *
 * Defaults match the original exactly: its `default_solat` array
 * {1,2,4,6,7,8} = Subuh, Terbit, Zuhur, Asar, Magrib, Isya; Imsak,
 * Duha and Jumat are unchecked. [ALL] is the dialog's row order.
 */
object AlertPrayers {

    val ALL = listOf(
        Prayer.IMSAK, Prayer.FAJR, Prayer.SUNRISE, Prayer.DUHA,
        Prayer.DHUHR, Prayer.JUMUAH, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA
    )

    val DEFAULTS = setOf(
        Prayer.FAJR, Prayer.SUNRISE, Prayer.DHUHR,
        Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA
    )

    /** Parse the stored comma-separated prayer names; unknown names are skipped. */
    fun parse(csv: String?): Set<Prayer> {
        if (csv.isNullOrBlank()) return emptySet()
        return csv.split(",")
            .mapNotNull { name ->
                try {
                    Prayer.valueOf(name.trim())
                } catch (e: Exception) {
                    null
                }
            }
            .toSet()
    }

    /** Serialize a set for storage (stable order: [ALL] order). */
    fun toCsv(set: Set<Prayer>): String =
        ALL.filter { it in set }.joinToString(",") { it.name }

    /**
     * Effective alert for one prayer: when it uses the defaults, the
     * prayer is in the default set (Jumuah is looked up as Jumuah
     * itself — on Friday the slot alerts only if Jumat is checked);
     * otherwise its own stored flag decides.
     */
    fun effectiveAlertEnabled(
        prayer: Prayer, useDefaults: Boolean, storedAlert: Boolean, defaultSet: Set<Prayer>
    ): Boolean = if (useDefaults) prayer in defaultSet else storedAlert

    /**
     * Which prayers get an alert alarm (0.0.7): the five fard prayers,
     * with Jumuah in the Dhuhr slot on Friday. [effective] is
     * [Prefs.effectiveAlertEnabled] (or a test double).
     * 
     * 0.0.9: [effectiveIsFriday] = isFriday && showJumuah. When
     * showJumuah is OFF, Friday shows DHUHR (the Dhuhr entry controls
     * alerts). When ON, it shows JUMUAH (the Jumuah entry controls them).
     */
    fun scheduledPrayers(effectiveIsFriday: Boolean, effective: (Prayer) -> Boolean): List<Prayer> {
        val dhuhrSlot = if (effectiveIsFriday) Prayer.JUMUAH else Prayer.DHUHR
        return listOf(Prayer.FAJR, dhuhrSlot, Prayer.ASR, Prayer.MAGHRIB, Prayer.ISHA)
            .filter { effective(it) }
    }
}
