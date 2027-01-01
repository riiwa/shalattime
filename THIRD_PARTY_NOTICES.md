# Third-Party Notices — ShalatTime

Every source used anywhere in this app: code copied or adapted, repos
consulted even if only for patterns, bundled assets, libraries, and
online services. Nothing is left out because it was "just a reference".
If a source's license is unknown, that is stated explicitly.

ShalatTime itself is a personal, undistributed project. No code from
another app's APK was copied, and no original-app branding, name, icon,
or signing key is used — with one disclosed 0.0.4 exception, the
widget location arrow (§1.7), whose shape was traced from the
original APK's widget drawable at the user's explicit direction; no
binary asset, code, or branding was taken.

## How to read this file

- **Copied** = code or data present in this repo, adapted or verbatim.
- **Pattern only** = read for ideas; nothing copied into this repo.
- **Bundled** = asset/data shipped inside the APK.
- **Service** = contacted at runtime; nothing of it ships in the APK.

---

## 1. Bundled assets and data

### 1.1 Adhan audio — `app/src/main/res/raw/adhan.mp3` (0.0.1)
- **Source:** "Beautiful adhan" by Adam-synagda, Wikimedia Commons,
  `https://commons.wikimedia.org/wiki/File:Beautiful_adhan.ogg`
- **License:** CC0 1.0 (public domain).
- **What was taken:** the full recording (154 s, 64 kbps), converted
  ogg → mp3, bundled unchanged. No other audio is bundled.

### 1.2 Quran Arabic text — `app/src/main/res/raw/quran_ar.txt` (0.0.2)
- **Source:** Tanzil Quran Text (Uthmani, Version 1.1), Tanzil Project,
  `https://tanzil.net` (downloaded 2026-12-29 from
  `tanzil.net/pub/download/index.php?quranType=uthmani&outType=txt-2&agree=true&marks=true&sajdah=true`).
  SHA-256: `614e319427a9e9a25b573ffd05576516e174c8a4003edd86982a521fe9d2a4bd`
- **License:** Creative Commons Attribution 3.0, with Tanzil's terms of
  use: verbatim copies only (changing the text is not allowed), source
  clearly indicated, link to tanzil.net, copyright notice kept.
- **What was taken:** the full text, 6,236 ayahs, one per line as
  `surah|ayah|text`, copied verbatim. The file's leading `#` comment
  lines (the copyright block) were removed from the bundled copy; the
  notice is reproduced in-app (Quran reader screen) and in `README.md`.
- **Used by:** `data/QuranData.kt`, `QuranActivity.kt`,
  `QuranReaderActivity.kt`.

### 1.3 Quran Indonesian translation — `app/src/main/res/raw/quran_id.txt` (0.0.2)
- **Source:** AlQuranCloud edition `id.indonesian`, Indonesian Ministry
  of Religious Affairs (Kementerian Agama RI),
  `https://api.alquran.cloud/v1/quran/id.indonesian` (downloaded
  2026-12-29). SHA-256 of the converted file:
  `e71a71167723da9b5381dc339276e1b1636332d3a28882323cc6778a39c2f178`
- **License:** translations distributed by AlQuranCloud stay the
  copyright of their translators/publishers and are provided for free,
  non-commercial use. This app is free, has no ads, and shows the text
  unchanged with attribution (in-app and in `README.md`).
- **What was taken:** all 6,236 ayahs, converted from the API's JSON to
  the same `surah|ayah|text` pipe format as the Arabic file. The
  translation text itself was not changed.
- **Used by:** `data/QuranData.kt`, `QuranReaderActivity.kt`.

### 1.4 Surah metadata — `app/src/main/res/raw/surah_meta.txt` (0.0.2)
- **Source:** same AlQuranCloud `id.indonesian` response as 1.3
  (surah Arabic names, English names, ayah counts, Meccan/Medinan).
- **License:** as 1.3 (factual metadata from the same edition).
- **What was taken:** one line per surah,
  `number|arabicName|englishName|ayahs|type`.
- **Used by:** `data/QuranData.kt`, `QuranActivity.kt`.

### 1.5 Duas — `app/src/main/java/riiwa/shalattime/app/Duas.kt` (0.0.1)
- **Source:** classical hadith wordings (public domain); the English and
  Indonesian translations are original to this app. Hisnul Muslim was
  **not** used (license unclear).
