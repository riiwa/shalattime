# ShalatTime — Offline-first Prayer Times App

**PRE-RELEASE 0.0.6** (versionCode 6) — fixes the three bugs from the user's own 0.0.5 testing (location not updating, city selection not applying, no Indonesian cities in the picker), moves the Hijri shift into the calendar, reworks the ongoing notification to the original's strip-only placement, makes the app theme color fully custom, simplifies Qibla to the original's minimal compass, and adds the original's "Use timetable file" location path.
**Package**: `riiwa.shalattime.app`
**MinSDK**: 21 (Android 5.0) · **TargetSDK**: 34 (Android 14)

> **Separate install warning:** the earlier v1.0 app (`org.salattime.app`,
> version 1.0) is a *different* app. Installing 0.0.1 does **not** update it,
> and it will not replace it — both can sit side by side. That is intended.

ShalatTime is a clean-room rebuild of an abandoned prayer-times app:
prayer times, qibla, widgets, alarms, monthly timetable, Hijri calendar,
tasbih counter, adhan sound, and daily duas. Simple, offline-first,
no ads, no trackers, no analytics, no Firebase, no Play Services.

## Features

### Core
- **Prayer times**: astronomical engine (Kemenag Indonesia 20°/18° default,
  8 methods: Kemenag, Sihat, MWL, ISNA, Egypt, Karachi, MUIS, Custom
  Fajr/Isha angles, per-prayer minute offsets).
  Next-prayer hero card with live HH:MM:SS countdown.
- **Duha**: sunrise + configurable offset (default 20 min), shown in the
  main list and the strip widget.
- **Qibla compass**: live compass (rotation sensor); the dial is minimal
  like the original — N/E/S/W, diagonal ticks, one needle at the bearing.
  No degree readout, no distance text (0.0.6).
- **Monthly prayer timetable**: offline month view, swipe between months,
  today highlighted, tap a day for its times.
- **Hijri calendar month view**: Hijri month grid mapped to Gregorian
  dates, today highlighted, Hijri month/year navigation.
- **Tasbih counter**: big tap area, SubhanAllah / Alhamdulillah /
  Allahu Akbar presets (33×), counts persist, optional vibration.
- **Daily duas**: morning, evening, before/after eating, before sleep —
  Arabic + transliteration + Indonesian translation, bundled offline.
- **Adhan sound per prayer**: notification sound by default, or a freely
  licensed adhan recording (see Attribution).

### Online (opt-in, OFF by default)
- **Online prayer times** (Settings toggle): fetches Aladhan
  (`api.aladhan.com/v1/timings`, free, no key) with the method matching the
  user's selected calculation method (Kemenag = 20). Method 99 custom angles
  are ignored by Aladhan, so for custom methods the app takes the method-20
  base and applies the offline-engine delta (user angles − Kemenag).
  Any network failure falls back to the offline engine **silently**; the
  last good online response is cached so a brief outage never blanks the
  list. Plain `HttpURLConnection`, no networking library.
- **Hijri date** under the city name: from the Aladhan response when
  online; offline from `java.time.chrono.HijrahDate` (Umm al-Qura, API 26+)
  with a tabular fallback (API 21–25). Hijri dates are **calculated civil
  dates (±1 day vs Kemenag rukyat)** — the app says so in Settings.

### Location
- **Auto location** (ON by default): GPS on launch with a runtime-permission
  rationale dialog first; deny → quiet fallback to the manual city, no
  nagging (re-asked only if Auto location is toggled back on in Settings).
  Reverse-geocode via platform `Geocoder` first, Nominatim fallback
  (identifying User-Agent, cached); failure shows coordinates or
  "Current location", never blank, never crash.
- **Auto method by country** (only if the user hasn't explicitly picked a
  method): Indonesia → Kemenag 20, Malaysia → JAKIM, Singapore → MUIS.
- Manual city: 10 bundled Indonesian cities + last known location stored
  for cold start. GPS mode uses the device timezone; per-city mode uses the
  city's timezone.
- **Indonesia row verified** (prayer-time-plus-kotlin's +2 min offsets NOT
  adopted): Aladhan method 20 has zero offsets and matches the offline
  engine within 1 minute for Jakarta.

### Appearance
- **Theme color**: 6 presets — original green default
  (Green600 `#43A047` / LightGreenA700 `#64DD17`) + teal, blue, amber,
  purple, rose — applied app-wide including widgets. Stored in
  SharedPreferences, applied at launch (`recreate()` on change).
- **Theme mode**: Light / Dark / System. **Text size**: Small / Medium /
  Large for the prayer list.
