#!/usr/bin/env bash
# Boots an emulator, installs the given APK, and checks that live news appears
# and that it can still be read offline.
# Meant for the GitHub Actions Linux runner, which has the Android SDK and KVM.
set -euo pipefail

apk=$1
app=io.github.anyadav.newsdashboard
image="system-images;android-34;google_apis;x86_64"
export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"

# Waits until every given text is on screen.
wait_for() {
  local screen text missing
  for _ in $(seq 24); do
    sleep 5
    adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 || continue
    screen=$(adb shell cat /sdcard/ui.xml)
    missing=
    for text in "$@"; do
      grep -qF "$text" <<< "$screen" || missing=$text
    done
    [ -z "$missing" ] && return
  done
  adb exec-out screencap -p > screenshot.png
  echo "::error::Not on screen: $missing"
  adb logcat -d -t 200 '*:E'
  exit 1
}

sudo chmod 666 /dev/kvm
(yes || true) | sdkmanager --install emulator platform-tools "$image" > /dev/null
echo no | avdmanager create avd --name phone --package "$image" --device pixel_6

emulator -avd phone -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect > emulator.log 2>&1 &
trap 'adb emu kill || true' EXIT

timeout 300 adb wait-for-device
timeout 300 adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'

adb install "$apk"
adb shell am start -W -n "$app/.MainActivity"
wait_for "Last updated" "Read full article"
adb exec-out screencap -p > screenshot.png
echo "Live news is on screen"
echo "PNG:$(base64 -w0 screenshot.png)"

adb shell cmd connectivity airplane-mode enable
adb shell am force-stop "$app"
adb shell am start -W -n "$app/.MainActivity"
wait_for "showing saved news" "Read full article"
echo "Saved news is readable offline"