- **License:** public domain (Arabic) / original (translations).

### 1.6 Icons and drawables (0.0.1)
- `res/drawable/compass_needle.xml`, the launcher icon
  (`res/mipmap-anydpi-v26/`): original to this app, drawn for
  ShalatTime. No third-party icon or font is bundled. (`ic_pin.xml`,
  the 0.0.1–0.0.3 map pin, was deleted in 0.0.4.)

### 1.7 Widget location arrow + city fallback labels (0.0.4)
- `res/drawable/ic_location_arrow.xml` — **Source:** the shape of
  the original abandoned app's widget location drawable `ic_near`
  (a navigation arrow / paper plane in its `widget_layout.xml`
  header, tinted with the widget text color). **What was taken:**
  the shape only, re-drawn as our own vector path traced from the
  drawable's alpha mask (IoU 0.95 against the original 36×36 mask);
  no binary asset, code, or branding was copied. Ported at the
  user's explicit direction for 0.0.4 ("check the original APK's
  drawables first — port it if present"). Vetted: a static vector
  shape, no code, no network, no tracking.
- `location/Cities.kt` fallback labels — **Source:** Nominatim
  (OpenStreetMap) reverse-geocode of each bundled city's centre
  coordinates, fetched 2026-12-29 (see §5). **What was taken:** the
  formatted district/city/postcode/country strings only (e.g.
  "Pasar Manggis, Jakarta Selatan, 12850 ID"), computed with this
  app's own formatter. **License:** OpenStreetMap data, ©
  OpenStreetMap contributors, ODbL 1.0
  (https://www.openstreetmap.org/copyright).

### 1.8 Amiri Quran font — `res/font/amiri_regular.ttf`, `amiri_bold.ttf` (0.0.5)
- **Source:** Amiri Project, https://github.com/aliftype/amiri
  (downloaded 2026-12-29 from `google/fonts` mirror,
  `ofl/amiri/Amiri-Regular.ttf` + `Amiri-Bold.ttf`).
  SHA-256: Regular
  `ab391c4147d054c48976e98322ad0eefe1427aa0e0502a12a4c75d80a70cfcd7`,
  Bold
  `cfccb794268e7d573d857e6d6a67f89cf8a053e8ffd85dfa0c8ec1bb36fc4827`.
- **License:** SIL Open Font License 1.1 (OFL.txt in the same repo
  directory). Free to bundle, use, and redistribute with the licence.
- **What was taken:** both weights, unmodified. The default Quran
  font (most readable at reader sizes) and the fallback for Quranic
  Arabic. Credit shown in-app (Quran reader font line).

### 1.9 Scheherazade New Quran font — `res/font/scheherazade_new_regular.ttf`, `scheherazade_new_bold.ttf` (0.0.5)
- **Source:** SIL Global, https://github.com/google/fonts
  (`ofl/scheherazadenew/ScheherazadeNew-Regular.ttf` +
  `ScheherazadeNew-Bold.ttf`, downloaded 2026-12-29).
  SHA-256: Regular
  `794bac8dc9e83d1d620bc471ea694f5f31d0965ce8006490a79dfc51a2d283b3`,
  Bold
  `91363517a63dbc7448b5814226d33d845b26b32a461cd159ea0b3f23c7effd2d`.
- **License:** SIL Open Font License 1.1, Reserved Font Names
  "Scheherazade" and "SIL" (OFL.txt in the same repo directory).
- **What was taken:** both weights, unmodified. Selectable Quran font.

### 1.10 KFGQPC Uthmanic Hafs Quran font — `res/font/kfgqpc_hafs.ttf` (0.0.5)
- **Source:** King Fahd Glorious Quran Printing Complex (KFGQPC),
  Madinah. File: `hafs/font/hafs.18.ttf` (KFGQPC HAFS Uthmanic
  Script, version 0.18), downloaded 2026-12-29 from the
  `thetruetruth/quran-data-kfgqpc` mirror of the Complex's
  distribution (the Complex's own site lists its fonts at
  `qurancomplex.gov.sa/TTF/` and `fonts.qurancomplex.gov.sa`; the
  `github.com/kfgqpc/UthmaniHafs` path given by an earlier draft is
  404 and was NOT used). SHA-256:
  `a0636e68e375af9552470d67773936f54d536e6586ce2608311b2fe7f9cbec3a`.
- **License: NOT OFL.** The font's own embedded licence (OpenType
  name-table records 0 and 13, read from the bundled file with
  fontTools and verified 2026-12-29): "Copyright (c) 2010 by King
  Fahd Glorious Quran Printing Complex (KFGQPC)… All Rights
  Reserved… Permission is hereby granted, Free of Cost, to any
  person obtaining a copy of this Font accompanying this license,
  the rights to Use, Copy, Distribute, subject to the following
  conditions: 1. The Font Software cannot be Sold, Modified,
  Altered, Translated, Reverse Engineered, Decompiled, Disassembled,
  Reproduced or Attempted to discover the Source Code of this Font
  in no means. 2. The Font Software is provided 'AS IS'…"
  (EULA text truncated here; the full text rides inside the font
  file itself.) This app is free and non-commercial, shows the font
  unmodified, and credits it in-app (Quran reader font line:
  "KFGQPC Uthmanic Hafs — KFGQPC EULA…").
