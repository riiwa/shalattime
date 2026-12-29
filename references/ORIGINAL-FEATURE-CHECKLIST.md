# Original APK — full feature checklist (audit of Prayer Times & Qibla 2.5.3)

Source: `~/workspace/user/files/Prayer_Times_and_Qibla_2.5.3_APKPure_0_hh0x.apk`,
decompiled in `re/` (apktool 2.9.3 + jadx 1.5.0). See `re/RE-REPORT.md`.
Package `prayer.alert.nine`, versionCode 51, targetSdk 25, minSdk 14.
**License line:** the original APK is NOT open source. Everything below is
*behavior* ported by re-implementation in our own code; no decompiled code
was copied verbatim. Ad/tracking/billing components are listed only to be
explicitly **excluded**.

Status column: ✅ in 0.0.2 · 🆕 added in 0.0.3 · ⏭️ deferred (next release) ·
❌ deliberately NOT ported (with reason).

## 1. Main screen — 3 tabs (MainActivity: ViewPager + TabLayout)

| # | Original behavior | Source | 0.0.3 status |
|---|---|---|---|
| 1.1 | Tab 1: Menu — Theme / Defaults / Notifications / General / Calculation / Timetable / Nearby Mosque (geo intent) / Share | MenuFragment.java | ✅ destinations exist (Settings sections, Calendar, Mosques via Overpass, Share added 🆕); layout differs — ShalatTime uses buttons + More hub, not tabs ⏭️ tabbed main screen deferred |
| 1.2 | Tab 2: Clock — prayer list, big live countdown HH:MM:SS (33 ms tick), tap countdown → Snackbar with next prayer + countdown | ClockFragment.java | ✅ live countdown + hero card; 🆕 tap countdown → Snackbar equivalent (tap hero countdown shows next-prayer Snackbar) |
| 1.3 | Tab 3: Compass — live qibla compass (rotation sensor), bearing + distance | CompassFragment.java, CompassView.java | ✅ QiblaActivity |
| 1.4 | Toolbar share menu (share today's times) | MainActivity.java menu_share | 🆕 Share button on main screen (ACTION_SEND text, today's times + Hijri + location) |
| 1.5 | Remembers last tab (`pager_tab`) | MainActivity.onStop | ⏭️ (single-screen main; N/A until tabs exist) |
| 1.6 | Header: location name (tap → LocationActivity), search + nearby buttons, Hijri date line, download progress bar | ClockFragment.setLocationView | ✅ location label + Hijri; 🆕 tap location → Settings (city picker); search/nearby = GPS auto + manual city (no separate LocationActivity — see 6.x) |

## 2. Prayer list (ClockFragment) — 9 slots

Slots: 0 Imsak, 1 Subuh, 2 Syuruk, 3 Dhuha, 4 Zohor, 5 Jumaat, 6 Asar,
7 Maghrib, 8 Isyak (`SolatData`: IMSAK=0 … ISYAK=8, TOTAL=9).
`skipTime`: Dhuhr hidden on Friday, Jumaat hidden otherwise.
`getCurrentPrayer` = last slot whose time has started; `getHighlightIndex`
= current, or next when `hlg_next` is on; `getUpcomingDisplay` = next
displayed slot. Imsak = Fajr − 10 min (non-Turkey). Dhuha = sunrise +
⅓ × (Dhuhr − sunrise) — ShalatTime keeps its own sunrise + 20 min
(default, adjustable), which is the 0.0.1/0.0.2 improvement.

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 2.1 | Imsak row (Fajr − 10 min) | 🆕 added to main list |
| 2.2 | Dhuha row | ✅ (0.0.1) |
| 2.3 | Friday: Zohor row becomes Jumaat | 🆕 added (label swap on Friday, same Dhuhr time) |
| 2.4 | Tap a prayer row → per-prayer settings (PrayerPrefFragment) | 🆕 PrayerSettingsActivity (offset, alert on/off + minutes-before, auto-silent + duration, azan on/off + sound, use-defaults) |
| 2.5 | Row tags: alert bell icon, "Azan" / "Silent" tags (`show_tag`) | 🆕 tags on main-list rows |
| 2.6 | Small time text toggle (`small_time_text`) | ✅ text size S/M/L covers it |
| 2.7 | Show/hide countdown (`show_countdown`) | ✅ countdown always shown (hero + next row) |
| 2.8 | Show all prayers vs widget-label subset (`app_label`) | ✅ all shown; widget subset stays widget-only |
| 2.9 | Highlight = current prayer row in widget color; next when `hlg_next` | ✅ highlight current (theme color); 🆕 widget highlight current/next option |
| 2.10 | Auto-scroll list to highlighted prayer | ⏭️ not ported (RecyclerView shows all 9; no scroll needed on most screens) |

