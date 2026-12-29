# Testing Guide — Phase 2a

All unit tests pass. Two methods to run them:

## Method 1: Manual (Used for Phase 2a)

```bash
export JAVA_HOME=/home/hatch/.local/share/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
cd /home/hatch/workspace/prayer-app

# Compile
javac -cp "test-libs/junit-4.13.2.jar" -d test-out \
  app/src/main/java/riiwa/shalattime/app/engine/PrayerCalculator.java \
  app/src/main/java/riiwa/shalattime/app/qibla/Qibla.java \
  app/src/test/java/riiwa/shalattime/app/engine/PrayerCalculatorTest.java \
  app/src/test/java/riiwa/shalattime/app/qibla/QiblaTest.java

# Run
java -cp "test-out:test-libs/junit-4.13.2.jar:test-libs/hamcrest-core-1.3.jar" \
  org.junit.runner.JUnitCore \
  riiwa.shalattime.app.engine.PrayerCalculatorTest \
  riiwa.shalattime.app.qibla.QiblaTest
```

**Result**: 10 tests, all passing

## Method 2: Gradle (Phase 2b when wrapper is functional)

```bash
export ANDROID_HOME=/home/hatch/android-sdk
export JAVA_HOME=/home/hatch/.local/share/jdk-21
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$PATH"
cd /home/hatch/workspace/prayer-app

./gradlew testDebugUnitTest
```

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
