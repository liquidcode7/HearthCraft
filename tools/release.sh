#!/usr/bin/env bash
# Builds the signed app, checks it, and publishes it as a GitHub release.
set -euo pipefail
cd "$(dirname "$0")/.."

export JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}" ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
version=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
apk="build/HearthCraft-$version.apk"

if [ -n "$(git status --porcelain --untracked-files=no)" ]; then echo "Commit your changes first."; exit 1; fi
git fetch -q origin
if [ "$(git rev-parse HEAD)" != "$(git rev-parse origin/main)" ]; then echo "Push main first, so the release matches the code on GitHub."; exit 1; fi

./gradlew build --parallel
mkdir -p build
cp app/build/outputs/apk/release/app-release.apk "$apk"
"$ANDROID_HOME/build-tools/36.0.0/apksigner" verify "$apk"
gh release create "v$version" "$apk" --repo liquidcode7/HearthCraft --target "$(git rev-parse HEAD)" --title "HearthCraft $version" --generate-notes