## 3. Prayer-time calculation (SolatData / SolatCalc)

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 3.1 | Custom solar engine; presets incl. Sihat Kemenag Indonesia (Fajr 18° / Isha 18°), MUIS, JAKIM, Umm al-Qura (Isha +90 min) | ✅ Kemenag 20°/18° default, Sihat 18°/18°, custom angles (0.0.1/0.0.2 — Kemenag 20° is the correct official value; the original's 18° Fajr is *not* copied) |
| 3.2 | Per-prayer minute offsets (`prayer_offset_N`, ±, reset-all) | ✅ per-prayer offsets (0.0.1) + 🆕 editable per prayer in PrayerSettingsActivity |
| 3.3 | Asr juristic: Shafi (factor 1) / Hanafi (factor 2) | 🆕 setting added (engine already took the factor) |
| 3.4 | High-latitude rule selector | ⏭️ not ported (engine has solar-transit fallback; polar regions out of scope) |
| 3.5 | Custom timezone + use-device-timezone toggle | ✅ by design: GPS mode uses device tz, manual city uses city tz |
| 3.6 | "File times": downloaded monthly timetable file per location (server-side, `use_file_time`, default ON) + custom file; calc as fallback | ❌ NOT ported — the abandoned app's timetable server is dead; replaced by the 0.0.1/0.0.2 improvement: offline engine + opt-in Aladhan online fetch with cache |
| 3.7 | Maghrib/Isha angle-vs-minutes base selector | ✅ covered by custom angles + offsets |
| 3.8 | Per-prayer alert time (minutes before), alert enable per prayer | 🆕 PrayerSettingsActivity + PrayerAlarmManager respects them |

## 4. Alarms, notifications, silent mode, wake screen

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 4.1 | Alarm at each prayer (AlarmScheduler, boot + timezone/date reschedule) | ✅ PrayerAlarmManager + BootReceiver (0.0.1) |
| 4.2 | Notification: prayer name + countdown, tap → app; actions Azan / Silent; custom style (background, inverse text, location, icon); sound/light/vibrate/glimpse/dismiss options | ✅ notification on alarm; 🆕 full-screen WakeActivity on alarm (Azan play/stop, Silent, Mosque, Qibla, Share — port of WidgetActivity) |
| 4.3 | Ongoing "notification widget": persistent notification showing the strip widget (widget_notification, default ON) | 🆕 OngoingNotification (toggle + background/inverse/location/icon options, updated on every widget refresh) |
| 4.4 | Auto-silent during prayer (per prayer, duration default 20 min, vibrate option, saves + restores ringer mode/volume/DND filter) | 🆕 SilentManager (DND if granted, else ringer-mode silent; auto-restore alarm) |
| 4.5 | Azan playback at prayer time (per-prayer on/off, custom sound file, volume, short/full) | ✅ bundled CC0 adhan per prayer (0.0.1); 🆕 per-prayer azan on/off; custom sound file picker ⏭️ deferred (needs storage permission flow) |
| 4.6 | Alert test button (fire a test notification) | 🆕 "Send test alert" in Settings → Notifications |
| 4.7 | Foreground service toggle + "Important" diagnostics (autostart, DND access, Doze, AlarmManager method, Play Services) | ✅ battery-exemption prompt (0.0.1); 🆕 DND-access row (needed for auto-silent); Play-Services row ❌ not ported (no Play Services in this app) |
| 4.8 | Wake screen on lock screen (WakeActivity + WakeFragment) | 🆕 WakeActivity (see 4.2) |
| 4.9 | `RINGER_MODE_CHANGED` / DND restore handling | 🆕 SilentManager restore path |

## 5. Widget (AlarmReceiver as provider + WidgetBuilder)

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 5.1 | Single 4×1 strip provider, min 280×40dp, `updatePeriodMillis` 30 min, `resizeMode` horizontal\|vertical | ✅ StripWidget (15-min backstop + exact-alarm refresh) |
| 5.2 | Header: Hijri date + pin + location (district/city/country), info text in preview mode | ✅ + 🆕 exact reference match (see 5.10) |
| 5.3 | Prayer columns: `widget_item` × N (default 6: Subuh, Syuruk, Zohor, Asar, Maghrib, Isyak), time 15sp / label 13sp, 2dp accent divider under each time | ✅ 7 columns incl. Duha; 🆕 divider + sizes match reference |
| 5.4 | Current prayer: time cell background = widget color, time text = on-color, label = widget color; low-contrast color → alternate label view | 🆕 reference inverted box (white box + black text on dark strip; black box + white text on light) |
| 5.5 | Background modes (widget_background): 0 Opaque / 1 Translucent (default) / 2 Transparent light / 3 Transparent dark; drop-shadow text on translucent/transparent | ✅ dark/light/transparent (0.0.2); 🆕 4th mode Opaque + 🆕 opacity SeekBar (applies to background alpha) |
| 5.6 | Widget color picker: 19 Material groups × 14 variants (ColorPickerView: GridView + opacity/variant SeekBar, `Seal(group_variant)`, e.g. `Green_600`), stored as `widget_color` string | 🆕 WidgetColorPicker (own implementation of the same behavior: 19-group grid + variant SeekBar + live summary; no decompiled code copied) |
| 5.7 | Widget label picker: which prayers show (`widget_label`, MultiSelect, default {1,2,4,6,7,8}) | ✅ Terbit/Duha toggles (0.0.2); per-prayer picker for the strip ⏭️ deferred — columns are fixed at 7 for layout stability (see 5.11) |
| 5.8 | Highlight next instead of current (`hlg_next`) | 🆕 option added |
| 5.9 | Label locale (ID/EN/AR…), date format (6 formats: Hijri only / weekday+Hijri / Gregorian / weekday+Gregorian / short / short+weekday) | ✅ ID/EN/system labels (0.0.2); 🆕 date-format option (6 formats, Hijri-only default = reference) |
| 5.10 | **Reference screenshot match**: dark strip, "Rajab 19, 1448" + pin + "Kecamatan Grobogan, ID" on one left-aligned line, 7 times, white inverted highlight box on Duha, solid white divider, grey labels | 🆕 fixed: left-aligned top line, reference Hijri format (no "H" suffix), inverted-box highlight, solid divider, tight padding — verified side-by-side |
| 5.11 | Layout stability: fixed weighted columns, options change colors/visibility only | 🆕 fixed: equal-weight columns, hidden columns INVISIBLE (slot kept), top-row items INVISIBLE (position kept), preview re-renders in place — verified by toggling every option with a screenshot after each |
| 5.12 | Live apply: every option change calls `WidgetBuilder.Update` immediately, no re-add | ✅ (0.0.2) + 🆕 live preview in WidgetOptionsActivity updates in place |
| 5.13 | Tap a prayer cell → WidgetActivity popup for that prayer (name, time/countdown, Azan, Silent, Mosque, Qibla, Share) | 🆕 tap cell → WakeActivity (same actions, see 4.2) |
| 5.14 | Tap header → MainActivity | ✅ tap top row refreshes; tap times/labels opens app (0.0.2) · 🆕 0.0.5: tap header/top line → **widget settings** (WidgetPreviewActivity, the widget options screen — corrected per the user, NOT the main screen); tap elsewhere on the widget → main screen; tap a prayer → wake popup (unchanged). Wiring: `widget/WidgetTapTargets.kt` (constants ARE the wiring via `Class.forName`), unit-tested (`WidgetTapTargetsTest`); real-launcher tap declared-only (no widget picker in Tinydroid), verified in code + in the preview's exact RemoteViews |
| 5.15 | Widget config UI: no separate config activity in the original — options live in Settings → Theme (ColorPreference + ListPreference + MultiSelect) | 🆕 WidgetOptionsActivity: live preview + all widget controls in one screen (superset of the original's Theme screen; bridge draft B's per-widget JSON blob NOT adopted — the original uses flat global prefs, and so do we) |
| 5.16 | Update: `AlarmReceiver` on BOOT / DATE_CHANGED / TIMEZONE_CHANGED / POWER_CONNECTED + exact alarm at next transition | ✅ exact non-wakeup alarm at earliest {next prayer, midnight} + 1 s (al-azan pattern) + WorkManager net |

## 6. Location (LocationActivity, LocationFinder, LocationUpdateService)

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 6.1 | GPS auto-location (FusedLocationProvider + LocationManager fallback), background updates | ✅ GPS auto on launch (0.0.1) |
| 6.2 | Manual country → city picker (from downloaded location files) | ✅ 10 bundled Indonesian cities (0.0.1); full country/city DB ⏭️ deferred |
| 6.3 | Reverse-geocode to district/city/country label | ✅ Geocoder + Nominatim (0.0.1) |
| 6.4 | Auto method by country (Kemenag for ID etc.) | ✅ (0.0.1) |
| 6.5 | Location file download per city (dead server) | ❌ not ported — see 3.6 |
| 6.6 | Nearby-mosque geo intent (`geo:0,0?q=mosque`) | ✅ MosquesActivity (Overpass list, 0.0.2 — better than the intent); 🆕 geo intent kept as the "open in maps" action |

## 7. Qibla (CompassFragment / CompassView / DeviceOrientation)

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 7.1 | Live compass, qibla arrow at bearing − north, Kaaba 21.4225°N 39.8262°E | ✅ QiblaActivity (0.0.1) |
| 7.2 | Bearing + distance display | ✅ (0.0.1) |
| 7.3 | Qibla widget (static bearing + distance) | ✅ (0.0.1) |

## 8. Timetable (TableActivity)

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 8.1 | Monthly grid (date + 6 prayer columns), month prev/next, tap row to highlight, scroll to today | ✅ CalendarActivity monthly timetable (0.0.1/0.0.2 — RecyclerView, today highlighted) |
| 8.2 | File-vs-calc toggle, download dialog (Google Drive link, dead) | ❌ file toggle not ported (no file source); calc = offline engine, online = Aladhan |
| 8.3 | File-sourced times shown bold-monospace | ❌ N/A (no file source) |

## 9. Settings (SettingsActivity: headers General / Theme / Calc / Default / Notify + per-prayer)

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 9.1 | General: location picker, auto-location (default OFF in original), Hijri offset (−2…+2 days), Hijri day starts at Maghrib (default ON) | ✅ auto-location default ON (0.0.1 improvement), Hijri shift −1/0/+1; 🆕 Hijri offset range extended to ±2; maghrib day-start ✅ already in HijriDate |
| 9.2 | Theme: widget color, widget background, highlight-next, label locale, date format, widget labels, show countdown, show all, small time, show tag | ✅/🆕 all covered (see §2, §5) |
| 9.3 | Calc: method presets, Fajr/Isha angles, Maghrib/Isha angle-vs-minutes, Asr juristic, high-latitude, custom tz, per-prayer offsets screen | ✅ mostly (0.0.1/0.0.2) + 🆕 Asr juristic; high-latitude ⏭️ |
| 9.4 | Default (alerts/silent/azan): alert minutes-before, alert enable set, silent duration, silent enable set, silent vibrate, azan sound picker, azan enable set, force-azan | 🆕 per-prayer settings + global defaults section in Settings; force-azan ❌ not ported (plays azan even in silent mode — conflicts with silent behavior; documented) |
| 9.5 | Notify: notification widget + background/inverse/location/icon, notification sound/light/vibrate/glimpse/dismiss/custom | 🆕 notification-widget section (see 4.3); sound/light/vibrate: notification channel defaults; glimpse/dismiss/custom ⏭️ minor |
| 9.6 | Help / Privacy / Premium / Share / More (General → Support) | ❌ Premium/Privacy (ads) NOT ported; ✅ Share (see 1.4); Help = README/about ⏭️ |
| 9.7 | Per-prayer settings screens (header_prayers) | 🆕 PrayerSettingsActivity |

## 10. Media / azan sound (MediaActivity)

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 10.1 | Azan sound picker: bundled sounds + custom audio file from storage | ✅ bundled CC0 adhan (0.0.1); custom file ⏭️ deferred |
| 10.2 | Per-prayer sound choice | ✅ (0.0.1) + 🆕 on/off per prayer |

## 11. Hijri date (HijriData / Ummalqura)

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 11.1 | Umm al-Qura conversion (local algorithm), day offset, Maghrib day-start | ✅ HijrahDate + tabular fallback, shift, maghrib flip (0.0.1) |
| 11.2 | 6 date formats (Gregorian+Hijri combos) + locale month names | 🆕 widget date-format option (6 formats); main screen keeps Gregorian + Hijri lines |

## 12. Share (ShareUtils)

| # | Original behavior | 0.0.3 status |
|---|---|---|
| 12.1 | Share one prayer ("Name HH:mm @ Location. countdown.") or the full day (date + all times) as text | 🆕 full-day share from main screen; per-prayer share from WakeActivity |
| 12.2 | Share dialog with preview layout | ✅ Android share sheet (simpler, same result) |

## 13. EXCLUDED — ads, tracking, billing, dead Google dependencies

| Component | Source | Status |
|---|---|---|
| AdMob (App ID `ca-app-pub-9273339139411834~…`, 4 ad units, banner + exit interstitial, SMART_BANNER) | StoreManager, AdActivity, MobileAdsInitProvider | ❌ NOT ported — no ads, no AdMob SDK, no ad views, no `adContainer` |
| Firebase Analytics / Crashlytics (disabled in original manifest, SDK present) | manifest meta-data, Fabric API key | ❌ NOT ported — no Firebase at all |
| Google Play Billing (premium removes ads) + StoreActivity + Security RSA check | BillingManager, StoreActivity | ❌ NOT ported — nothing to buy (no ads to remove) |
| GDPR ConsentActivity + `KEY_NPA` / `KEY_SHOW_CONSENT` / `KEY_EEA` | ConsentActivity | ❌ NOT ported — nothing to consent to |
| Google Maps API key (manifest meta-data) + Play Services Location/Maps | manifest, LocationFinder (FusedLocationProvider) | ❌ NOT ported — LocationManager only, OSM/Nominatim/Overpass instead |
| FanManager (dead ad code) | FanManager.java (5 lines, empty) | ❌ not ported |
| RemoteCfg (remote config fetch) | MainActivity.onCreate | ❌ not ported — no remote config |
| `READ/WRITE_EXTERNAL_STORAGE` (media files), `BILLING`, `ACCESS_NOTIFICATION_POLICY`* | manifest | Storage/Billing ❌ not requested; `ACCESS_NOTIFICATION_POLICY` 🆕 added in 0.0.3 (genuinely needed for auto-silent DND — declared with reason, not for ads) |

## 14. 0.0.1/0.0.2 improvements kept (not in the original)

Duha (sunrise + offset), monthly timetable + Hijri month view, tasbih
counter, daily duas, per-prayer adhan sound, More hub (zakat, qada,
journal, fasting, mosques via Overpass, Quran reader), online Aladhan
times (opt-in), auto method by country, theme presets + dark mode,
next-prayer + qibla widgets, battery-exemption flow, exact-alarm +
WorkManager widget refresh. None removed in 0.0.3.

## 15. Deferred to the next release (explicitly not shrunk silently)

- D1. Tabbed main screen (Menu / Clock / Compass) — destinations identical today, navigation differs.
- D2. Full country → city location database (10 Indonesian cities today).
- D3. Widget per-prayer column picker (strip columns fixed at 7 for stability).
- D4. Custom azan audio file picker (per-prayer sound choice exists; custom files don't).
- D5. High-latitude prayer rule selector.
- D6. Notification glimpse/dismiss/custom-style micro-options.
- D7. Help/about screen in-app (README covers it).
- D8. Auto-scroll main list to the highlighted prayer.
