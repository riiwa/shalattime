# Testing Guide

All 126 unit tests pass (local manual run, 2026-12-29; 121 in 0.0.6 + 5 TimetableFileTest (custom timetable CSV: parse, ISO dates, findRow, time validation, Imsak/Duha derivation) in 0.0.6). Two methods to run them:

## Method 1: Manual (kotlinc + javac + JUnit)

```bash
export JAVA_HOME=/home/hatch/.local/share/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
cd /home/hatch/workspace/prayer-app

rm -rf /tmp/unittest && mkdir -p /tmp/unittest

# Kotlin sources (main + test) — kotlinc emits no .class for .java files,
# so the Java sources get a separate javac step below.
/home/hatch/kotlinc/bin/kotlinc -J-Xmx2g -jvm-target 1.8 \
  -cp "test-libs/junit-4.13.2.jar:test-libs/hamcrest-core-1.3.jar:test-libs/json-20240303.jar:build-deps-extracted/core-1.12.0/classes.jar:/home/hatch/android-sdk/platforms/android-34/android.jar" -d /tmp/unittest \
  app/src/main/java/riiwa/shalattime/app/engine/PrayerCalculator.java \
  app/src/main/java/riiwa/shalattime/app/engine/PrayerTimes.kt \
  app/src/main/java/riiwa/shalattime/app/qibla/Qibla.java \
  app/src/main/java/riiwa/shalattime/app/qibla/QiblaBearing.kt \
  app/src/main/java/riiwa/shalattime/app/widget/StripState.kt \
  app/src/main/java/riiwa/shalattime/app/widget/WidgetDateFormat.kt \
  app/src/main/java/riiwa/shalattime/app/widget/MaterialColors.kt \
  app/src/main/java/riiwa/shalattime/app/widget/WidgetBackground.kt \
  app/src/main/java/riiwa/shalattime/app/widget/WidgetTapTargets.kt \
  app/src/main/java/riiwa/shalattime/app/qibla/QiblaCompassState.kt \
  app/src/main/java/riiwa/shalattime/app/data/CalculationMethods.kt \
  app/src/main/java/riiwa/shalattime/app/online/NetworkResult.kt \
  app/src/main/java/riiwa/shalattime/app/location/CityDatabase.kt \
  app/src/main/java/riiwa/shalattime/app/widget/CustomColor.kt \
  app/src/main/java/riiwa/shalattime/app/AppFonts.kt \
  app/src/main/java/riiwa/shalattime/app/location/Geocoder.kt \
  app/src/main/java/riiwa/shalattime/app/location/LocationResolver.kt \
  app/src/main/java/riiwa/shalattime/app/location/City.kt \
  app/src/main/java/riiwa/shalattime/app/data/Prayer.kt \
  app/src/main/java/riiwa/shalattime/app/data/Prefs.kt \
  app/src/main/java/riiwa/shalattime/app/data/DayTimes.kt \
  app/src/main/java/riiwa/shalattime/app/data/TimetableFile.kt \
  app/src/main/java/riiwa/shalattime/app/data/ZakatEngine.kt \
  app/src/main/java/riiwa/shalattime/app/engine/HijriDate.kt \
  app/src/main/java/riiwa/shalattime/app/ShareHelper.kt \
  app/src/main/java/riiwa/shalattime/app/online/OverpassClient.kt \
  app/src/main/java/riiwa/shalattime/app/online/AladhanClient.kt \
  app/src/main/java/riiwa/shalattime/app/online/GoldPriceClient.kt \
  app/src/test/java/riiwa/shalattime/app/engine/PrayerCalculatorTest.java \
  app/src/test/java/riiwa/shalattime/app/engine/PrayerTimesTest.kt \
  app/src/test/java/riiwa/shalattime/app/qibla/QiblaTest.java \
  app/src/test/java/riiwa/shalattime/app/qibla/QiblaBearingTest.kt \
  app/src/test/java/riiwa/shalattime/app/widget/StripStateTest.kt \
  app/src/test/java/riiwa/shalattime/app/widget/WidgetDateFormatTest.kt \
  app/src/test/java/riiwa/shalattime/app/widget/MaterialColorsTest.kt \
  app/src/test/java/riiwa/shalattime/app/widget/WidgetBackgroundTest.kt \
  app/src/test/java/riiwa/shalattime/app/widget/WidgetTapTargetsTest.kt \
  app/src/test/java/riiwa/shalattime/app/qibla/QiblaCompassStateTest.kt \
  app/src/test/java/riiwa/shalattime/app/AppFontsTest.kt \
  app/src/test/java/riiwa/shalattime/app/data/CalculationMethodsTest.kt \
  app/src/test/java/riiwa/shalattime/app/online/NetworkResultTest.kt \
  app/src/test/java/riiwa/shalattime/app/location/CityDatabaseTest.kt \
  app/src/test/java/riiwa/shalattime/app/widget/CustomColorTest.kt \
  app/src/test/java/riiwa/shalattime/app/location/GeocoderTest.kt \
  app/src/test/java/riiwa/shalattime/app/data/ZakatEngineTest.kt \
  app/src/test/java/riiwa/shalattime/app/data/DayTimesTest.kt \
  app/src/test/java/riiwa/shalattime/app/ShareHelperTest.kt \
  app/src/test/java/riiwa/shalattime/app/online/OverpassClientTest.kt
  app/src/test/java/riiwa/shalattime/app/location/LocationResolverTest.kt
  app/src/test/java/riiwa/shalattime/app/data/TimetableFileTest.kt

# Java sources (kotlinc resolves but does not emit them)
javac --release 8 -cp "/tmp/unittest:test-libs/junit-4.13.2.jar:test-libs/hamcrest-core-1.3.jar:test-libs/json-20240303.jar" \
  -d /tmp/unittest \
  app/src/main/java/riiwa/shalattime/app/engine/PrayerCalculator.java \
  app/src/main/java/riiwa/shalattime/app/qibla/Qibla.java \
  app/src/test/java/riiwa/shalattime/app/engine/PrayerCalculatorTest.java \
  app/src/test/java/riiwa/shalattime/app/qibla/QiblaTest.java

# Run (kotlin-stdlib.jar MUST be on the runtime classpath or every
# Kotlin test fails with NoClassDefFoundError; json-20240303.jar is the
# real org.json — android.jar's copy is stubbed)
java -cp "/tmp/unittest:test-libs/junit-4.13.2.jar:test-libs/hamcrest-core-1.3.jar:test-libs/json-20240303.jar:/home/hatch/kotlinc/lib/kotlin-stdlib.jar" \
  org.junit.runner.JUnitCore \
  riiwa.shalattime.app.engine.PrayerCalculatorTest \
  riiwa.shalattime.app.engine.PrayerTimesTest \
  riiwa.shalattime.app.qibla.QiblaTest \
  riiwa.shalattime.app.qibla.QiblaBearingTest \
  riiwa.shalattime.app.widget.StripStateTest \
  riiwa.shalattime.app.widget.WidgetDateFormatTest \
  riiwa.shalattime.app.widget.MaterialColorsTest \
  riiwa.shalattime.app.widget.WidgetBackgroundTest \
  riiwa.shalattime.app.widget.WidgetTapTargetsTest \
  riiwa.shalattime.app.qibla.QiblaCompassStateTest \
  riiwa.shalattime.app.AppFontsTest \
  riiwa.shalattime.app.data.CalculationMethodsTest \
  riiwa.shalattime.app.online.NetworkResultTest \
  riiwa.shalattime.app.location.CityDatabaseTest \
  riiwa.shalattime.app.widget.CustomColorTest \
  riiwa.shalattime.app.location.GeocoderTest \
  riiwa.shalattime.app.data.ZakatEngineTest \
  riiwa.shalattime.app.data.DayTimesTest \
  riiwa.shalattime.app.ShareHelperTest \
  riiwa.shalattime.app.online.OverpassClientTest \
  riiwa.shalattime.app.location.LocationResolverTest \
  riiwa.shalattime.app.data.TimetableFileTest
```

