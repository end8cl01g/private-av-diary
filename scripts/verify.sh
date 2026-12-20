#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")/.."
python3 scripts/check_docs.py
./gradlew --no-daemon lintDebug testDebugUnitTest assembleDebug
python3 scripts/check_test_results.py app/build/test-results/testDebugUnitTest
merged_manifest=app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml
[[ -f "$merged_manifest" ]]
! grep -q 'android.permission.INTERNET' "$merged_manifest"
printf '%s\n' 'privacy_gate=PASS; INTERNET permission absent'

if [[ "${RUN_DEVICE_TESTS:-0}" == "1" ]]; then
  : "${ANDROID_SERIAL:?Set ANDROID_SERIAL to one connected device}"
  [[ "$(adb -s "$ANDROID_SERIAL" get-state | tr -d '\r')" == "device" ]]
  previous_airplane="$(adb -s "$ANDROID_SERIAL" shell settings get global airplane_mode_on | tr -d '\r')"
  [[ "$previous_airplane" == "0" || "$previous_airplane" == "1" ]] || previous_airplane=0
  previous_airplane_state=false
  [[ "$previous_airplane" == "1" ]] && previous_airplane_state=true
  previous_stay_on="$(adb -s "$ANDROID_SERIAL" shell settings get global stay_on_while_plugged_in | tr -d '\r')"
  [[ "$previous_stay_on" =~ ^[0-7]$ ]] || previous_stay_on=0
  restore_device() {
    adb -s "$ANDROID_SERIAL" shell settings put global stay_on_while_plugged_in "$previous_stay_on" >/dev/null || true
    adb -s "$ANDROID_SERIAL" shell settings put global airplane_mode_on "$previous_airplane" >/dev/null || true
    adb -s "$ANDROID_SERIAL" shell am broadcast -a android.intent.action.AIRPLANE_MODE --ez state "$previous_airplane_state" >/dev/null 2>&1 || true
  }
  trap restore_device EXIT
  adb -s "$ANDROID_SERIAL" install -r -t app/build/outputs/apk/debug/app-debug.apk | grep -q Success
  adb -s "$ANDROID_SERIAL" shell pm clear dev.privateavdiary | grep -q Success
  adb -s "$ANDROID_SERIAL" shell settings put global airplane_mode_on 1
  adb -s "$ANDROID_SERIAL" shell am broadcast -a android.intent.action.AIRPLANE_MODE --ez state true >/dev/null
  adb -s "$ANDROID_SERIAL" shell svc power stayon true
  adb -s "$ANDROID_SERIAL" shell input keyevent KEYCODE_WAKEUP
  adb -s "$ANDROID_SERIAL" shell wm dismiss-keyguard
  ./gradlew --no-daemon connectedDebugAndroidTest
  python3 scripts/check_test_results.py app/build/outputs/androidTest-results/connected

  # Gradle uninstalls APKs after connected tests. Re-run the UI test through am instrument
  # so the created diary survives for the force-stop/relaunch persistence probe.
  adb -s "$ANDROID_SERIAL" install -r -t app/build/outputs/apk/debug/app-debug.apk | grep -q Success
  adb -s "$ANDROID_SERIAL" install -r -t app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk | grep -q Success
  adb -s "$ANDROID_SERIAL" shell pm clear dev.privateavdiary | grep -q Success
  probe_output=build/verification/private-av-diary-persistence-probe.txt
  mkdir -p "$(dirname "$probe_output")"
  adb -s "$ANDROID_SERIAL" shell am instrument -w -r \
    -e class dev.privateavdiary.DiaryFlowInstrumentedTest \
    dev.privateavdiary.test/androidx.test.runner.AndroidJUnitRunner | tr -d '\r' > "$probe_output"
  grep -Eq 'OK \([1-9][0-9]* tests?\)' "$probe_output"

  adb -s "$ANDROID_SERIAL" shell am force-stop dev.privateavdiary
  adb -s "$ANDROID_SERIAL" shell input keyevent KEYCODE_WAKEUP
  adb -s "$ANDROID_SERIAL" shell wm dismiss-keyguard
  adb -s "$ANDROID_SERIAL" shell am start -W -n dev.privateavdiary/.MainActivity >/dev/null
  sleep 3
  adb -s "$ANDROID_SERIAL" shell uiautomator dump /sdcard/private-av-diary-window.xml >/dev/null
  window_xml="$(adb -s "$ANDROID_SERIAL" shell cat /sdcard/private-av-diary-window.xml)"
  grep -q "E2E 私人日記" <<< "$window_xml"
  adb -s "$ANDROID_SERIAL" shell rm /sdcard/private-av-diary-window.xml >/dev/null
  printf '%s\n' 'force_stop_relaunch=E2E 私人日記 present; airplane_mode=enabled'
fi

printf '%s\n' 'verification_gate=PASS'
