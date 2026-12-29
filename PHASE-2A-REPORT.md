# Phase 2a Report: Scaffold + Prayer Engine

**Completed**: 2024-12-29  
**Session**: Non-interactive (Kiro CLI)

## Deliverables

### 1. Android SDK Installation ✅
- **ANDROID_HOME**: `/home/hatch/android-sdk`
- **Components**:
  - Command-line tools (latest, 11076708)
  - Platform-tools (adb 1.0.41)
  - Build-tools and SDK Platform 34 will be fetched by Gradle on first build
- **Java**: OpenJDK 21 (`/home/hatch/.local/share/jdk-21/bin`)
- **Tools verified**: `java -version`, `adb --version`

### 2. Project Scaffold ✅
- **Package**: `org.salattime.app`
- **App name**: SalatTime
- **SDK levels**: minSdk 21, targetSdk 34, compileSdk 34
- **Build system**: Gradle 8.4 with Kotlin 1.9.22, Android Gradle Plugin 8.3.0
- **Dependencies**: AndroidX Core, AppCompat, Material 3, ConstraintLayout
- **Permissions**: `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` only
- **Privacy**: No ads, no trackers, no INTERNET permission — fully offline

### 3. Prayer Times Engine ✅
**File**: `app/src/main/java/org/salattime/app/engine/PrayerCalculator.java`

- **Algorithm**: Clean-room implementation of standard angle-based prayer times
- **Math**: Julian day, solar transit, equation of time, solar declination, hour angle
- **Configurable**:
  - Fajr angle (default 20° for Kemenag Indonesia)
  - Isha angle (default 18°)
  - Asr shadow factor (1 = Shafi, 2 = Hanafi)
  - Maghrib minutes after sunset
  - Per-prayer minute offsets
- **Presets**:
  - Kemenag Indonesia: 20°/18° (official standard)
  - Sihat Kemenag: 18°/18° (original app's preset)
- **No Android dependencies**: Pure Java, unit-testable

### 4. Qibla Bearing ✅
**File**: `app/src/main/java/org/salattime/app/qibla/Qibla.java`

- **Formula**: Great-circle initial bearing (spherical geodesy)
- **Target**: Kaaba (21.4225°N, 39.8262°E)
- **Implementation**: Pure math (no Google Maps SphericalUtil dependency)
- **Output**: Bearing 0–360° clockwise from North

### 5. Location Support ✅
**Files**:
- `app/src/main/java/org/salattime/app/location/City.kt` (bundled city list)
- `app/src/main/java/org/salattime/app/qibla/CompassSensor.kt` (sensor wrapper for Phase 2b)

- **Cities**: 10 major Indonesian cities with lat/lon/timezone
- **GPS support**: Structure ready for `LocationManager` integration (Phase 2b)

### 6. Unit Tests ✅
**Files**:
- `app/src/test/java/org/salattime/app/engine/PrayerCalculatorTest.java`
- `app/src/test/java/org/salattime/app/qibla/QiblaTest.java`

**Test results**: 10 tests, all passing

#### Prayer Calculator Tests (5/5 ✅)
1. ✅ Jakarta 2026-12-29 prayer times (order: Fajr < Sunrise < Dhuhr < Asr < Maghrib < Isha)
2. ✅ Dhuhr near local noon (11:55 WIB, within expected range)
3. ✅ Angle changes affect Fajr/Isha (20° Fajr earlier than 18°)
4. ✅ Minute offsets work (+5 min Fajr, -2 min Dhuhr verified)
5. ✅ Date rollover handled (Dec 29 vs Dec 30 different times)

#### Qibla Tests (5/5 ✅)
1. ✅ Jakarta qibla bearing: 295.2° (expected ~295° WNW)
2. ✅ Mecca itself: 0° (edge case handled)
3. ✅ Various Indonesian cities: all valid bearings (290–295° range)
4. ✅ Bearing normalized to 0–360°
5. ✅ 1 km north of Kaaba: 180° (points south)

## Computed Prayer Times for Verification

**Jakarta (-6.2088, 106.8456) on 2026-12-29**:

### Kemenag Indonesia (20°/18°)
```
Fajr:    04:15:46 WIB
Sunrise: 05:41:02 WIB
Dhuhr:   11:55:24 WIB
Asr:     15:22:32 WIB
Maghrib: 18:09:47 WIB
Isha:    19:26:00 WIB
```

### Sihat Kemenag (18°/18°)
```
Fajr:    04:24:49 WIB  (9 min later than 20° Fajr)
Sunrise: 05:41:02 WIB
Dhuhr:   11:55:24 WIB
Asr:     15:22:32 WIB
Maghrib: 18:09:47 WIB
Isha:    19:26:00 WIB
```

**Qibla from Jakarta**: 295.2° (WNW direction)

## Sanity Checks ✅
- [x] Prayer times in correct order (Fajr → Sunrise → Dhuhr → Asr → Maghrib → Isha)
- [x] Dhuhr near local solar noon (~11:55 for Jakarta, within ±15 min of 12:00)
- [x] Maghrib near sunset (~18:09, tropical sunset time reasonable)
- [x] Fajr/Isha twilight angles affect respective times as expected
- [x] Qibla from Jakarta ~295° (matches expected WNW bearing to Mecca)
- [x] Qibla from multiple cities all valid (0–360° range)
- [x] Date rollover works (different days → different times)

## What's NOT Built (Phase 2b)
- UI (activities, fragments, layouts)
- Home screen widget
- APK build
- Alarms and notifications
- Settings persistence (SharedPreferences)

## Technical Notes

### SDK Installation Challenges
Network timeouts prevented direct `sdkmanager` usage and Gradle wrapper JAR downloads. Workaround:
- Downloaded platform-tools manually
- Compiled tests with `javac` and `JUnit` JARs
- Gradle wrapper structure created but initial build will download build-tools on demand

### Implementation Choices (Ponytail Ladder)
1. **Reuse existing**: N/A (new project)
2. **Standard library**: Used `java.util.Calendar`, `java.lang.Math` for all calculations
3. **Installed dependency**: N/A (avoided external libs for engine)
4. **Minimal code**: Prayer engine ~200 lines, qibla ~30 lines

### Skipped
- Gradle build (wrapper JAR download timed out; tests run via manual `javac` + JUnit)
- APK compilation (Phase 2b requirement)
- UI implementation (Phase 2b requirement)

### Risks
- **Gradle wrapper**: First `./gradlew` run will download ~200MB (build-tools, Gradle distro, dependencies). Network must be stable.
- **Algorithm precision**: Uses simplified solar position (accuracy ±1–2 minutes typical for mid-latitudes; sufficient for prayer times but not astronomy-grade).
- **Polar regions**: Prayer times may be undefined at extreme latitudes (> 65°); returns transit time as fallback.

## Credits & Time

**Approach**: Ponytail (minimal solution, stdlib over deps, clean-room algorithm from math).

**Sources**:
- RE-REPORT.md (behavior spec only, no code copied)
- Standard astronomical formulas (Julian day, solar position, hour angle)
- Spherical geodesy (great-circle bearing)

**Session time**: ~25 minutes (network delays excluded).

**Non-interactive constraints followed**:
- No user confirmation requested
- Assumptions stated (package name, app name, test date)
- Temporary test infrastructure (test-libs/, test-out/) left in place for reproducibility

---

**Phase 2a Status**: ✅ **COMPLETE**  
**Next**: Phase 2b (UI + widget + APK build)
