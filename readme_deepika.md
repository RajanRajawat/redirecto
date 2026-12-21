# Quick Note for Deepika

Hi Deepika! This is **Redirecto** — a tiny, single-screen, offline Android app built in **Flutter**. It reads the phone's recent calls and opens a WhatsApp (or WhatsApp Business) chat directly without saving the number.

## What's inside
- **UI:** Flutter widgets + `shad` (`1.0.2`, Serverpod's shadcn/ui port) + `lucide_icons_flutter` — **light mode only**, no Material/Cupertino dependency.
- **Native Android code:** Two tiny `MethodChannel`s in `android/app/src/main/kotlin/com/redirecto/app/MainActivity.kt` to request strictly `READ_CALL_LOG`, detect installed WhatsApp apps, and open the chat intent directly.
- **Plugins:** Only `call_log` and `flutter_launcher_icons`. No internet, no backend, no downloaded fonts.
- **Icons:** Already prepared in `assets/icon/` from `logos/logo.png`.

## What you need to do to give back the `.apk`
1. Make sure you have **Flutter >= 3.41.0**, **JDK 17**, and **Android SDK 35**.
2. Generate the missing Gradle/Android boilerplate in a temp folder and copy only missing files into `./android/` (exact command is in `README.md` — don't overwrite the existing `AndroidManifest.xml`, `MainActivity.kt`, `build.gradle.kts`, or `styles.xml`!).
3. Run:
   ```bash
   flutter pub get
   flutter analyze
   flutter test
   dart run flutter_launcher_icons
   flutter build apk --release
   ```
4. Share `build/app/outputs/flutter-apk/app-release.apk`.

## Heads up (not tested yet)
This was written without Flutter installed locally, so `flutter analyze` hasn't been run yet. The two most likely spots to tweak if anything complains:
- `shad: 1.0.2` API details (e.g. `ShadZincColorScheme.light().copyWith(...)` in `lib/theme/redirecto_theme.dart`).
- Generated Gradle plugin versions matching `compileSdk 35` and `isCoreLibraryDesugaringEnabled = true` (needed by `call_log: 6.0.1`).
- Confirm the final APK has only `READ_CALL_LOG` permission and **no** `INTERNET` permission (`apkanalyzer manifest permissions build/app/outputs/flutter-apk/app-release.apk`).

If you have a spare minute, run through the short phone checklist at the bottom of `README.md` before sending the APK. Thanks!
