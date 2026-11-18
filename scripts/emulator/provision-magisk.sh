#!/usr/bin/env bash
#
# Restore Magisk's user-data half on the rooted emulator (BRC_api36_magisk) after a data wipe.
#
# The patched ramdisk survives `-wipe-data`, so magiskd still starts, but the Magisk app and `su` are
# gone until the app is installed again and the emulator reboots. See docs/rooted-emulator.md.
#
# Usage:  devicelease exec BRC_api36_magisk -- scripts/emulator/provision-magisk.sh
#         (or set ANDROID_SERIAL yourself)
set -euo pipefail

: "${ANDROID_SERIAL:?Set ANDROID_SERIAL, or run through devicelease exec}"

MAGISK_VERSION=25.2
MAGISK_SHA256=0bdc32918b6ea502dca769b1c7089200da51ea1def170824c2812925b426d509
MAGISK_URL="https://github.com/topjohnwu/Magisk/releases/download/v${MAGISK_VERSION}/Magisk-v${MAGISK_VERSION}.apk"
CACHE_DIR="${XDG_CACHE_HOME:-$HOME/.cache}/basic-root-checker"
APK="$CACHE_DIR/Magisk-v${MAGISK_VERSION}.apk"

adb_() { adb -s "$ANDROID_SERIAL" "$@"; }

wait_for_boot() {
  adb_ wait-for-device
  for _ in $(seq 100); do
    [ "$(adb_ shell getprop sys.boot_completed | tr -d '\r')" = 1 ] && return 0
    sleep 3
  done
  echo "Timed out waiting for $ANDROID_SERIAL to boot" >&2
  return 1
}

if ! { [ -f "$APK" ] && echo "$MAGISK_SHA256  $APK" | sha256sum -c --status; }; then
  mkdir -p "$CACHE_DIR"
  curl -fsSL -o "$APK.part" "$MAGISK_URL"
  echo "$MAGISK_SHA256  $APK.part" | sha256sum -c --status || { echo "Checksum mismatch for $MAGISK_URL" >&2; exit 1; }
  mv "$APK.part" "$APK"
fi

wait_for_boot
if ! adb_ shell pidof magiskd >/dev/null; then
  echo "magiskd is not running: this emulator's ramdisk is not patched. Rebuild it as described in docs/rooted-emulator.md." >&2
  exit 1
fi

adb_ install -r "$APK"
adb_ reboot
sleep 10
wait_for_boot

if adb_ shell test -L /system/bin/su; then
  echo "Magisk $MAGISK_VERSION restored on $ANDROID_SERIAL"
else
  echo "Magisk app installed, but su did not come back after the reboot" >&2
  exit 1
fi
