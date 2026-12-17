# Android-Videoplayer

Native Android video player (Kotlin, Jetpack Compose, Media3).

## Requirements

- JDK 25 (`JAVA_HOME` set)
- Android SDK with `ANDROID_HOME` set, including platform `37.2`, build-tools `37.0.0` and platform-tools
- An emulator or a phone with USB debugging enabled

## Emulator

Skip this if you use a phone. Run the commands in PowerShell.

Create the emulator once. Use the API 36 image: the API 37 image boot-loops on this setup.

```powershell
$sdk = $env:ANDROID_HOME
& "$sdk\cmdline-tools\latest\bin\sdkmanager.bat" "emulator" "system-images;android-36;google_apis;x86_64"
"no" | & "$sdk\cmdline-tools\latest\bin\avdmanager.bat" create avd -n Pixel_API36 -k "system-images;android-36;google_apis;x86_64" -d pixel_7
```

Then raise the defaults in `%USERPROFILE%\.android\avd\Pixel_API36.avd\config.ini`, which are too small for video:

```ini
disk.dataPartition.size=8G
hw.ramSize=4096
hw.gpu.enabled=yes
hw.gpu.mode=auto
```

Start it:

```powershell
& "$env:ANDROID_HOME\emulator\emulator.exe" -avd Pixel_API36
```

On the first start, or after a boot loop, add `-wipe-data` to reset the emulator's storage.

## Build and launch

Run these from the project root in PowerShell. `adb` is in `%ANDROID_HOME%\platform-tools`.

1. Start the emulator (see above), or connect a phone.

2. Build and install the debug app on the connected device:

   ```powershell
   .\gradlew.bat installDebug
   ```

3. Start the app:

   ```powershell
   & "$env:ANDROID_HOME\platform-tools\adb.exe" shell am start -n dev.blacktea.videoplayer/.MainActivity
   ```

To only build the APK, run `.\gradlew.bat assembleDebug`. It is written to `app/build/outputs/apk/debug`.


## Architecture

The app follows Model-View-Controller. Source is in `app/src/main/java/dev/blacktea/videoplayer/`.

| Layer | Package | Role |
|---|---|---|
| Model | `model/` | Playback state and operations. `PlayerModel` owns the ExoPlayer, `FrameStepper` and `FramePreviewLoader`. |
| View | `view/` | Compose UI. `PlayerScreen` draws the state; `view/components/` holds stateless widgets. |
| Controller | `controller/` | `PlayerController` turns user actions into model changes and holds interaction state (controls shown, seek bar drag, preview frame). |

`MainActivity` creates the model and controller and passes both to `PlayerScreen`.

Data flows in a loop:

1. The user acts on a view component, for example a drag on the seek bar.
2. The view calls a controller function (`onScrubChanged`). Components never touch the model or controller directly; they only get values and callbacks.
3. The controller updates the model (`seekTo`) or its own state.
4. Both expose Compose state, so the view redraws by itself.

Rules:

- The view only reads state and calls controller functions.
- The model knows nothing about screens or gestures.
- Shared helpers (for example time formatting) live in `util/`.
