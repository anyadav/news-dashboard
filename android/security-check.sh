#!/usr/bin/env bash
# Fails the build if the given APK looks unsafe. Runs on the GitHub Actions Linux runner.
set -euo pipefail

apk=$1
tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
app=io.github.anyadav.newsdashboard

fail() { echo "::error::$1"; exit 1; }

echo "== Signature"
"$tools/apksigner" verify --verbose "$apk"

echo "== Permissions"
permissions=$("$tools/aapt2" dump permissions "$apk" | sed -n "s/^uses-permission: name='\([^']*\)'.*/\1/p" | sort)
echo "$permissions"
# The second one is AndroidX's private permission, which only this app can hold.
expected=$(printf '%s\n' android.permission.INTERNET "$app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION" | sort)
[ "$permissions" = "$expected" ] || fail "Unexpected permissions in the APK"

echo "== Manifest"
manifest=$("$tools/aapt2" dump xmltree --file AndroidManifest.xml "$apk")
grep -E 'debuggable|usesCleartextTraffic|allowBackup|exported' <<< "$manifest" || true
if grep -q 'debuggable.*=true' <<< "$manifest"; then fail "The APK is debuggable"; fi
grep -q 'usesCleartextTraffic.*=false' <<< "$manifest" || fail "Plain HTTP is not blocked"

echo "== Virus scan"
sudo apt-get update -qq
sudo apt-get install -y -qq clamav > /dev/null
sudo systemctl stop clamav-freshclam || true
sudo freshclam --quiet
clamscan --version
clamscan "$apk"
unpacked=$(mktemp -d)
unzip -q "$apk" -d "$unpacked"
clamscan --recursive --infected "$unpacked"

checksum=$(sha256sum "$apk" | cut -d' ' -f1)
echo "Security checks passed. SHA-256 of $apk: \`$checksum\`" | tee -a "${GITHUB_STEP_SUMMARY:-/dev/null}"
