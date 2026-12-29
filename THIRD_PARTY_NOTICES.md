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

---

## 2. Code copied or adapted — none verbatim in 0.0.1 or 0.0.2

No file in this repo is a verbatim copy of another project's code, and
no GPL/AGPL code was copied. The 0.0.2 features were reimplemented in
Kotlin from the brief, informed by the patterns in section 3. Where a
reference did something better than the brief, the approach was adopted
and is noted in section 3 and in `README.md`.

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
| Overpass API — `https://overpass-api.de/api/interpreter` | Nearby mosques (0.0.2, on demand only) | Free, no key; public Overpass usage policy. Query: `amenity=place_of_worship` + `religion=muslim` within 5 km. |
| metals.live — `https://api.metals.live/v1/spot/gold` | Zakat gold price (0.0.2, only when the user taps refresh) | Free, no key (spot USD/oz). |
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
