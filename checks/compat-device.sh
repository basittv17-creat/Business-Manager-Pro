#!/usr/bin/env bash
set -euo pipefail
adb shell getprop ro.build.version.sdk
adb shell getprop ro.product.cpu.abi
adb install build-artifacts/Business-Manager-Pro.apk
adb shell am start -W -n com.awasigogera.business/.MainActivity | tee build-compat-launch.txt
grep -q '^Status: ok' build-compat-launch.txt
# Check that startup reaches a rendered screen, not merely an accepted launch intent.
for i in $(seq 1 15); do
  adb shell uiautomator dump /sdcard/bmp-window.xml >/dev/null 2>&1 || true
  if adb shell cat /sdcard/bmp-window.xml 2>/dev/null | grep -Fq 'Log In'; then
    adb shell pidof com.awasigogera.business || adb shell ps | grep -Fq com.awasigogera.business
    echo "Android compatibility launch and welcome UI verified"
    exit 0
  fi
  sleep 2
done
echo "::error::Welcome UI was not verified"
exit 1