- **What was taken:** the single Regular weight, byte-identical,
  unmodified. Selectable Quran font (the Madinah Mushaf hand).

### 1.11 Noto fallback fonts — `res/font/noto_sans_regular.ttf`, `noto_sans_bold.ttf`, `noto_naskh_arabic_regular.ttf` (0.0.5)
- **Source:** The Noto Project, https://github.com/googlefonts/noto-fonts
  (`hinted/ttf/NotoSans/NotoSans-Regular.ttf` +
  `NotoSans-Bold.ttf`, `hinted/ttf/NotoNaskhArabic/NotoNaskhArabic-Regular.ttf`,
  downloaded 2026-12-29). SHA-256: Noto Sans Regular
  `b85c38ecea8a7cfb39c24e395a4007474fa5a4fc864f6ee33309eb4948d232d5`,
  Bold
  `c976e4b1b99edc88775377fcc21692ca4bfa46b6d6ca6522bfda505b28ff9d6a`,
  Noto Naskh Arabic Regular
  `2f4b88e6ee50fa82c617e2d1d4ba18281cb1c6cd71c3af3ec64970c23995db4b`.
- **License:** SIL Open Font License 1.1 (LICENSE file at the repo
  root: "Copyright 2018 The Noto Project Authors… licensed under
  the SIL Open Font License, Version 1.1").
- **What was taken:** the three files, unmodified. Wired as a
  fallback chain behind the system font / the Quran font (API 29+
  `Typeface.CustomFallbackBuilder`; below API 29 the platform's own
  fallback applies): Noto Sans for broad Latin/extended coverage,
  Noto Naskh Arabic for Arabic script the Quran font does not cover.
  They are fallbacks, never the primary UI font — the UI default
  stays the device's system font.

### 1.12 GeoNames city database — `res/raw/cities.txt` (0.0.5)
- **Source:** GeoNames, https://download.geonames.org/export/dump/cities15000.zip
  (downloaded and verified 200, 3,374,728 bytes, 2026-12-29).
  **License:** Creative Commons Attribution 4.0 International
  (CC BY 4.0) — https://www.geonames.org/about.html ("This work is
  licensed under a Creative Commons Attribution 4.0 License").
  Attribution: "City data © GeoNames (CC BY 4.0)".
- **What was taken:** a filtered subset, not the whole dump — 6,511
  rows, 341,863 bytes: every Indonesian city with ≥15k inhabitants
  (446) plus every other country's cities with ≥100k inhabitants,
  deduped by name+country keeping the largest population, sorted by
  population descending. Per line: `name|countryCode|lat|lon|timezone|population`
  (GeoNames columns name, latitude, longitude, country code,
  population, timezone). No code, no network calls, no tracking.

---

## 2. Code copied or adapted — none verbatim in 0.0.1 or 0.0.2

No file in this repo is a verbatim copy of another project's code, and
no GPL/AGPL code was copied. The 0.0.2 features were reimplemented in
Kotlin from the brief, informed by the patterns in section 3. Where a
reference did something better than the brief, the approach was adopted
and is noted in section 3 and in `README.md`.

**0.0.5 addition:** `qibla/CompassSensor.kt` (accelerometer +
magnetometer fallback with low-pass smoothing) and
`qibla/QiblaCompassState.kt` (dial/marker rotation, unwrap across
0°/360°, bearing difference, cardinal labels) adapt code from
hassaanjamil/hj-qibla-compass (Apache License 2.0) — see §3.5. The
adaptation is noted there and in the files themselves; everything else
in 0.0.5 is reimplementation (font setting follows the QuranyApp
pattern in §3.6, no code copied).

---

## 3. Reference apps consulted (pattern only, unless noted)

All cloned read-only into `references/` (gitignored, not shipped).
Full code comparison: `references/COMPARISON.md`.

### 3.1 0.0.1 references

| Repo | License | What was taken |
|---|---|---|
| `jadwal-shalat-widget` — https://github.com/kitsuneeesan/jadwal-shalat-widget | No license found | Patterns: strip-widget exact non-wakeup alarm + render cache, tap-to-refresh, platform Geocoder + fuzzy city match, EQuran.id online fallback (not used — Aladhan instead). Ideas only. |
| `al-azan-compose` — https://github.com/meypod/al-azan-compose | AGPL-3.0 | Patterns: widget alarm at earliest of {next prayer, midnight} + 1 s, Kemenag as a named method, Hijri via ICU with day-shift + maghrib day-start, per-prayer minute tuning. Ideas only. |
| `salah-app` — https://github.com/abbasahamed/salah-app | Apache-2.0 | Patterns: cache → online → offline waterfall, Hijri via `HijrahDate.from`, passed-prayer muted rule. Ideas only. Its documented-but-absent AlarmManager/WorkManager scheduling was explicitly NOT adopted (stale-countdown trap). |
| `prayer-times-android` — https://github.com/metinkale38/prayer-times-android | Apache-2.0 | Patterns: per-widget options, kerahat windows (not adopted), missed-prayers counter menu (see 3.2). Ideas only. |
| `prayer-time-plus-kotlin` — https://github.com/abdulwahed-s/prayer-time-plus-kotlin | Apache-2.0 | Patterns: methods table keyed by stable string, Indonesia row (Fajr 20°, Isha 18°, +2 min offsets), ISO-country → method map. Ideas only. |
| `Mihrab` (mihrabhub/mihrab-phone — see 3.2) | Mihrab Waqf Source-Available License 2.0 | Named in the 0.0.1 README as consulted. Ideas only. |
| `Bilal` — https://github.com/cdjalel/Bilal | License not verified | Named in the 0.0.1 README as consulted. Not cloned into `references/`. Ideas only. |
| `dzikirqu` | GPL-3.0 (per 0.0.1 README; repo URL not recorded) | Named in the 0.0.1 README as consulted. Not cloned into `references/`. Ideas only. |
| Original abandoned app "Prayer Times & Qibla 2.5.3" (APK) | Unknown (abandoned commercial app) | Decompiled with apktool/jadx for **behavior only** (package, version, SDK levels, permissions, activities, calculation behavior, ad/tracker wiring). No code, assets, branding, name, icon, package name, or signing key copied — except the 0.0.4 widget location-arrow shape (§1.7), traced from its `ic_near` drawable at the user's explicit direction. See `re/RE-REPORT.md` (gitignored). |

### 3.2 0.0.2 references

| Repo | License | What was taken |
|---|---|---|
| `Muslim-App` — https://github.com/choubari/Muslim-App | No license found | Zakat pattern from `ZakatCalculator.java`: nisab = gold price × 85.05, zakat = wealth × 0.025 when wealth ≥ nisab, otherwise no zakat. Reimplemented in Kotlin in `ZakatActivity.kt` (85 g exactly, plus silver nisab, fitrah, and online price fetch, which the reference lacks). No code copied. Vetted: plain Activity, no network/tracking/ads in the calculator. |
| `mihrab-phone` — https://github.com/mihrabhub/mihrab-phone | Mihrab Waqf Source-Available License 2.0 | Zakat engine in `lib/zakat/zakat_engine.dart` (`computeZakat()`): gold nisab 85 g, silver 595 g, rate 2.5%; per-madhhab nisab tests (Hanafi pools all wealth, Maliki/Hanbali sum per-class ratios, Shafii joins cash to the basis metal); per-country madhhab/basis tables (ID = Shafii, gold basis); prices via one cached `metals.json`, refreshed ≤ every 3 h. Ported to pure Kotlin (`data/ZakatEngine.kt`, data-driven madhhab table, Shafii + gold default); the UI collects a single total wealth, so the per-class tests collapse to gold-nisab (Shafii/Maliki/Hanbali) vs lower-of-two (Hanafi). **Source-available, NOT an OSI open-source licence** — reference only; no code copied verbatim. |
| `mihrabi` — https://github.com/devm7mdibrahim/mihrabi | No license found | Mosque flow pattern (`ui/mosques`: repository → list of results) and Quran Room schema (ayah/surah tables, `getAyatCount() == 6236` sentinel). Its data source is Google Places (`maps.googleapis.com`) — **not used** (this app uses no Google services; mosques come from Overpass, section 4.3). A Google Maps API key is hard-coded in its checked-in `Constants.kt` — **not copied, not used, value not reproduced here**. No code copied. |
| `al-azan-compose` — https://github.com/meypod/al-azan-compose (AGPL-3.0) | AGPL-3.0 | Qada pattern: `CounterScreen.kt` backed by a generic `Counter` model (id, label, count, lastModified, lastCount), six defaults (fajr/dhuhr/asr/maghrib/isha/fast), decrement clamped at 0, edit dialog, history line, whole list as one serialised value. Adopted and reimplemented in Kotlin (`data/TrackerStore.kt` + `QadaActivity.kt`): same six defaults, one JSON value in SharedPreferences, audit stamps, clamp at 0, long-press edit dialog. Drag-reorder and custom counters were not implemented. No code copied. |
| `al-azan` — https://github.com/meypod/al-azan | AGPL-3.0 | React Native 0.74.5 rewrite; qada logic is 100% in the JS store (`src/store/counter.ts`, six defaults incl. `fast`, decrement clamped at 0, `lastCount`/`lastModified` audit). Pattern only; no code copied. |
| `prayer-times-android` — https://github.com/metinkale38/prayer-times-android | Apache-2.0 | Missed-prayers counter exists as a menu feature (`missedprayers/MissedPrayersFeature.kt` + `MainActivity.java`). Pattern only; no code copied. |
| `Huda` — https://github.com/abdulwahed-s/Huda | MIT (`LICENSE`) | Quran reader structure (0.0.2): offline text as data records (`surah_number, verse_number, content, text_normal`, indexed by (surah, verse), 6,236 ayahs, 604 mushaf pages), translations fetched per-surah from AlQuran Cloud (`/surah/{n}/{identifier}`, Indonesian edition `id.indonesian`), bookmarks as `{surah, ayah, type bookmark/note/star, colour, note, ayahPosition, timestamps}` in one JSON list. This build ships the same record shape as bundled pipe-format text files (Arabic + Indonesian bundled together, since the size is sane) with plain `surah:ayah` bookmarks — the richer bookmark model was reviewed and simplified for 0.0.2. No code copied. |
| `rafeeq` — teamsazen/rafeeq (MIT, per brief) | MIT | **Not cloned, not used.** The directory contains only a `.git` folder with no checked-out source files, so nothing could be read. The Quran reader was built from the brief + Huda/mihrabi. |
| `al-azan` — https://github.com/meypod/al-azan | AGPL-3.0 (per `REFERENCE-PATTERNS-0.0.2.md`; license not independently verified) | Cloned alongside al-azan-compose; qada store is in JS (`src/store/counter.ts`). Pattern only; not used for any 0.0.2 feature beyond the qada model above. |

### 3.3 0.0.3 references

| Repo | License | What was taken |
|---|---|---|
| `jadwal-shalat-widget` — https://github.com/kitsuneeesan/jadwal-shalat-widget | No license found | Widget SizeF layout map (which layout to inflate per widget size bucket). Pattern only, consulted for the strip widget's fixed-column layout; no code copied. |
| `al-azan-compose` — https://github.com/meypod/al-azan-compose (AGPL-3.0) | AGPL-3.0 | Exact-alarm-at-next-transition pattern for widget/alarm updates (schedule the next exact alarm instead of polling). Pattern only; reimplemented with the app's own `PrayerAlarmManager`/`WidgetUpdateWorker`; no code copied. |
| Original APK `Prayer Times & Qibla 2.5.3` (package `prayer.alert.nine`) — **NOT open source** | Proprietary | **Behavior port only, by re-implementation; no decompiled code copied verbatim.** Audited from the decompile (`re/`, `references/ORIGINAL-FEATURE-CHECKLIST.md`): 3-tab main screen, 9-slot prayer list with Imsak/Jumuah, per-prayer settings (offset/alert/auto-silent/auto-azan), ongoing notification widget, wake/alarm popup, color-picker grid (19 Material groups × 14 variants, `Group_Variant` seal) + opacity, Hijri date formats, Asr Shafi/Hanafi, Hijri shift ±2, share text. Ported in 0.0.3: strip-widget rework (inverted-box highlight, reference-screenshot layout, flat global widget options), per-prayer settings, auto-silent, Imsak/Jumuah rows, wake screen, ongoing notification widget, Asr juristic, Hijri shift ±2, share. **Not ported, deliberately:** AdMob, Firebase Analytics/Crashlytics, Play Billing + StoreActivity, GDPR ConsentActivity, Google Maps/Play Services, FanManager, RemoteCfg. No original branding, name, icon, or signing key is used. |
| Launcher icon — app-original artwork | App-original, no license issue | `icon/media-generation-shalattime-icon-0-4ac24a53-b061-44be-aa6e-e4294d343c88.webp` (cream crescent + star on solid deep green `#065435`), generated for this app. Integrated as adaptive icon (foreground PNG 432×432 in `mipmap-xxxhdpi`, background solid `#065435` as `@color/launcher_bg`) + legacy PNGs 48/72/96/144/192. No crop/redesign — the artwork's crescent already sits inside the 66dp safe zone at full-bleed scale (measured: cream bbox 29.8–70.0% x, 30.2–71.2% y of the 1600×1600 source); flattened onto solid green only because the source has no alpha. |

### 3.4 0.0.4 references

| Repo | License | What was taken |
|---|---|---|
| Original APK `Prayer Times & Qibla 2.5.3` — widget `ic_near` drawable | Proprietary (abandoned app) | Shape only of the navigation-arrow location icon, traced as our own vector path (§1.7). No binary asset, code, or branding copied. |

### 3.5 0.0.5 references — Qibla redesign

| Repo | License | What was taken |
|---|---|---|
| `hj-qibla-compass` — https://github.com/hassaanjamil/hj-qibla-compass | Apache License 2.0 | **Adapted (not verbatim):** the accelerometer + magnetometer fallback with low-pass smoothing (alpha 0.97) from `CompassSensors.kt` → `qibla/CompassSensor.kt` (rewritten from Compose `remember` state to plain listener callbacks); the rotation math from `QiblaMath.kt` (dial = −azimuth, marker = signed bearing − azimuth, `sanitizeRotation` unwrap, `bearingDifference`, 8-point cardinal labels) → `qibla/QiblaCompassState.kt`; the info-panel pattern (direction + cardinal, heading, aligned < 2° / turn left-right by N°, calibration state) → `QiblaActivity.kt`. The Compose UI itself was NOT copied — the dial is our own Canvas `QiblaCompassView.kt` (the app is Views, minSdk 21, manual aapt2 build). Vetted: sensors + math only, no network, no tracking, no ads. |
| `flutter_qiblah` — https://github.com/medyas/flutter_qiblah | MIT | Pattern only: Qibla direction display (bearing readout, aligned state). Flutter, so nothing could be copied into this native app. |
| `android-qibla-finder` — https://github.com/imranbaigshortcut/android-qibla-finder | Apache License 2.0 | Listed as a candidate; not read in depth, nothing taken. The hj-qibla-compass patterns above cover the same ground. |
| `Qibla-Direction-Finder` — https://github.com/FaranAlam/Qibla-Direction-Finder | No license found | Candidate only; pattern-only at most (Sensor Fusion + GPS). Nothing copied. |
| `qibla-finder` — https://github.com/zeddlabs/qibla-finder | MIT | Candidate only; nothing taken. |
| `Muslim-App` — https://github.com/choubari/Muslim-App | No license found | Candidate only (Qibla Finder among its features); nothing taken. Its zakat pattern was already used in 0.0.2 (§3.2). |

### 3.6 0.0.5 references — font setting

| Repo | License | What was taken |
|---|---|---|
| `QuranyApp` — https://github.com/MahmoudMabrok/QuranyApp | Apache License 2.0 | Pattern only, studied in code (`feature/showSuraAyas/mushaftext/MushafReaderSettings.kt`, `utils/UiFont.kt`): font/look choices as stable stored ids with a `fromId`-style DEFAULT fallback for unknown values; UI font applied in code to TextViews (theme fontFamily wins in XML); Quran font kept off UI text (a Quran font has no Arabic-Indic digits for UI use and almost no word spacing in plain labels). Followed in `AppFonts.kt` (stable keys + default fallback) and `FontManager.kt` (code-applied typefaces, Quran font only for Arabic text). No code copied. |
| `QuranApp` (AlfaazPlus) — https://github.com/AlfaazPlus/QuranApp | GPL-3.0 | Candidate only; nothing taken (no GPL code copied, per the standing rule — patterns only, and the QuranyApp pattern above is the one followed). |
| `Sirat-E-Mustaqeem` — https://github.com/muhammadtalhasultan/Sirat-E-Mustaqeem | MIT | Candidate only; nothing taken. |
| `dzikirqu-android` — https://github.com/dzikirqu/dzikirqu-android | GPL-3.0 | Candidate only; nothing taken (see AlfaazPlus note). |
| `NoorUlHuda` — https://github.com/mirfatif/NoorUlHuda | AGPL-3.0 | Candidate only; nothing taken. |

### 3.7 0.0.9 references — modern UI patterns

| Repo | License | What was taken |
|---|---|---|
| `Mihrab` — https://github.com/OmarMohamedGalal/Mihrab | No license found | Pattern only: one hero card (countdown + progress + Hijri/Gregorian + location chip) above a single-column compact prayer list; pill bottom bar; Glance widgets (not adopted — minSdk/heavy, RemoteViews kept). No code copied (unlicensed — reference only). |
| `MuslimSalat` — https://github.com/MuslimSalat/muslimsalat-android | Apache License 2.0 | Pattern only: today screen with grouped settings / bottom-sheet pickers, adaptive nav, RemoteViews widget, Ramadan mode. No code copied. |
| `SyamsunK` — https://github.com/insanansharyrasul/syamsunk | MIT | Pattern only: minimalist no-scroll main screen, exact alarms + OEM battery guide. No code copied. |
| `Tampo` — https://github.com/MaD-BoY-XD/Tampo | MIT | Pattern only: multiple home layouts, alarm-health screen. No code copied. |
| `Hayya` — https://github.com/dev-Aatif/Hayya | License unclear (stated as such) | Pattern only: Glance widgets, Quick Strip pips, compact countdown. No code copied (license unclear — reference only). |
| `MihrabHQ` — https://github.com/MihrabHQ/Mihrab | AGPL-3.0 | Pattern only: minimal layout, per-widget options. No code copied (AGPL — patterns only, per the standing rule); its Sky gradient was explicitly NOT adopted. |

Shared pattern adopted from the six: one compact hero card + a single-column dense list fits a whole day without scrolling. None of the six uses a drawer (all use bottom nav); the hamburger drawer in 0.0.9 is the user's explicit request, overriding that pattern. No Material You dynamic color as default, no gradient hero, no 3-card grid, no Glance.

---

## 4. Libraries (shipped in the APK)

AndroidX / Jetpack, all Apache License 2.0, via `app/build.gradle.kts`
(and pre-resolved in `build-deps/` for the manual build):

- `androidx.core:core-ktx:1.12.0`
- `androidx.appcompat:appcompat:1.6.1`
- `com.google.android.material:material:1.11.0`
- `androidx.constraintlayout:constraintlayout:2.1.4`
- `androidx.recyclerview:recyclerview:1.3.2`
- `androidx.work:work-runtime-ktx:2.9.0` (widget refresh safety net)
- `androidx.lifecycle:lifecycle-runtime-ktx:2.7.0`
- Kotlin stdlib 1.8.22 / 1.9.22 (Apache 2.0), JUnit 4.13.2 + Hamcrest
  1.3 + org.json 20240303 (test only, not shipped).

Note: the manual build (`build-no-gradle.sh`) dexes every AAR in
`build-deps-extracted/`, including `room-runtime`/`room-ktx` 2.5.0
(Apache 2.0), which were fetched during 0.0.1 dependency resolution.
Room classes are present in the dex but **unused by any app code** —
0.0.2 persistence is SharedPreferences + JSON (`TrackerStore.kt`),
because Room is not declared in `app/build.gradle.kts` and the manual
build has no annotation processor. No other third-party SDK is bundled:
no ads, no analytics, no Firebase, no Play Services.

---

## 5. Online services (runtime only, nothing ships)

| Service | Used by | Terms |
|---|---|---|
| Aladhan API — `https://api.aladhan.com/v1/timings` | Online prayer times (opt-in toggle), Hijri cross-check | Free, no key. |
| Nominatim (OpenStreetMap) — `https://nominatim.openstreetmap.org/reverse` | Reverse-geocode for the district/city label | Free, no key; 1 req/s max, identifying User-Agent; result cached. |
| Overpass API — `https://overpass-api.de/api/interpreter` (+ mirror `https://overpass.kumi.systems/api/interpreter`, 0.0.5 fallback when the first fails) | Nearby mosques (0.0.2, on demand only) | Free, no key; public Overpass usage policy. Query: `amenity=place_of_worship` + `religion=muslim` within 5 km. |
| metals.live — `https://api.metals.live/v1/spot/gold` | Zakat gold price (0.0.2, only when the user taps refresh) | Free, no key (spot USD/oz). |
| gold-api.com — `https://api.gold-api.com/price/XAU` | Zakat gold price fallback (0.0.5, when metals.live fails) | Free, no key (spot USD/oz, `price` field). |
| open.er-api.com — `https://open.er-api.com/v6/latest/USD` | USD → IDR rate for the gold price (0.0.2, same tap) | Free, no key. |

---

## 6. What is NOT in this app

No ads, no analytics, no tracking SDKs, no Firebase, no Google Play
Services, no Google Maps/Places, no Facebook/Meta SDKs. The 0.0.1
original app's AdMob/Firebase wiring was documented in `re/RE-REPORT.md`
and deliberately left out. 0.0.3 adds: the original's Play Billing +
StoreActivity, GDPR ConsentActivity, FanManager, and RemoteCfg were
audited and deliberately **not** ported — nothing to buy, nothing to
consent to. Two permissions were added in 0.0.3, both with a genuine
feature behind them: `ACCESS_NOTIFICATION_POLICY` (auto-silent changes
Do Not Disturb; granted by the user in Settings) and
`USE_FULL_SCREEN_INTENT` (the wake/alarm popup).

## Fonts added in 0.0.8

- **Noto Sans CJK SC (subset)** — `app/src/main/res/font/noto_sans_cjk_sc_subset.otf` (166,532 bytes)
  - Source: `/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc` (index 2: `Noto Sans CJK SC / Regular`, Debian/Ubuntu `fonts-noto-cjk` package, upstream https://github.com/notofonts/noto-cjk).
  - License: SIL Open Font License, Version 1.1 (verified from TTC `name` table ID 13).
  - Subsetted with `fontTools.subset` to cover all Simplified Chinese codepoints used in `values-zh-rCN/strings.xml`, `WidgetLabels.kt`, font-test rows, and common CJK UI/calendar punctuation (264 unique non-ASCII chars + ASCII 0x20–0x7E).

- **Noto Sans Bengali** — `app/src/main/res/font/noto_sans_bengali_regular.ttf` (201,964 bytes)
  - Source: `/usr/share/fonts/truetype/noto/NotoSansBengali-Regular.ttf` (upstream https://github.com/notofonts/bengali).
  - License: SIL Open Font License, Version 1.1 (verified from TTF `name` table ID 13).

- **Noto Sans Devanagari** — `app/src/main/res/font/noto_sans_devanagari_regular.ttf` (229,336 bytes)
  - Source: `/usr/share/fonts/truetype/noto/NotoSansDevanagari-Regular.ttf` (upstream https://github.com/notofonts/devanagari).
  - License: SIL Open Font License, Version 1.1 (verified from TTF `name` table ID 13).
