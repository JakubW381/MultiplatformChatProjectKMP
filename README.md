# CharonKMP

Kotlin Multiplatform chat application built with Compose Multiplatform and Ktor.

## Project Status

- Android: ready for use.
- Desktop: in progress.
- iOS: in progress.

The codebase is multiplatform, but the Android target is currently the most complete/stable one.

## Tech Stack

- Kotlin Multiplatform
- Compose Multiplatform
- Ktor Client (HTTP + WebSocket)
- Kotlinx Serialization

## Project Structure

- `composeApp/` shared KMP module (common + platform source sets)
- `iosApp/` iOS app entry project
- `composeApp/src/commonMain` shared business logic and UI
- `composeApp/src/androidMain` Android-specific code
- `composeApp/src/desktopMain` Desktop-specific code
- `composeApp/src/iosMain` iOS-specific code

## Requirements

- JDK 21
- Android Studio (latest stable recommended)
- Android SDK (compileSdk 35, minSdk 24)

## Backend Address Configuration (`BASE_ADDR`)

App networking uses host from `BASE_ADDR`.

- Android: value is read at build time into `BuildConfig.BASE_ADDR`.
- Desktop: value is read from environment variable at runtime.
- iOS/native: value is read from environment variable at runtime.

If `BASE_ADDR` is missing:

- Android fallback: `10.0.2.2` (Android emulator -> localhost on host machine)
- Desktop/iOS fallback: `localhost`

Examples:

```powershell
# Windows PowerShell
$env:BASE_ADDR="192.168.1.50"
```

```bash
# macOS/Linux
export BASE_ADDR=192.168.1.50
```

*And change the address value in:*
```bash
src/androidMain/res/xml/network_security_config.xml 
 ```

## Run (Android)

1. Set `BASE_ADDR` to your backend host (optional but recommended).
2. Sync Gradle.
3. Run Android target from IDE.

Or from terminal:

```powershell
.\gradlew.bat :composeApp:assembleDebug
```

## Notes

- Android allows HTTP cleartext traffic (`network_security_config.xml`) for development convenience.
- For production, prefer HTTPS and stricter network security rules.
