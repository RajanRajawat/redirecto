# Redirecto

Minimal, offline-only Android app (Flutter) that lets you message anyone from your recent call history on WhatsApp or WhatsApp Business without saving their number.

- **Light mode only** (white background, logo purple `#71319F` accent, thin borders)
- **Strictly offline**: `READ_CALL_LOG` permission only; `INTERNET` permission is explicitly removed from the release manifest
- **Single screen**: grouped newest-first (`Today`, `Yesterday`, then e.g. `18 Dec 2026`)

> **Important:** This project was written on a machine without Flutter or Android SDK installed. Nothing has been compiled, analyzed, or tested yet.

---

## Requirements

- **Flutter:** `>= 3.41.0` (ships Dart `>= 3.11.0`; required by `shad: 1.0.2`)
- **JDK:** 17
- **Android SDK:** `compileSdk 35`, `minSdk 24`, `targetSdk 35`
- **Pinned dependencies (`pubspec.yaml`):**
  - `shad: 1.0.2`
  - `lucide_icons_flutter: 4.0.5`
  - `call_log: 6.0.1`
  - `flutter_launcher_icons: 0.14.4` (dev)
  - `flutter_lints: 5.0.0` (dev)

`READ_CALL_LOG` permission handling, WhatsApp detection, and direct chat launch are all implemented via lightweight native `MethodChannel`s in `MainActivity.kt` (no `permission_handler`, `url_launcher`, or `google_fonts` needed).

---

## What is already in this repo

- `lib/` — Complete Dart/Flutter source code
- `test/phone_formatter_test.dart` — Unit tests for number normalization and formatting
- `assets/icon/` — Adaptive icon foreground, background, monochrome, and legacy icon derived from `logos/logo.png`
- `android/app/src/main/AndroidManifest.xml` — `READ_CALL_LOG` + WhatsApp `<queries>` package visibility
- `android/app/src/release/AndroidManifest.xml` — Explicitly strips `INTERNET` permission (`tools:node="remove"`)
- `android/app/src/main/kotlin/com/redirecto/app/MainActivity.kt` — `MethodChannel`s for strict `READ_CALL_LOG` permission handling, app settings, WhatsApp detection, & direct chat launch
- `android/app/build.gradle.kts` — Android config with core library desugaring enabled (needed by `call_log: 6.0.1`)
- `android/app/src/main/res/values*/styles.xml` — Light-only launch themes (API 24+ and API 27+ variants)

The standard Gradle wrapper and boilerplate files (`android/settings.gradle.kts`, `android/build.gradle.kts`, `android/gradle.properties`, `android/gradlew*`, etc.) are not committed yet—generate them safely in the steps below **without overwriting the files above**.

---

## Build Steps

### 1. Generate missing Android scaffold files safely (without overwriting ours)

Generate a temporary Flutter Android project elsewhere, then copy only the **missing** files into this project:

**macOS / Linux:**
```bash
TMP_DIR=$(mktemp -d)
flutter create --platforms=android --org com.redirecto --project-name redirecto "$TMP_DIR/redirecto"
cp -rn "$TMP_DIR/redirecto/android/." ./android/
rm -rf "$TMP_DIR"
```

**Windows (PowerShell):**
```powershell
$tmp = Join-Path $env:TEMP "redirecto_scaffold"
flutter create --platforms=android --org com.redirecto --project-name redirecto $tmp
robocopy "$tmp\android" ".\android" /E /XC /XN /XO
Remove-Item -Recurse -Force $tmp
```

> Double-check that `android/app/src/main/AndroidManifest.xml`, `android/app/src/release/AndroidManifest.xml`, `android/app/src/main/kotlin/com/redirecto/app/MainActivity.kt`, `android/app/build.gradle.kts`, and `android/app/src/main/res/values*/styles.xml` were **not** overwritten.
> If the generated project uses `android/settings.gradle.kts` referencing `com.android.application` / Kotlin versions, keep those generated versions compatible with JDK 17 and `compileSdk 35`.

### 2. Install packages, analyze, and run unit tests

