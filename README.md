# NS PAY — Android SMS Payment Reader

Java Android application for locally detecting payment-related SMS alerts and optionally syncing parsed transaction fields.

## Features
- Android 8.0+ (API 26+) project, Java 17.
- White/blue Material UI with account connection and payment dashboard.
- Explicit runtime permission request for incoming SMS and notifications.
- Payment SMS parsing for amount and TrxID patterns.
- Local SQLite queue with deduplication; messages remain queued while offline.
- Optional cloud sync is OFF until the user explicitly enables the consent checkbox.
- Only parsed amount, transaction ID, received timestamp, account email, device key and Android ID are sent by the current worker. The raw SMS body is parsed in memory and not retained in the database; sender address remains local.
- WorkManager network constraint and exponential retry.
- Boot/package-replaced receiver re-enqueues opted-in work.
- GitHub Actions debug APK artifact.

## Backend configuration — must be verified
Base URL: `https://getway.nstopup.com`

The current client uses the legacy route names:
- `POST /api/device-connect`
- `POST /api/add-data`

The API route names and response contract must be confirmed against the live backend before production. The current client expects JSON response `{"status":1}` for success. Do not enable cloud sync until the backend owner confirms the route, required fields, authentication rules, and idempotency behavior.

## Build
Open in Android Studio with Android SDK 35 and JDK 17, or run:
```bash
gradle assembleDebug
```
GitHub Actions runs the same build on pushes to `main`. Download the `NS-PAY-debug-apk` artifact from the Actions run.

## Android background limits
No Android app can guarantee 24/7 execution. Force-stop, device shutdown, manufacturer battery controls, user permission revocation, and OS background restrictions can stop or delay work. WorkManager retries when Android allows it; it is not a permanent daemon.

## Privacy
SMS permission is requested transparently. The app stores matching payment messages locally. Cloud sync is opt-in and can be disabled. The raw message text is not included in the current sync payload. Keep the app's device key private and use HTTPS only.
