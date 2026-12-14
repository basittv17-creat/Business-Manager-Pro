#!/usr/bin/env bash
set -eu
sdk="$ANDROID_HOME/platforms/android-35/android.jar"
classes=app/build/tmp/kotlin-classes/debug
stdlib=$(find "$HOME/.gradle/caches/modules-2/files-2.1/org.jetbrains.kotlin/kotlin-stdlib/2.0.21" -name kotlin-stdlib-2.0.21.jar | head -1)
mkdir -p build/check build/dex
javac -source 17 -target 17 -cp "$sdk:$classes:$stdlib" -d build/check checks/DocumentCheck.java checks/ConnectivityCheck.java
jar cf build/check.jar -C build/check . -C "$classes" .
"$ANDROID_HOME/build-tools/35.0.0/d8" --min-api 26 --lib "$sdk" --output build/dex build/check.jar "$stdlib"