**Result**: `OK (126 tests)`

## Method 2: Gradle (CI runs this before the build)

```bash
export ANDROID_HOME=/home/hatch/android-sdk
export JAVA_HOME=/home/hatch/.local/share/jdk-21
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
cd /home/hatch/workspace/prayer-app

./gradlew testDebugUnitTest
```

CI (`.github/workflows/release.yml`) runs `testDebugUnitTest` on every
push to main / v* tag before `assembleRelease`.

## Test Coverage

### PrayerCalculatorTest (5 tests)
1. `testJakartaPrayerTimes20261229` — Order, noon alignment
2. `testAngleConfigurationAffectsFajrAndIsha` — Angle changes
3. `testMinuteOffsetsAdjustPrayerTimes` — Offset tuning
4. `testDateRolloverPastMidnight` — Date boundary
5. `testSihatKemenagPreset` — 18°/18° preset

### QiblaTest (5 tests)
1. `testQiblaFromJakartaApproximately295Degrees` — Jakarta bearing
2. `testQiblaFromMeccaItself` — Edge case (at Kaaba)
3. `testQiblaFromVariousIndonesianCities` — Multi-city validation
4. `testQiblaBearingNormalizedTo0To360` — Range check
5. `testQiblaBearingCloseToKaaba` — 1 km north check

