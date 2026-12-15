#!/usr/bin/env bash
set -euo pipefail
expected_api="${1:?Pass expected Android API level}"
actual_api="$(adb shell getprop ro.build.version.sdk | tr -d '\r\n')"
echo "Runtime Android API: $actual_api (expected $expected_api)"
[[ "$actual_api" == "$expected_api" ]] || { echo "::error::Wrong emulator API"; exit 1; }
adb shell getprop ro.product.cpu.abi
adb install build-artifacts/Business-Manager-Pro.apk
adb shell am start -W -n com.awasigogera.business/.MainActivity | tee build-compat-launch.txt
grep -q '^Status: ok' build-compat-launch.txt
# Check that startup reaches a rendered screen, not merely an accepted launch intent.
for i in $(seq 1 15); do
  adb shell uiautomator dump /sdcard/bmp-window.xml >/dev/null 2>&1 || true
  if adb shell cat /sdcard/bmp-window.xml 2>/dev/null | grep -Fq 'Log In'; then
    # Older Android pidof implementations may not support a package filter.
    adb shell ps | tr -d '\r' | awk '$NF=="com.awasigogera.business" { found=1 } END { exit !found }'
    echo "Android compatibility launch and welcome UI verified"
    exit 0
  fi
  sleep 2
done
echo "::error::Welcome UI was not verified"
exit 1
