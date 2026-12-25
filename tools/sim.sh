#!/usr/bin/env bash
# Builds and runs the fight simulator. Try: tools/sim.sh help
set -euo pipefail
cd "$(dirname "$0")/.."

# Gradle needs Java 21. Use Arch's copy when nothing else is set.
ARCH_JAVA=/usr/lib/jvm/java-21-openjdk
if [[ -z "${JAVA_HOME:-}" && -d "$ARCH_JAVA" ]]; then export JAVA_HOME="$ARCH_JAVA"; fi

# Configure on demand skips the app, so this works without the Android SDK.
./gradlew --quiet --configure-on-demand :sim:installDist
exec sim/build/install/sim/bin/sim "$@"
