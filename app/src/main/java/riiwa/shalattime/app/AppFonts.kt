package riiwa.shalattime.app

/**
 * Font choices (0.0.5) — pure data, no Android dependency.
 *
 * Pattern from MahmoudMabrok/QuranyApp (Apache-2.0): a font choice is a
 * stable stored key with a DEFAULT fallback, so an unknown or old stored
 * value still opens the reader ([quranFontOrDefault]/[uiFontOrDefault]).
 * Nothing here names an Android resource — [FontManager] maps keys to
 * `res/font` files.
 *
 * Quran fonts (Arabic text in the reader, duas, tasbih, surah names):
 * Amiri is the default — the most readable of the three at reader sizes
 * and OFL-licensed. KFGQPC Uthmanic Hafs is the Madinah Mushaf hand;
 * its licence is the KFGQPC EULA embedded in the font file itself
 * (free of cost to use/copy/distribute unmodified; no sale, no
 * modification) — it is NOT OFL and is never presented as such.
 * Scheherazade New is OFL.
 *
 * UI fonts: the device's own system font by default (the user's Android
 * font choice — Roboto or whatever their phone uses), or bundled Noto
 * Sans. The Quran font is never forced onto UI text: QuranyApp's
 * UiFont.kt notes a Quran font has no Arabic-Indic digits for UI use
 * and almost no word spacing in plain labels.
 */
object AppFonts {

    data class FontChoice(val key: String, val label: String, val license: String)

    val QURAN_FONTS = listOf(
        FontChoice("amiri", "Amiri", "SIL Open Font License 1.1"),
        FontChoice(
            "kfgqpc", "KFGQPC Uthmanic Hafs",
            "KFGQPC EULA — free of cost, unmodified, no sale/modification"
        ),
        FontChoice("scheherazade", "Scheherazade New", "SIL Open Font License 1.1")
    )

    const val DEFAULT_QURAN_FONT = "amiri"

    val UI_FONTS = listOf(
        FontChoice("system", "System default", "Device font"),
        FontChoice("noto_sans", "Noto Sans", "SIL Open Font License 1.1")
    )

    const val DEFAULT_UI_FONT = "system"

    fun quranFontOrDefault(key: String?): String =
        if (QURAN_FONTS.any { it.key == key }) key!! else DEFAULT_QURAN_FONT

    fun uiFontOrDefault(key: String?): String =
        if (UI_FONTS.any { it.key == key }) key!! else DEFAULT_UI_FONT

    fun quranChoice(key: String?): FontChoice =
        QURAN_FONTS.find { it.key == key } ?: QURAN_FONTS.first()

    fun uiChoice(key: String?): FontChoice =
        UI_FONTS.find { it.key == key } ?: UI_FONTS.first()
}
