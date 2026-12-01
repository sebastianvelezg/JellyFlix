#!/usr/bin/env bash
# Starts the RELEASE build of the TV app (the one that goes through R8) on an emulator or a device that adb can see, and fails if it crashes while it
# starts. The instrumented tests (tv/app/src/androidTest) run the debug build; this is what covers a shrinking problem that only shows when the
# published APK runs (a class R8 removed, a missing keep rule).
#
#   tv/gradlew -p tv :app:assembleRelease && tools/smoke-tv-release.sh [path/to/app-release.apk]
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
apk="${1:-$root/tv/app/build/outputs/apk/release/app-release.apk}"
adb_bin="${ADB:-adb}"
package=app.jellyflix.tv

[ -f "$apk" ] || { echo "no APK at $apk (build it with: tv/gradlew -p tv :app:assembleRelease)" >&2; exit 2; }

"$adb_bin" wait-for-device
"$adb_bin" uninstall "$package" >/dev/null 2>&1 || true
"$adb_bin" install -r "$apk" >/dev/null
"$adb_bin" logcat -b crash -c
"$adb_bin" shell am start -W -n "$package/.MainActivity" >/dev/null

# Let it settle: a start-up crash comes within a few seconds.
sleep 8

pid="$("$adb_bin" shell pidof "$package" | tr -d '\r' || true)"
crash="$("$adb_bin" logcat -b crash -d | tr -d '\r')"
if [ -z "$pid" ] || [ -n "$crash" ]; then
  echo "the release build did not stay up:" >&2
  echo "$crash" | head -40 >&2
  exit 1
fi
echo "the release build started and is still running (process $pid)"
"$adb_bin" shell am force-stop "$package"
"$adb_bin" uninstall "$package" >/dev/null 2>&1 || true
