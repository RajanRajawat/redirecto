# Redirecto

Minimal, offline-only **native Android (Kotlin + XML)** app that lets you message anyone from your recent call history on WhatsApp or WhatsApp Business without saving their number.

- **No Flutter required** — open `d:\Redirecto` directly in Android Studio and build the `.apk`
- **Light mode only** (white background, logo purple `#71319F` accent, thin zinc borders)
- **Strictly offline**: `READ_CALL_LOG` permission only; `INTERNET` permission is explicitly removed from the release manifest (`app/src/release/AndroidManifest.xml`)
- **Single screen**: grouped newest-first (`Today`, `Yesterday`, then e.g. `18 Dec 2026`)

---

## Build the `.apk` in Android Studio

1. Open **Android Studio**.
2. Click **File > Open** and select this folder (`d:\Redirecto`).
3. Wait for **Gradle Sync** to finish (Android Studio automatically uses Gradle 8.9, JDK 17, and Android SDK 35).
4. Optional — select the **`release`** build variant so the release manifest strips any transitive `INTERNET` permission:
   - Go to **Build > Select Build Variant...** and set `:app` to **`release`**.
5. Build the APK:
   - Click **Build > Generate App Bundles or APKs > Generate APKs** (or **Build > Build Bundle(s) / APK(s) > Build APK(s)** on older Android Studio versions).
6. When the notification appears, click **locate** — the APK will be at:
   ```text
   app/build/outputs/apk/release/app-release.apk
   ```
   *(Or `app/build/outputs/apk/debug/app-debug.apk` if you stayed on the `debug` variant.)*

> **Signing:** `app/build.gradle.kts` sets `signingConfig = signingConfigs.getByName("debug")` on `release`, so you can sideload `app-release.apk` immediately without creating a custom keystore.

---

## Verify Offline Permissions (Optional)

```powershell
aapt2 dump permissions app\build\outputs\apk\release\app-release.apk
```

Expected: **only** `android.permission.READ_CALL_LOG` (no `android.permission.INTERNET`).

---

## Project Structure

- `app/src/main/java/com/redirecto/app/MainActivity.kt` — Light-only single screen, `READ_CALL_LOG` permission flow, auto-refresh on resume, WhatsApp chooser dialog, status banner
- `app/src/main/java/com/redirecto/app/CallLogRepository.kt` — Queries `CallLog.Calls.CONTENT_URI` on a background thread and groups entries newest-first
- `app/src/main/java/com/redirecto/app/CallHistoryAdapter.kt` — `RecyclerView` adapter for date headers and call rows
- `app/src/main/java/com/redirecto/app/WhatsAppLauncher.kt` — Detects WhatsApp / WhatsApp Business and launches chats directly
- `app/src/main/java/com/redirecto/app/PhoneFormatter.kt` — Normalizes phone numbers to digits-only international format
- `app/src/main/java/com/redirecto/app/Formatters.kt` — Date header, clock time, and duration formatting
- `app/src/main/java/com/redirecto/app/CallListItem.kt` — Flat list model for smooth scrolling
- `app/src/test/java/com/redirecto/app/PhoneFormatterTest.kt` — JUnit unit tests
