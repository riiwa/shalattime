package riiwa.shalattime.app

/**
 * Small offline set of daily duas.
 *
 * Sourcing: the Arabic texts are classical hadith wordings (public
 * domain — centuries old, from Sahih al-Bukhari / Sahih Muslim /
 * Sunan al-Tirmidhi). The transliterations and the English/Indonesian
 * translations are original wording written for this app, not copied
 * from any published translation (Hisnul Muslim's license status is
 * unclear, so nothing is taken from it).
 */
object Duas {

    data class Dua(
        val titleRes: Int,
        val arabic: String,
        val transliteration: String,
        val translationRes: Int
    )

    val ALL = listOf(
        Dua(
            R.string.dua_morning_title,
            "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            "Asbahna wa asbahal mulku lillah, walhamdulillah, la ilaha illallah wahdahu la syarika lah, lahul mulku wa lahul hamdu wa huwa 'ala kulli syai'in qadir.",
            R.string.dua_morning_text
        ),
        Dua(
            R.string.dua_evening_title,
            "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
            "Amsayna wa amsal mulku lillah, walhamdulillah, la ilaha illallah wahdahu la syarika lah, lahul mulku wa lahul hamdu wa huwa 'ala kulli syai'in qadir.",
            R.string.dua_evening_text
        ),
        Dua(
            R.string.dua_before_eating_title,
            "اللَّهُمَّ بَارِكْ لَنَا فِيمَا رَزَقْتَنَا وَقِنَا عَذَابَ النَّارِ",
            "Allahumma barik lana fima razaqtana wa qina 'adhaban nar.",
            R.string.dua_before_eating_text
        ),
        Dua(
            R.string.dua_after_eating_title,
            "الْحَمْدُ لِلَّهِ الَّذِي أَطْعَمَنَا وَسَقَانَا وَجَعَلَنَا مِنَ الْمُسْلِمِينَ",
            "Alhamdulillahilladzi ath'amana wa saqana wa ja'alana minal muslimin.",
            R.string.dua_after_eating_text
        ),
        Dua(
            R.string.dua_before_sleep_title,
            "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا",
            "Bismika Allahumma amutu wa ahya.",
            R.string.dua_before_sleep_text
        )
    )
}