- The v1.0 purple bug is fixed: the manifest applied stock
  `Theme.Material3.DayNight` (primary `#6750A4`) and never the green theme,
  there was no `values-night/`, and MainActivity hardcoded purple
  (`design_default_color_primary` `#6200EE`) for the next-prayer highlight.
  The app now uses `Theme.SalatTime` everywhere.

### Widgets
- **Strip widget** (main): wide strip — top line Hijri date + pin +
  district/city/country; one row of 7 times with labels under a divider;
  current prayer highlighted with an inverted box. Customizable in
  Settings → Widget: background dark/light/transparent, highlight follows
  the theme color, Terbit/Duha toggles, show/hide Hijri/location,
  text size, 12h/24h, labels follow app language
  (ID: Subuh/Terbit/Duha/Zuhur/Asar/Magrib/Isya;
  EN: Fajr/Sunrise/Duha/Dhuhr/Asr/Maghrib/Isha).
  Update: exact non-wakeup alarm at the earliest next transition
  (next prayer / midnight) + 1 s buffer, WorkManager 15-min safety net,
  tap-to-refresh. A preview render is available in Settings (debug builds).
- **Next-prayer widget** (second option): next prayer + countdown.
- **Qibla widget**: static bearing + distance (AppWidget cannot access
  live sensors).

### Background & battery
- WorkManager 15-min updates, exact alarms per prayer (inexact fallback
  when `SCHEDULE_EXACT_ALARM` denied), boot rescheduling, `WAKE_LOCK`,
  `FOREGROUND_SERVICE`, `SCHEDULE_EXACT_ALARM`.
- **Battery-optimization exemption**: `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`
  in the manifest; offered in Settings and once at first run via
  `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`. Ask once, never nag;
  declining changes nothing else. Not published on any store, so no
  Play policy gating.

## v0.0.6 (what's new)

Fixes the three bugs the user found testing 0.0.5 on their phone, plus the Hijri placement, notification placement, custom theme color, Qibla simplicity, and the timetable-file location path — all against the original APK's live behavior.

