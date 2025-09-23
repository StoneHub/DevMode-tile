# DeveloperModeToggle

Minimal Android app that exposes a Quick Settings tile to toggle Android Developer Options (Development Settings) on / off.

## Features
- Quick Settings tile toggles `Settings.Global.DEVELOPMENT_SETTINGS_ENABLED` between 0 / 1.
- Tile shows state: Active (On) / Inactive (Off); Unavailable when missing permission.
- Simple launcher activity explaining required ADB permission grant.

## Application Id vs Package
Source code package: `com.stonecode.devmodetoggle`  
Runtime applicationId (used for ADB / Play, etc.): `com.example.developermodetoggle`

## Grant Required Permission
The app needs the privileged `WRITE_SECURE_SETTINGS` permission (cannot be requested at runtime). Grant it via ADB:
```
adb shell pm grant com.example.developermodetoggle android.permission.WRITE_SECURE_SETTINGS
```
After granting, reopen (or bring to foreground) the app to see the updated status.

## Using the Quick Settings Tile
1. Pull down the notification shade fully to edit Quick Settings.
2. Tap the edit (pencil) icon.
3. Drag the "Dev Mode" tile into the active tiles area.
4. Tap the tile to toggle Developer Options.

States:
- On: Developer Options enabled.
- Off: Developer Options disabled.
- No permission (Unavailable): Grant the permission first.

## Build
From project root (Windows CMD):
```
gradlew.bat assembleDebug
```
APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Notes
- Min SDK: 24
- Subtitle support guarded by API level; appears only where platform supports it.
- Compose dependencies remain but are unused; you can remove them for an even leaner build (see Optional Cleanup below).

## Optional Cleanup (Not yet applied)
Remove Compose to slim the build:
1. Delete `alias(libs.plugins.kotlin.compose)` plugin and `buildFeatures { compose = true }`.
2. Remove Compose dependencies from `build.gradle.kts`.
3. Remove any unused Compose preview/test dependencies.

## License
Add a license file if distributing.
