# News Dashboard for Android

Shows the same tabs and stories as the web dashboard. It reads the same live
`news.json`, which the "Update News" workflow refreshes every hour. The app
refreshes when opened, every 15 minutes while on screen, and on pull-down. The
last news it loaded stays readable offline.

## Get the APK

1. On GitHub, open **Actions > Build Android App** and pick the latest green run.
2. Under **Artifacts**, download `news-dashboard-apk` (sign-in needed) and unzip it.
3. Open `news-dashboard.apk` on the phone (Android 8 or later) and allow
   installing from that source when asked.

The workflow runs when files in `android/` change. Once it is on `main`, it can
also be started with **Run workflow**. Artifacts expire after 90 days; run it
again for a new one.

## Security checks

Every build must pass `security-check.sh` before the APK is offered: a ClamAV
virus scan, a valid signature, not debuggable, no permission other than internet
access, and no plain-HTTP traffic. The libraries inside the app are looked up in the
OSV database of known vulnerabilities. The run's summary page shows the SHA-256 of
the APK, to compare with the file you downloaded.

The app has no accounts, keys, ads, analytics or trackers. It contacts only the
dashboard's own site; articles open in the phone's browser.

## Updating

Each build is signed with a temporary key, so Android refuses to install
one build over another. Uninstall the old app first; only the offline copy of
the news is lost.

## Changing the tabs

The tab list is in `docs/index.html` and in `News.kt`. A unit test fails if
they differ. The World Cup tracker in the Sports tab is web-only.