- **Bug 1 — location not updating**: the fresh-fix path itself was sound, but the launch stacked two permission rationale dialogs (MainActivity asked once in `onCreate` and again from the silent refresh, with no showing-guard), granting permission never triggered a fresh fix (only a times recompute), and a permanent denial left Refresh silently doing nothing. Fixed: one guarded dialog, grant → fresh fix request, permanent denial → Snackbar with an Open Settings action, silent launch refresh never prompts. A failed fix still shows its readable reason ("Could not update location (gps_disabled) — keeping the previous one."). A live GPS fix still needs a real phone — Tinydroid has no GPS provider.
- **Bug 2 — city selection not applying** (root cause, reproduced live): `LocationResolver.resolveSync` preferred a stored GPS fix over the manual city whenever auto-location was on, and picking a city never turned auto-location off — so the pick saved correctly and then did nothing. Fixed: picking a city now sets `autoLocation=false` (and unchecks the box), and the priority is now a single tested rule (`pickSource`: fresh GPS → stored GPS → manual city, GPS only while auto is on). Verified live: with a stored Surabaya fix showing, picking Jakarta flips the main screen to Jakarta times (Fajr 04:15, Isha 19:26).
- **Bug 3 — no Indonesian cities in the picker**: the search itself worked; the empty-query list was the global top-100 by population, so the first screen showed Shanghai, Chongqing, Chengdu… and no Indonesian city without scrolling. Fixed: the empty query now lists Indonesian cities first (Jakarta, Surabaya, Bekasi, Bandung, Medan…), then the rest. Search "jakarta" returns exactly one hit, "Jakarta, ID".
- **Hijri shift moved**: the ±2-day adjustment lived in Settings (as in the original's General, which is why it felt awkward) — it is now a row of buttons in the Hijri calendar, right above the "calculated dates" note, next to the Hijri dates it changes. Same ±2 range, same effect on the main screen and widget. Verified live: +1 day moves 21 → 22 Rajab 1448 H.
- **Notification = strip only**: the ongoing notification used `DecoratedCustomViewStyle` + a "ShalatTime" title, so the shade showed app chrome above the strip. It now posts the strip RemoteViews as the whole content (custom content + big view, no title, no decorated style), on a new `shalat_widget_v2` channel (`IMPORTANCE_DEFAULT`; the old LOW channel is orphaned on existing installs, harmless). The date/location top row is one toggle, "Show date and location", default OFF — like the original — so by default the shade shows just the times row, divider, and labels. Verified live in the shade: clean white strip, Maghrib highlighted, no app name/icon/header. Android 12+ constraint, stated plainly: the system caps a collapsed custom view at 48 dp and may still apply its own template chrome on some versions — the full strip fits when expanded; a pixel-perfect strip on every Android 12+ device cannot be guaranteed from the app side.
- **Custom app theme color**: the HSV-sliders + hex picker from the widget is now also in Settings → Appearance as "Custom color" for the app itself (main-screen hero accent, nav buttons, current-prayer highlight, More hub buttons), sitting next to the 6 presets with a "Use theme color" reset. Verified live: purple #7C4DFF applied to the main screen and surviving a force-stop restart. Scope, stated plainly: a runtime accent cannot recolor the whole Material theme — the preset stays the base theme (surfaces, dialogs, the Qibla needle), and the custom color tints the hero/nav/highlights. The widget color picker is unchanged.
- **Qibla simplified**: the 0.0.5 redesign (Kaaba marker, degree readout, distance, aligned state) was over-built next to the original's minimal compass. Now: N/E/S/W letters, diagonal ticks, a small north triangle, one needle at the bearing; no degree readout, no distance. No-sensor case keeps the dial visible, static north-up, needle at the bearing, with the note that it can't turn. Verified live in Tinydroid (needle NW for Surabaya).
- **"Use timetable file" location path**: the city picker now has the original's second path — pick a CSV (`date,fajr,sunrise,dhuhr,asr,maghrib,isha` per line, `d/M/yyyy` or ISO dates) and type the location name. File times override the calculation for that location (Imsak = Fajr − 10 min, Duha = sunrise + offset), with "Use file time if available" (default on) and Remove; when the file has no row for a day, the calculation is used. Verified live: a test file with Fajr 04:30 shows 04:30 on the main screen with the typed "Grobogan Test" label.
- **Manual build version fix**: `build-no-gradle.sh` hardcoded `--version-code 5 --version-name "0.0.5"` in the aapt2 link step even though it already read the version name for the filename — a manual build produced an APK named v0.0.6 but badged 0.0.5. It now reads both from `app/build.gradle.kts` (single source of truth, same as CI).
- **Tests**: 126 unit tests pass (was 113) — new: CityDatabase ID-first ordering + jakarta/bandung/surabaya search, LocationResolver source priority (incl. the city-pick case) + fix lifecycle, TimetableFile CSV parsing + Imsak/Duha derivation.

## v0.0.5 (what's new)

Bug-fix + polish across the five reported problems, plus the Qibla redesign and font work.

- **Internet works for relevant data**: every network call now returns its failure reason (`NetworkResult`) instead of failing silently — the main screen shows "Online times unavailable (no network) — showing offline times. Tap to retry." (tap retries), mosques and zakat show the reason too, and the offline fallback still works. HTTPS-only via `network_security_config.xml`. Gold price: metals.live → gold-api.com fallback (metals.live is unreachable from some networks); Overpass: overpass-api.de → overpass.kumi.systems mirror (the first answers 406 to some egress IPs). Host-verified: Aladhan, er-api, gold-api all 200.
- **Location**: GPS flow end to end — fresh-fix request (GPS + network providers, 15 s timeout, first fix wins) on launch (once) and on demand via a "Refresh location" button in the hero, with a visible "Updating location…" state and a failure note that keeps the previous location; permission is re-asked from the refresh button even after an earlier decline. Manual selection is now a bundled GeoNames `cities15000` database (6,511 cities, CC BY 4.0, `res/raw/cities.txt`) with type-to-filter search — any city, not just the old 10. Label format unchanged ("<district>, <city>, <postcode> <CC>"; DB cities render "<city>, <CC>" until a live geocode replaces it).
- **Custom color**: full HSV picker (hue/saturation/brightness sliders) + hex input alongside the 19×14 Material grid in Widget options. The chosen color applies to the widget background/highlight AND the app theme accent (hero card + next-prayer highlight) and persists across restarts and widget re-adds — verified live with a purple #6B388C pick surviving a force-stop. "Use theme color" resets both.
- **Calculation method**: 8 methods in one table (`CalculationMethods` — Kemenag 20°/18°, Sihat 18°/18°, MWL 18°/17°, ISNA 15°/15°, Egypt 19.5°/17.5°, Karachi 18°/18°, MUIS 20°/18°, Custom) with matching Aladhan ids; the jump bug is fixed (slider listeners now ignore programmatic changes via `fromUser`). Verified live: picking MWL moves the sliders to 18°/17° and Fajr 04:15 → 04:24, with no jump to Custom.
- **Widget top-line tap**: tapping the strip widget's Hijri date + location row opens the widget settings (WidgetPreviewActivity); prayer taps still open that day's times, elsewhere still opens the main screen. Verified in the preview: tap opened a second settings instance.
- **Qibla redesign**: clean circular compass (Canvas dial, Kaaba marker at the bearing, big degree readout, cardinal, distance, aligned < 2° state, calibration hint on unreliable sensor), adapted from hj-qibla-compass (Apache-2.0) sensor fallback + rotation math. The no-sensor case hides the needle and shows the bearing/distance as text — the old overlap bug is structurally gone. Verified live in Tinydroid (295° NW, 7920 km, no-sensor message).
- **Fonts**: Quran reader Arabic in Amiri (default, SIL OFL 1.1), KFGQPC Uthmanic Hafs (KFGQPC EULA — free of cost, unmodified, no sale/modification; NOT OFL), or Scheherazade New (OFL 1.1), bundled offline; switchable in Settings (with live Bismillah preview) and via a "Quran font" button in the reader — applies immediately, persists across restarts. UI text defaults to the device's system font, with bundled Noto Sans + Noto Naskh Arabic (OFL) as fallback chain so no glyph goes missing (verified on a font-test screen: Latin, Indonesian, Quran/dua Arabic, Hijri numerals, symbols — no tofu). Duas and the surah list use the Quran font too.
- **Tests**: 113 unit tests pass (was 77) — new: CalculationMethods, NetworkResult (canned Aladhan/gold/Overpass responses), CityDatabase, CustomColor, QiblaCompassState, AppFonts, WidgetTapTargets.

## v0.0.4 (what's new)

Small focused patch on the strip widget; everything else is 0.0.3.

- **Location icon**: the top-line mark is now the reference screenshot's navigation arrow (paper-plane style, pointing up-right), traced from the original APK's widget drawable `ic_near` — the round map pin is gone. It tints with the widget's muted text color on every background mode.
- **Background modes**: solid / translucent / transparent, in Widget options and in Settings → Widget (replacing dark/light/transparent/opaque). Solid is the widget color at full opacity; translucent is the same color at the opacity SeekBar value (the SeekBar is disabled in the other two modes, and switching modes never overwrites the stored opacity); transparent is no background at all. **Default is transparent** for fresh installs and for installs that never chose a background; installs that did choose migrate from what the old choice rendered (opaque/light → solid, dark at 90 → translucent, transparent/0 → transparent). The in-app preview now sits on a black backdrop so transparent shows as it looks on a dark wallpaper. The Prayer and Qibla widgets keep the 0.0.3 background behavior.
- **Location label**: "<district>, <city>, <postcode> <CC>" — names only, no "Kecamatan"/"Kabupaten" words, both names even when identical ("Grobogan, Grobogan, 58152 ID"), postcode omitted cleanly when the geocode has none, country code always present (from the geocode, else "ID" for Indonesian coordinates). Jakarta renders kecamatan + kota ("Pasar Manggis, Jakarta Selatan, 12850 ID"). The manual-city fallback now renders in the same format (bundled per-city labels from real Nominatim lookups, e.g. Jakarta's), never a bare city name. Widget and main screen share the one string. Formatter unit-tested with canned Nominatim responses.
- **Highlight box meets the divider**: the divider sits flush under the times row, so the current prayer's inverted box touches the line like the reference — verified pixel-identical times-row position across all three background modes (divider rows 301–304 in every mode; 0.0.3 had a 5 px gap).
- **Tests**: 77 unit tests pass (was 57) — new: WidgetBackground (mode migration + alpha), Geocoder (label formatter on real Nominatim fixtures).
- **Notes**: the Hijri date shows Rajab 20 on Dec 29 while the reference screenshot shows Rajab 19 — that is a calendar-convention difference, not a bug: this app uses Umm al-Qura (20 Rajab in Indonesia on Dec 29, 2026), the original app used the tabular calendar (19 Rajab). The Hijri shift option (±2 days) covers it.

Deferred to the next release (checklist §15): tabbed main screen (D1), per-prayer widget column picker (D3), custom azan file picker (D4), high-latitude selector (D5), notification glimpse/dismiss micro-options (D6), in-app help (D7), auto-scroll to highlight (D8). D2 (full country/city database) is done in 0.0.5.

## v0.0.3 (what's new)

100% copy of the original APK's behavior (ads/analytics/etc. removed), audited feature by feature — see `references/ORIGINAL-FEATURE-CHECKLIST.md` (committed; `references/` is otherwise gitignored).

- **Strip widget rework**: layout matches the user's reference screenshot exactly — Hijri date + pin + location left-aligned on top, 7 times with labels below, solid divider, inverted-box highlight for the current prayer (or the next one, if that option is on). Fixed weighted columns, options change only colors/visibility, preview updates in place — nothing jumps. Full original option set, all live without re-adding: color picker (19 Material groups × 14 variants + opacity SeekBar), background dark/light/transparent/opaque, highlight current/next, 6 Hijri date formats, show/hide Terbit/Duha/Hijri/location, text size, 12h/24h, ID/EN labels. Options live in the Widget options screen (Settings → Widget → Preview) and apply to the real widget immediately.
- **Per-prayer settings**: tap any prayer row → offset (±60 min), alert on/off + minutes before, auto-silent on/off + duration, azan on/off + sound, "use defaults" (global defaults in Settings). Alarms respect them.
- **Auto-silent**: the phone silences itself at a prayer time and restores afterwards (DND if granted, else ringer/music volumes), per prayer or by default. New permission `ACCESS_NOTIFICATION_POLICY`, granted by the user in Settings (with a status row + test-alert button).
- **Imsak + Jumuah**: Imsak row (Fajr − 10 min) and Jumuah on Friday (Dhuhr otherwise), in the main list, the strip, and the monthly timetable.
- **Wake screen**: the prayer alarm now opens a full-screen popup (Azan play/stop, Silent/Restore, nearby mosque, Qibla, Share) — the original's WidgetActivity, without its ad banner. New permission `USE_FULL_SCREEN_INTENT`. Widget cell taps open the same screen.
- **Ongoing notification widget**: persistent prayer-times strip in the notification shade (default ON, like the original), with background/inverse/location/icon options in Settings.
- **Asr juristic**: Shafi (×1) / Hanafi (×2) in Settings; Hanafi Asr runs ~30–90 min later (unit-tested).
- **Hijri shift ±2 days** (was ±1) in Settings.
- **Share**: main-screen Share button shares the full day as text ("Subuh 04:15 @ Jakarta…", original format).
- **Launcher icon**: cream crescent + star on deep green `#065435`, adaptive + legacy PNGs. Verified in the Tinydroid launcher.
- **No ads/tracking**: dex verified clean (no AdMob/Firebase/Play Services/Billing/GDPR strings). The original's StoreActivity/ConsentActivity/Billing were not ported; no dead UI left behind.
- **Tests**: 57 unit tests pass (was 34) — new: StripState highlight-next, WidgetDateFormat (6 formats), ShareHelper, DayTimes (Imsak/Jumuah/strip), MaterialColors picker, Asr Hanafi-vs-Shafi.

Deferred to the next release (checklist §15): tabbed main screen (D1), full country/city database (D2), per-prayer widget column picker (D3), custom azan file picker (D4), high-latitude selector (D5), notification glimpse/dismiss micro-options (D6), in-app help (D7), auto-scroll to highlight (D8).

## v0.0.2 (what's new)

All behind a **More** button on the main screen — the prayer list is untouched.

- **Zakat calculator**: zakat maal 2.5% above the nisab (85 g gold / 595 g silver; gold price typed in or fetched online on tap from metals.live + open.er-api.com, offline fallback = last saved price, treated as stale after 3 h), plus zakat fitrah per the MUI convention (2.5 kg rice per person; the Shafii 1 sha' is ~2.5–2.7 kg). Pure-Kotlin engine (`ZakatEngine`, unit-tested) ported from mihrab-phone's `zakat_engine.dart` rules: data-driven madhhab table, Shafii + gold basis default for Indonesia, Hanafi tests pooled wealth against the lower of the two nisabs. Debts/hawl/karat rules need per-class inputs the UI does not collect, so they are not implemented. Pattern from choubari/Muslim-App (`ZakatCalculator`: nisab = gold × 85.05, zakat = wealth × 0.025) is the minimal baseline the engine supersedes; no code copied from either repo.
- **Qada counter**: missed prayers per prayer (Fajr/Dhuhr/Asr/Maghrib/Isha) **plus missed fasts owed**, repay one by one. Model follows al-azan-compose's generic `Counter` list (six defaults incl. `fast`, one JSON value, decrement clamped at 0, `lastCount`/`lastModified` audit per row, long-press to set the count directly). No code copied.
- **Prayer journal**: per-day 5-prayer checklist + short note, streaks of all-5 days.
- **Fasting tracker**: Ramadan + sunnah (Monday/Thursday, Ayyamul Bidh 13–15 Hijri); suhoor end = Fajr, iftar = Maghrib from the user's location times; streaks + history.
- **Nearby mosques**: OpenStreetMap via the Overpass API (free, no key, no Google Maps) — list with distance + compass direction, tap for details + open-in-maps intent. mihrabi's mosque flow was consulted but its Google Places source was NOT used. No map view in 0.0.2 (osmdroid too heavy for the manual build); list + direction + external-maps intent instead.
- **Quran reader**: offline Arabic (Tanzil Uthmani v1.1, CC BY 3.0, verbatim) + Indonesian translation (Kementerian Agama RI, via AlQuranCloud `id.indonesian`, shown unchanged, free non-commercial use) — both bundled (`res/raw/quran_ar.txt` + `quran_id.txt`, ~2.5 MB raw). Surah list, ayah view, bookmarks. No audio. Structure follows Huda's offline-text record model (surah/verse/content, 6,236 ayahs) and mihrabi's Room shape (ayah/surah tables, 6,236 sentinel) — adapted to bundled pipe-format text + SharedPreferences/JSON because Room cannot be built by the manual pipeline; Huda's richer bookmark model (type/colour/note) was reviewed and simplified to plain bookmarks for 0.0.2.
- **Persistence**: SharedPreferences + JSON (`TrackerStore`), not Room — Room is not declared in `app/build.gradle.kts` and the manual build has no annotation processor (no kapt/KSP), so Room's generated code cannot be produced there. Same data, no new dependency.
- **Strip widget rework**: layout now matches the reference screenshot (times row, divider, labels row; no vertical dividers; proportional bold font — the 0.0.1 monospace clipped "04:15" to "04:1" at 4x1 width). Hijri in bold white, district-level location (Geocoder already returned village/suburb + city + country code), theme-colored highlight kept (reads clearly on the dark strip), per-prayer tap opens the app, new label-language setting (system/ID/EN). Widget state computation (`StripState`) is pure Kotlin with unit tests (`StripStateTest`); CI now runs `./gradlew testDebugUnitTest`.
- **No new permissions.** INTERNET was already declared (Aladhan); the new online fetches (gold price, Overpass) reuse it, on demand only.

## Project structure

```
app/src/main/
├── java/riiwa/shalattime/app/
│   ├── MainActivity.kt            # Hero card + prayer list + countdown
│   ├── QiblaActivity.kt           # Live qibla compass
│   ├── SettingsActivity.kt        # Location / method / appearance / widget / battery
│   ├── CalendarActivity.kt        # Monthly timetable + Hijri month view
│   ├── TasbihActivity.kt          # Dhikr counter
│   ├── DuasActivity.kt / Duas.kt  # Daily duas (bundled text)
│   ├── MoreActivity.kt            # 0.0.2 hub: Zakat/Qada/Journal/Fasting/
│   │                              # Mosques/Quran (ZakatActivity, QadaActivity,
│   │                              # JournalActivity, FastingActivity,
│   │                              # MosquesActivity, QuranActivity,
│   │                              # QuranReaderActivity)
│   ├── WidgetPreviewActivity.kt   # Strip-widget preview render (debug)
│   ├── ThemeHelper.kt             # Preset → colors, night mode, text size
│   ├── data/                      # Prayer.kt (+DUHA), Prefs.kt, DayTimes.kt
│   │                              # TrackerStore.kt (0.0.2: qada/journal/
│   │                              # fasting/bookmarks/zakat/mosque cache),
│   │                              # QuranData.kt (0.0.2: bundled text)
│   ├── engine/                    # PrayerCalculator.java (Phase 2a, DO NOT MODIFY)
│   │                              # HijriDate.kt (HijrahDate + tabular fallback)
│   ├── location/                  # City.kt, LocationResolver.kt, Geocoder.kt
│   ├── online/                    # AladhanClient.kt (HttpURLConnection, cached)
│   │                              # GoldPriceClient.kt, OverpassClient.kt (0.0.2)
│   ├── widget/                    # PrayerWidget, StripWidget, QiblaWidget,
│   │                              # WidgetRefresh, WidgetUpdateWorker/Receiver,
│   │                              # StripState.kt (0.0.2: pure state, tested)
│   ├── notification/              # PrayerAlarmManager/Receiver, BatteryHelper
│   └── qibla/                     # Qibla.java, QiblaBearing.kt, CompassSensor.kt
└── res/
    ├── layout/                    # activity_main/qibla/settings/calendar/
    │                              # tasbih/duas, widget_strip/prayer/qibla
    ├── values/ + values-in/       # strings (EN + ID), colors, themes
    ├── values-night/              # dark-theme colors
    ├── drawable/                  # compass needle, pin
    ├── raw/adhan.mp3              # CC0 adhan (see Attribution)
    │                              # quran_ar.txt (Tanzil Uthmani, CC BY 3.0),
    │                              # quran_id.txt (Kemenag RI, via AlQuranCloud),
    │                              # surah_meta.txt (0.0.2)
    └── xml/                       # widget info, backup/data-extraction rules
```

## Build — GitHub Actions is PRIMARY

Private repo: **https://github.com/riiwa/shalattime**
Workflow `.github/workflows/release.yml` runs `./gradlew assembleRelease`
on ubuntu-latest (JDK 17, `android-actions/setup-android`), signs with the
keystore from GitHub Actions secrets (`ANDROID_KEYSTORE_BASE64`,
`KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` — set via `gh secret set`,
values never printed or logged), uploads the signed APK as a workflow
artifact. On a `v*` tag the release job publishes a **pre-release**
(`prerelease: true`) with the APK attached. The APK is **not** distributed
anywhere public — private repo + workflow artifact only.

```bash
gh repo create riiwa/shalattime --private   # already done
git push origin main
git tag v0.0.1 && git push origin v0.0.1    # triggers the pre-release
gh run list --repo riiwa/shalattime
```

### Local fallback: manual, no Gradle (`build-no-gradle.sh`)
Gradle **cannot run in this sandbox**: the Gradle daemon protocol needs
cross-process TCP on loopback, which the sandbox blocks. So the local build
uses the raw tools directly:

```bash
./build-no-gradle.sh          # signed release APK
DEBUG=1 ./build-no-gradle.sh  # debuggable APK (for Tinydroid --script taps)
```

What it does: `aapt2 compile/link` → `kotlinc` → `javac --release 8`
(Java sources **and** generated `R.java` — kotlinc emits no `.class` for
`.java` sources) → `d8` → `zipalign` → `apksigner` (keystore
`app/keystore.jks`, passwords from `keystore.properties`, never printed).
Outputs: `build-manual/shalattime-release.apk` /
`build-manual/shalattime-debug.apk`. Dependencies live pre-resolved in
`build-deps/` + `build-deps-extracted/`; `tools/build-manifest.py` adds
what Gradle's manifest merger would pull in from the WorkManager AAR.

Prerequisites (already set up on this VM): JDK 21 at
`/home/hatch/.local/share/jdk-21`, Android SDK at `/home/hatch/android-sdk`
(platform 34 + build-tools 34.0.0), kotlinc 1.9.22 at `/home/hatch/kotlinc`.

**Signing**: same keystore as v1.0 (`app/keystore.jks`, gitignored via
`keystore.properties` + `*.jks` — never committed, never printed). Note the
keystore is new, not the original app's key — do not publish as an update
to the original app.

### Verify an APK
```bash
$ANDROID_HOME/build-tools/34.0.0/aapt2 dump badging build-manual/shalattime-release.apk | grep -E "package:|sdkVersion:|uses-permission"
$ANDROID_HOME/build-tools/34.0.0/apksigner verify --verbose build-manual/shalattime-release.apk
```
Expected: `package: name='riiwa.shalattime.app' versionCode='1'
versionName='0.0.1'`, `sdkVersion:'21'`, `targetSdkVersion:'34'`,
`INTERNET` present, and **no** gms/admob/firebase in the dex
(`dexdump` grep).

## Reference research (design/behavior only, clean-room)

Studied as reference, no code copied: kitsuneeesan/jadwal-shalat-widget
(no license — ideas only), meypod/al-azan(-compose) (AGPL-3.0 — ideas
only), metinkale38/prayer-times-android, abbasahamed/salah-app,
abdulwahed-s/prayer-time-plus-kotlin (all Apache-2.0), Mihrab,
cdjalel/Bilal, dzikirqu (GPL-3.0 — ideas only).
Full write-up: `references/COMPARISON.md` (not shipped in the repo —
`references/` and the original-APK decompile `re/` are gitignored).
Adopted: strip-widget exact non-wakeup alarm + render cache, tap-to-refresh,
cache → Aladhan → offline waterfall, last-known-first GPS freshness,
platform Geocoder + Nominatim, Hijri day-shift + maghrib day-start,
per-widget options keyed by widget id (global prefs in this build —
per-widget-id options were not done), monthly timetable / Hijri month view /
tasbih patterns. **Not** adopted: salah-app's documented-but-absent
AlarmManager/WorkManager scheduling (its countdown goes stale — trap
avoided), jadwal's SizeF responsive map (single strip layout, minSdk 21),
midnight/tahajjud (out of scope).

## Attribution

- **Adhan recording**: "Beautiful adhan" by Adam-synagda, CC0 1.0,
  Wikimedia Commons
  (`commons.wikimedia.org/wiki/File:Beautiful_adhan.ogg`), bundled in
  full as `res/raw/adhan.mp3` (154 s, 64 kbps). No other audio is bundled.
- **Duas**: Arabic text is classical hadith (public domain);
  transliteration and the English/Indonesian translations are original.
  Hisnul Muslim was **not** used (license unclear).
- **Hijri dates**: `java.time.chrono.HijrahDate` (Umm al-Qura) cross-checked
  against Aladhan (HJCoSA): 2026-12-29 → 20 Rajab 1448 (exact on all
  6 test dates; tabular fallback within 1 day).
- **Prayer times**: offline engine verified against Aladhan method 20
  (Kemenag) for Jakarta 2026-12-29: Fajr 04:15, Sunrise 05:40/05:41,
  Dhuhr 11:54/11:55, Asr 15:21/15:22, Maghrib 18:09, Isha 19:25/19:26
  (online/offline — within 1 min).
- **Quran text (0.0.2)**: Arabic — Tanzil Quran Text (Uthmani, v1.1),
  Copyright (C) 2007–2026 Tanzil Project, CC BY 3.0, verbatim copies only,
  source tanzil.net. Indonesian translation — Kementerian Agama RI
  (Ministry of Religious Affairs of Indonesia), AlQuranCloud edition
  `id.indonesian`, shown unchanged; translations remain the copyright of
  their translators/publishers and are distributed for free,
  non-commercial use. Full list: `THIRD_PARTY_NOTICES.md`.

## Known limitations / not verified live

- **Widgets**: Tinydroid's launcher has no widget picker, so no widget was
  hosted live. Providers are declared in the manifest, info XMLs are valid,
  and the strip widget renders via the in-app preview (Settings → Widget →
  Preview, debug builds) — verified in 0.0.3 with the exact RemoteViews,
  in dark/light/transparent + a custom color, with per-option screenshots
  proving the layout does not shift. Live widget rendering needs a real launcher.
- **Ongoing notification widget**: posts and renders in the shade (verified
  live in 0.0.3 and again in 0.0.6 — a swipe pulls the shade and the strip
  shows with all 7 times, no app chrome). Fixed in 0.0.3: with a
  transparent background the strip now uses light text colors on a light
  shade card (before the fix the white upcoming times were invisible on the
  white card). Android 12+ caps a collapsed custom view at 48 dp and may
  still apply its own template chrome — the full strip fits expanded; see
  the v0.0.6 notes. The notification channel changed to `shalat_widget_v2`
  in 0.0.6 (`IMPORTANCE_DEFAULT`); the old `shalat_widget` LOW channel is
  orphaned on existing installs and can be deleted in system settings.
- **Alarm → wake screen**: the receiver runs on broadcast (verified live,
  result=0, no crash) and WakeActivity renders when launched directly
  (verified). A live alarm fire was not observed end-to-end: on an unlocked,
  in-use device the full-screen intent correctly shows as a heads-up, not
  as the activity, and Tinydroid exposes no notification/alarm dumpsys to
  confirm the post. The notification-posting code itself is proven (the
  ongoing notification posts fine).
- **GPS**: Tinydroid has no real GPS — the GPS-unavailable fallback path
  (manual city + surfaced note) is what was verified live, not live GPS.
- **Doze / battery exemption**: the exemption prompt never appeared in
  Tinydroid (the VM reports the app already exempt); Settings item fires
  the intent without crashing. Real Doze behavior unobserved.
- **minSdk 21 on old Android**: Tinydroid is API 30 only.
- **Exact-alarm permission** (Android 12+): code path uses
  `setExactAndAllowWhileIdle` with inexact fallback; not tested live.
- **Qibla compass**: Tinydroid has no rotation-vector sensor; the needle
  is static and the "no sensor" fallback shows.
- **Polar regions** (>65° latitude): times may be undefined (solar-transit
  fallback). Algorithm precision ±1–2 min (fine for salat, not astronomy).
- **Tinydroid double-install artifact**: installing the same APK once via
  Tinydroid `--app` and once via `adb install -r` makes its launcher show
  two ShalatTime icons (two code paths for one package). Not an app bug —
  a real phone replaces in place.

## v1.2 candidates — delivered in 0.0.2

Zakat calculator, nearby mosques, fasting tracker, qada counter, prayer
journal, Quran reader — all shipped in 0.0.2 (see above).

## License & legal

Clean-room implementation — no original-app code copied, no GPL/AGPL code
copied, no original-APK assets/branding. Algorithm: standard astronomical
formulas (public domain). Android SDK / AndroidX: Apache 2.0. Adhan audio:
CC0 (see Attribution). Do not publish as an update to the original app.
