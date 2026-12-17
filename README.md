# Android-Videoplayer

Native Android video player (Kotlin, Jetpack Compose, Media3).

## Requirements

- JDK 25 (`JAVA_HOME` set)
- Android SDK with `ANDROID_HOME` set, including platform `37.2`, build-tools `37.0.0` and platform-tools
- An emulator or a phone with USB debugging enabled

## Build and launch

Run these from the project root in PowerShell. `adb` is in `%ANDROID_HOME%\platform-tools`.

1. Start the emulator (skip if you use a phone). On the first launch, add `-wipe-data`:

   ```powershell
   & "$env:ANDROID_HOME\emulator\emulator.exe" -avd Pixel_API36
   ```

2. Build and install the debug app on the connected device:

   ```powershell
   .\gradlew.bat installDebug
   ```

3. Start the app:

   ```powershell
   & "$env:ANDROID_HOME\platform-tools\adb.exe" shell am start -n dev.blacktea.videoplayer/.MainActivity
   ```

To only build the APK, run `.\gradlew.bat assembleDebug`. It is written to `app/build/outputs/apk/debug`.
