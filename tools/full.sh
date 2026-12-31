#!/usr/bin/env bash
# Builds HearthCraft Full with every test, and names the file after the version. Nothing is published.
set -euo pipefail
cd "$(dirname "$0")/.."

export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}" ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
version=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
apk="build/HearthCraft-Full-$version.apk"

if [ -e "$apk" ]; then echo "$apk is already there. Raise versionCode and versionName, and add the changes to changelog.json."; exit 1; fi

./gradlew build -q "$@"      # anything extra goes to Gradle
cp app/build/outputs/apk/full/app-full.apk "$apk"
echo "Built $apk"