```bash
flutter pub get
flutter analyze
flutter test
```

> If `flutter analyze` flags any API mismatch in `shad: 1.0.2` (for example `ShadZincColorScheme.light().copyWith(...)` parameter names/types, or `ShadButton` constructor details), update `lib/theme/redirecto_theme.dart` or `lib/screens/call_history_screen.dart` accordingly and re-run `flutter analyze`.

### 3. Generate app icons (including adaptive & monochrome icons)

```bash
dart run flutter_launcher_icons
```

This reads `assets/icon/*.png` (derived from `logos/logo.png`) and writes all mipmap + adaptive icon XML files under `android/app/src/main/res/`.

### 4. Build the release APK

```bash
flutter build apk --release
```

Output:
```text
build/app/outputs/flutter-apk/app-release.apk
```

### 5. Verify the release APK has NO `INTERNET` permission

```bash
apkanalyzer manifest permissions build/app/outputs/flutter-apk/app-release.apk
```
*(or `aapt2 dump permissions build/app/outputs/flutter-apk/app-release.apk`)*

Expected: **only** `android.permission.READ_CALL_LOG` (no `android.permission.INTERNET`, no `WRITE_CALL_LOG`, no `READ_PHONE_NUMBERS`).

---

### Optional: Build in the cloud via GitHub Actions (no local Flutter needed)

This repo also includes `.github/workflows/build-apk.yml`. Push the project to a private GitHub repo, open the **Actions** tab, run **Build Android APK**, and download `Redirecto-release-apk` (`app-release.apk`). The workflow generates missing Android scaffold files without overwriting ours, creates icons, runs `flutter analyze` and `flutter test`, builds the release APK, and fails if `android.permission.INTERNET` appears in the final APK.

---

## Real-Phone Test Checklist

### Permissions & lifecycle
- [ ] First launch shows the one-line call log explanation before requesting permission.
- [ ] Tapping **Allow access** shows the system call log prompt.
- [ ] Denying once shows **Try again** and **Open settings**.
- [ ] Denying permanently shows **Open settings** prominently; enabling Phone/Call logs permission in Settings and returning to Redirecto automatically loads the call list.
- [ ] Making or receiving a new call and returning to Redirecto refreshes the list automatically.
- [ ] Dark mode enabled on the phone: app still renders completely in light mode (including launch splash, status bar, and navigation bar).

### Call history & date grouping
- [ ] Calls appear newest first, one row per call (no collapsing duplicates).
- [ ] Headers show **Today**, **Yesterday**, then full date (e.g. `18 Dec 2026`).
- [ ] Each row shows contact name (or number if unsaved), number (when contact name exists), call time, call type + icon (incoming, outgoing, missed, rejected), and duration.
- [ ] Private / unknown numbers display cleanly and tapping them shows a short message instead of launching WhatsApp.
- [ ] Scrolling stays smooth on a phone with hundreds/thousands of calls.
- [ ] Empty call log (e.g. fresh device/emulator) shows **No calls yet**.

### WhatsApp tap behavior & number normalization
- [ ] **Both WhatsApp & WhatsApp Business installed:** bottom sheet appears with **only** those two options; tapping either opens the chat directly without saving a contact.
- [ ] **Only WhatsApp installed:** opens WhatsApp chat immediately with no bottom sheet.
- [ ] **Only WhatsApp Business installed:** opens WhatsApp Business chat immediately with no bottom sheet.
- [ ] **Neither installed:** shows `"WhatsApp is not installed on this phone."`.
- [ ] Number normalization works for:
  - 10-digit Indian number (`98765 43210` → `919876543210`)
  - Leading trunk zero (`098765-43210` → `919876543210`)
  - Already prefixed (`+91 98765 43210` or `919876543210` → `919876543210`)
  - International number (`+1 415 555 0199`, `+44 20 7946 0958`, `0044 20 7946 0958` left intact)
- [ ] Works with Airplane Mode / offline (call list loads normally, no crash; WhatsApp opens directly to the chat composer screen).
