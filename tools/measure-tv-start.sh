#!/usr/bin/env bash
# Measures how long the release build of the TV app takes to open from cold, with and without its baseline profile, on an emulator or a device that
# adb can see. Run it before and after a change that could slow the start (or that changes the profile), and compare:
#
#   tv/gradlew -p tv :app:assembleRelease && tools/measure-tv-start.sh [runs]
#
# "verify" is the app without any ahead-of-time compilation of its own code; "speed-profile" is what the baseline profile gives it. An emulator
# says how big the difference is, not how fast a TV is.
set -euo pipefail

root="$(cd "$(dirname "$0")/.." && pwd)"
apk="${APK:-$root/tv/app/build/outputs/apk/release/app-release.apk}"
adb_bin="${ADB:-adb}"
package=app.jellyflix.tv
runs="${1:-7}"

"$adb_bin" wait-for-device
"$adb_bin" uninstall "$package" >/dev/null 2>&1 || true
"$adb_bin" install -r "$apk" >/dev/null

median() { sort -n | awk '{a[NR]=$1} END {print a[int((NR+1)/2)]}'; }

cold_start_ms() {
  local times=()
  for _ in $(seq 1 "$runs"); do
    "$adb_bin" shell am force-stop "$package"
    sleep 1
    times+=("$("$adb_bin" shell am start -W -n "$package/.MainActivity" | tr -d '\r' | awk '/TotalTime/ {print $2}')")
  done
  printf '%s\n' "${times[@]}" | median
}

"$adb_bin" shell cmd package compile -f -m verify "$package" >/dev/null
without="$(cold_start_ms)"

# The profile in the APK is handed to the system the way the app does it itself on a sideloaded TV, then the app is compiled with it.
"$adb_bin" shell am broadcast -a androidx.profileinstaller.action.INSTALL_PROFILE "$package/androidx.profileinstaller.ProfileInstallReceiver" >/dev/null || true
sleep 3
"$adb_bin" shell cmd package compile -f -m speed-profile "$package" >/dev/null
with="$(cold_start_ms)"

echo "cold start (median of $runs, ms): without the profile $without, with it $with"
"$adb_bin" shell am force-stop "$package"
"$adb_bin" uninstall "$package" >/dev/null 2>&1 || true
