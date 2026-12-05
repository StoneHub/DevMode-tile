# USB Debug Toggle (DevMode-tile)

Minimal Android app that turns USB debugging (ADB) on and off from a Quick Settings tile, a home-screen widget, or its own screen.

## Features
- Quick Settings tile "USB Debug" toggles `Settings.Global.ADB_ENABLED` between 0 and 1. It shows On / Off, or Unavailable while the permission is missing.
- Turning USB debugging on also turns Developer Options on (`Settings.Global.DEVELOPMENT_SETTINGS_ENABLED`), since USB debugging needs them.
- Home-screen widget that shows the current state and toggles it with a tap.
- App screen with the current state, a toggle button, a shortcut to Developer Options, and the ADB command that grants the permission.

## Install
Signed APKs are attached to the [GitHub releases](https://github.com/StoneHub/DevMode-tile/releases) and published in Monroe's F-Droid repo (https://monroes.tech/fdroid/repo).

Application id: `com.stonecode.devmodetoggle`

## Grant the required permission
The app needs the privileged `WRITE_SECURE_SETTINGS` permission, which Android does not let an app request at runtime. Grant it once from a computer over ADB:
```
adb shell pm grant com.stonecode.devmodetoggle android.permission.WRITE_SECURE_SETTINGS
```
Then reopen the app to see the updated status. The app screen shows this command and can copy it.

Turning USB debugging off from the tile ends the ADB connection, but the permission stays granted.

## Using the Quick Settings tile
1. Pull down the notification shade fully and tap the edit (pencil) icon.
2. Drag the "USB Debug" tile into the active tiles.
3. Tap the tile to toggle USB debugging.

## Build
```
./gradlew :app:assembleDebug
```
APK output: `app/build/outputs/apk/debug/app-debug.apk`

Releases are built and signed by `.github/workflows/release.yml`, which calls the shared [`StoneHub/fdroid` android-release workflow](https://github.com/StoneHub/fdroid/blob/main/.github/workflows/android-release.yml). Push a `vX.Y.Z` tag equal to `versionName` (with a higher `versionCode` than the last release) to publish one. The signing key lives in the repo's `ANDROID_*` Actions secrets and Monroe's Keychain, never in the repo.

## Notes
- Min SDK 24. The tile subtitle appears on Android 10 and newer.

## License
MIT, see [LICENSE](LICENSE).
