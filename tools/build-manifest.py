#!/usr/bin/env python3
"""Build the merged AndroidManifest.xml for the manual (no-Gradle) build.

Reads app/src/main/AndroidManifest.xml and adds what Gradle's manifest
merger would normally pull in from the WorkManager AAR, plus the package
name and the extra permissions WorkManager needs. Strips tools: attributes
(aapt2 link does not need them). Writes the result to the path given.
"""
import re, sys

APP_ID = "riiwa.shalattime.app"

WORKMANAGER_EXTRA = """
        <!-- WorkManager (from androidx.work:work-runtime manifest; Gradle
             manifest merger would add these automatically) -->
        <provider
            android:name="androidx.startup.InitializationProvider"
            android:authorities="riiwa.shalattime.app.androidx-startup"
            android:exported="false">
            <meta-data
                android:name="androidx.work.WorkManagerInitializer"
                android:value="androidx.startup" />
        </provider>
        <service
            android:name="androidx.work.impl.background.systemalarm.SystemAlarmService"
            android:directBootAware="false"
            android:enabled="@bool/enable_system_alarm_service_default"
            android:exported="false" />
        <service
            android:name="androidx.work.impl.background.systemjob.SystemJobService"
            android:directBootAware="false"
            android:enabled="@bool/enable_system_job_service_default"
            android:exported="true"
            android:permission="android.permission.BIND_JOB_SERVICE" />
        <service
            android:name="androidx.work.impl.foreground.SystemForegroundService"
            android:directBootAware="false"
            android:enabled="@bool/enable_system_foreground_service_default"
            android:exported="false" />
        <receiver
            android:name="androidx.work.impl.utils.ForceStopRunnable$BroadcastReceiver"
            android:directBootAware="false"
            android:enabled="true"
            android:exported="false" />
        <receiver
            android:name="androidx.work.impl.background.systemalarm.ConstraintProxy$BatteryChargingProxy"
            android:directBootAware="false"
            android:enabled="false"
            android:exported="false">
            <intent-filter>
                <action android:name="android.intent.action.ACTION_POWER_CONNECTED" />
                <action android:name="android.intent.action.ACTION_POWER_DISCONNECTED" />
            </intent-filter>
        </receiver>
        <receiver
            android:name="androidx.work.impl.background.systemalarm.ConstraintProxy$BatteryNotLowProxy"
            android:directBootAware="false"
            android:enabled="false"
            android:exported="false">
            <intent-filter>
                <action android:name="android.intent.action.BATTERY_OKAY" />
                <action android:name="android.intent.action.BATTERY_LOW" />
            </intent-filter>
        </receiver>
        <receiver
            android:name="androidx.work.impl.background.systemalarm.ConstraintProxy$StorageNotLowProxy"
            android:directBootAware="false"
            android:enabled="false"
            android:exported="false">
            <intent-filter>
                <action android:name="android.intent.action.DEVICE_STORAGE_LOW" />
                <action android:name="android.intent.action.DEVICE_STORAGE_OK" />
            </intent-filter>
        </receiver>
        <receiver
            android:name="androidx.work.impl.background.systemalarm.ConstraintProxy$NetworkStateProxy"
            android:directBootAware="false"
            android:enabled="false"
            android:exported="false">
            <intent-filter>
                <action android:name="android.net.conn.CONNECTIVITY_CHANGE" />
            </intent-filter>
        </receiver>
        <receiver
            android:name="androidx.work.impl.background.systemalarm.RescheduleReceiver"
            android:directBootAware="false"
            android:enabled="false"
            android:exported="false">
            <intent-filter>
                <action android:name="android.intent.action.BOOT_COMPLETED" />
                <action android:name="android.intent.action.TIME_SET" />
                <action android:name="android.intent.action.TIMEZONE_CHANGED" />
            </intent-filter>
        </receiver>
"""

EXTRA_PERMS = """    <uses-permission android:name="android.permission.WAKE_LOCK" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
"""

def main():
    src, dst = sys.argv[1], sys.argv[2]
    debug = len(sys.argv) > 3 and sys.argv[3] == "debug"
    xml = open(src).read()
    # package name (Gradle supplies this from namespace)
    xml = re.sub(r'<manifest([^>]*)>', lambda m: '<manifest' + m.group(1) + f' package="{APP_ID}">', xml, count=1)
    # strip tools: attributes and the tools namespace declaration
    xml = re.sub(r'\s+tools:[a-zA-Z]+="[^"]*"', '', xml)
    xml = xml.replace(' xmlns:tools="http://schemas.android.com/tools"', '')
    if debug:
        xml = xml.replace('<application', '<application android:debuggable="true"', 1)
    # extra permissions before <application>
    xml = xml.replace('    <application', EXTRA_PERMS + '    <application', 1)
    # WorkManager components before </application>
    xml = xml.replace('    </application>', WORKMANAGER_EXTRA + '    </application>', 1)
    open(dst, 'w').write(xml)
    print(f"wrote {dst}")

if __name__ == "__main__":
    main()
