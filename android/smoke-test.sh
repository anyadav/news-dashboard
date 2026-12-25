#!/usr/bin/env bash
# Boots an emulator, installs the given APK, opens it and waits for live news.
# Meant for the GitHub Actions Linux runner, which has the Android SDK and KVM.
set -euo pipefail

apk=$1
image="system-images;android-34;google_apis;x86_64"
export ANDROID_AVD_HOME="$HOME/.android/avd"
mkdir -p "$ANDROID_AVD_HOME"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"

sudo chmod 666 /dev/kvm
(yes || true) | sdkmanager --install emulator platform-tools "$image" > /dev/null
echo no | avdmanager create avd --name phone --package "$image" --device pixel_6

emulator -avd phone -no-window -no-audio -no-boot-anim -no-snapshot -gpu swiftshader_indirect > emulator.log 2>&1 &
trap 'adb emu kill || true' EXIT

timeout 300 adb wait-for-device
timeout 300 adb shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 2; done'

adb install "$apk"
adb shell am start -W -n io.github.anyadav.newsdashboard/.MainActivity

for _ in $(seq 24); do
  sleep 5
  adb shell uiautomator dump /sdcard/ui.xml > /dev/null 2>&1 || continue
  screen=$(adb shell cat /sdcard/ui.xml)
  if grep -q "Last updated" <<< "$screen" && grep -q "Read full article" <<< "$screen"; then
    adb exec-out screencap -p > screenshot.png
    echo "Live news is on screen:"
    grep -o 'text="[^"]\+"' <<< "$screen"
    exit 0
  fi
done

adb exec-out screencap -p > screenshot.png
echo "News did not appear. Recent app log:"
adb logcat -d -t 200 '*:E'
exit 1