### PrayerTimesTest (5 tests, 0.0.2 — the Kotlin engine was untested in 0.0.1)
Covers the previously-unused `engine/PrayerTimes.kt`. Two pre-existing
bugs found and fixed while getting this suite green: Asr altitude used
`atan(cotan) − 90°` (pushed Asr after Maghrib) and `calculateAsr` used
`TimeZone.getDefault()` instead of the date's timezone, and
`julianToMillis` wrongly subtracted the timezone offset (shifted every
time 7 h early for Jakarta). The app itself uses `PrayerCalculator.java`
(not this engine), so no user-facing behavior changed.

### QiblaBearingTest
Bearing math for the qibla compass (see the test file for cases).

### StripStateTest (5 tests, 0.0.2)
Widget state computation: current-prayer highlight (window semantics),
next prayer for the alarm, before-Fajr / after-Isha edges, exact-moment
boundary, Sunrise/Duha visibility toggles.

### WidgetBackgroundTest (9 tests, 0.0.4)
Strip-widget background modes: fresh install / never-chose ->
transparent, legacy transparent / opacity 0 -> transparent, legacy
opaque / light (opacity 100) -> solid, legacy dark at 90 ->
translucent, stored mode wins, unknown values fall back to
migration, background alpha per mode and SeekBar opacity.

### GeocoderTest (11 tests, 0.0.4)
Location-label formatter "<district>, <city>, <postcode> <CC>" on
canned Nominatim responses (real responses fetched 2026-12-29):
identical kecamatan/kabupaten names both shown ("Grobogan, Grobogan,
58152 ID"), missing postcode (no dangling comma), Jakarta kecamatan +
kota ("Pasar Manggis, Jakarta Selatan, 12850 ID"), distinct names,
county-before-city (Purwodadi/Grobogan), "Kota " prefix strip,
numeric-only part dropped ("03"), missing country code -> "ID" for
Indonesian coordinates, null with no usable parts, names-only outside
Indonesia, resolveCountryCode rules.

### ZakatEngineTest (6 tests, 0.0.2)
Nisab math (85 g gold / 595 g silver), 2.5% due/not-due, Hanafi lower-of-two
nisab vs Shafii gold nisab, no-price edge, fitrah 2.5 kg/person.

### OverpassClientTest (3 tests, 0.0.2)
Canned Overpass JSON: node/way/relation parsing via `center`, name /
`name:id` / unnamed handling, distance-sorted output, haversine + bearing
+ compass sanity, empty/garbage bodies. The live fetch is NOT covered —
overpass-api.de returns 406 for this VM's egress IP and metals.live is
unreachable from it, so online fetches stay declared-only (see README).

## Test Coverage

### PrayerCalculatorTest (5 tests)
1. `testJakartaPrayerTimes20261229` — Order, noon alignment
2. `testAngleConfigurationAffectsFajrAndIsha` — Angle changes
3. `testMinuteOffsetsAdjustPrayerTimes` — Offset tuning
4. `testDateRolloverPastMidnight` — Date boundary
5. `testSihatKemenagPreset` — 18°/18° preset

### QiblaTest (5 tests)
1. `testQiblaFromJakartaApproximately295Degrees` — Jakarta bearing
2. `testQiblaFromMeccaItself` — Edge case (at Kaaba)
3. `testQiblaFromVariousIndonesianCities` — Multi-city validation
4. `testQiblaBearingNormalizedTo0To360` — Range check
5. `testQiblaBearingCloseToKaaba` — 1 km north check

## Expected Output

```
JUnit version 4.13.2
.Jakarta 2026-12-29 prayer times (Kemenag Indonesia 20°/18°):
  Fajr:    2026-12-29 04:15:46
  Sunrise: 2026-12-29 05:41:02
  Dhuhr:   2026-12-29 11:55:24
  Asr:     2026-12-29 15:22:32
  Maghrib: 2026-12-29 18:09:47
  Isha:    2026-12-29 19:26:00
.
Jakarta 2026-12-29 prayer times (Sihat Kemenag 18°/18°):
  Fajr:    2026-12-29 04:24:49
  Sunrise: 2026-12-29 05:41:02
  Dhuhr:   2026-12-29 11:55:24
  Asr:     2026-12-29 15:22:32
  Maghrib: 2026-12-29 18:09:47
  Isha:    2026-12-29 19:26:00
...
Time: 0.084

OK (5 tests)

JUnit version 4.13.2
.Qibla bearing from Jakarta: 295.1517362622441°
..
Qibla bearings from Indonesian cities:
  Jakarta: 295.2°
  Surabaya: 294.0°
  Medan: 292.8°
  Makassar: 292.5°
  Denpasar: 293.8°
.Qibla bearing from Mecca: 0.0°
.Qibla bearing 1 km north of Kaaba: 180.0°

Time: 0.061

OK (5 tests)
```

## Dependencies

- **JUnit 4.13.2**: `test-libs/junit-4.13.2.jar`
- **Hamcrest Core 1.3**: `test-libs/hamcrest-core-1.3.jar`

Both are bundled in the project (`test-libs/` directory).
