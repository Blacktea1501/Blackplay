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

## Linux

The commands above are for Windows. On Linux, set up and run the same things like this. These are untested; adjust paths and package names to your distribution.

1. Install JDK 25, for example Temurin through [SDKMAN](https://sdkman.io) (`sdk list java` shows the 25.x identifiers), and set `JAVA_HOME`.

2. Install the Android command-line tools and the SDK:

   ```bash
   export ANDROID_HOME="$HOME/Android/Sdk"
   mkdir -p "$ANDROID_HOME/cmdline-tools" /tmp/cmdline
   curl -L -o /tmp/cmdline.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
   unzip /tmp/cmdline.zip -d /tmp/cmdline
   mv /tmp/cmdline/cmdline-tools "$ANDROID_HOME/cmdline-tools/latest"
   export PATH="$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator"

   yes | sdkmanager --licenses
   sdkmanager "platform-tools" "platforms;android-37.2" "build-tools;37.0.0" "emulator" "system-images;android-36;google_apis;x86_64"
   ```

   Add the `export` lines to your shell profile to keep them.

3. Allow hardware acceleration for the emulator. KVM must be available, and your user must be in the `kvm` group (log out and in again after this):

   ```bash
   sudo adduser "$USER" kvm
   ls -l /dev/kvm
   ```

4. Create and start the emulator. Edit `~/.android/avd/Pixel_API36.avd/config.ini` with the same values as in the Emulator section:

   ```bash
   echo no | avdmanager create avd -n Pixel_API36 -k "system-images;android-36;google_apis;x86_64" -d pixel_7
   emulator -avd Pixel_API36
   ```

   If the picture is broken, try software rendering with `-gpu swangle_indirect`.

5. Build, install and start the app from the project root:

   ```bash
   ./gradlew installDebug
   adb shell am start -n dev.blacktea.videoplayer/.MainActivity
   ```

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


## Tests

Tests use JUnit 4. They cover the business logic, not the screens: the controller (auto-hide, hold speed, zoom, skip, seek bar), the formatting helpers and the saved settings. Drawing code is left out.

| Kind | Where | Runs on | Command |
|---|---|---|---|
| Unit tests | `app/src/test/` | The computer (JVM), no device needed | `.\gradlew.bat testDebugUnitTest` |
| Instrumented tests | `app/src/androidTest/` | The emulator or a connected phone | `.\gradlew.bat connectedDebugAndroidTest` |

The controller tests run against `FakePlayerModel`, a stand-in for the real model, so they need no ExoPlayer. Time is virtual, so waiting 5 seconds in a test takes no time.

Reports are written to `app/build/reports/tests/testDebugUnitTest` and `app/build/reports/androidTests/connected`.
Running the instrumented tests removes the app from the device afterwards, so run `.\gradlew.bat installDebug` again to use it.

Put pure logic in unit tests. Put anything that needs a `Context` (such as saved settings) in instrumented tests.

### Coverage

Line coverage of the unit tests, measured with JaCoCo:

| Package | Lines covered | Coverage |
|---|---|---|
| `controller` | 133 / 160 | 83% |
| `util` | 34 / 44 | 77% |
| `model` | 2 / 219 | 1% |
| `view` (all) | 0 / 589 | 0% |
| **All** | **169 / 1051** | **16%** |

The business logic in `controller` and `util` is well covered (82% together). `model` is mostly code that talks to ExoPlayer, and `view` is drawing code, so neither is unit tested on purpose. The saved settings in `model` are covered by instrumented tests, which this report does not include.

These numbers are from the day this section was written. To measure the current state:

```powershell
.\gradlew.bat createDebugUnitTestCoverageReport
python scripts/coverage_summary.py
```

The HTML report, with every line colored covered or not, is at `app/build/reports/coverage/test/debug/index.html`. GitHub Actions shows the same table in each run's summary and attaches the report as `coverage-report`.

### Continuous integration

GitHub Actions runs the unit tests on every push to `main` and on every pull request (`.github/workflows/unit-tests.yml`). If a run fails, the test report is attached to it as `unit-test-report`.

## Controls and gestures

While a video is open, the status bar (clock, battery) and navigation bar are hidden. Swipe in from the screen edge to show them briefly. They are visible on the settings page. The screen also stays on while a video is open, so the screen saver and screen timeout do not interrupt it.

Tap the video to hide or show the controls. They also hide on their own after 5 seconds without any interaction (the delay can be changed or turned off in settings).

| Control | What it does |
|---|---|
| `Loop` (top bar) | Repeat the video. Filled white when on. |
| Speed (top bar) | Pick 0.25x to 2x from a menu. |
| `Open` (top bar) | Pick another video file. |
| `⋮` (top bar) | Opens the settings page, a scrolling list. Turns the controls' fade animation and auto-hide on or off, sets the auto-hide delay (3 to 30 seconds), sets the skip interval (5, 10, 15, 30 or 60 seconds, saved) and shows video information: resolution, file and playing frame rate, dropped frames, codecs, decoder, bitrate, dynamic range, duration and audio details. Back returns to the player. |
| Seek bar | Tap or drag to jump. While dragging, a preview frame and its time show above the bar. The video seeks when you let go. |
| `-10` / `+10` | Skip back or forward by the skip interval (the number on the buttons). |
| `‹` / `›` | Step one frame back or forward. Forward is fast; backward is slower because the decoder has to restart. |
| Play / pause | Pause or resume. At the end of the video it shows a replay icon and restarts from the beginning. |

| Gesture | What it does |
|---|---|
| Tap | Hide or show the controls, with a fade. They hide by themselves after 5 seconds of no interaction (configurable). |
| Pinch | Zoom in or out, up to 8x. The point under your fingers stays in place. |
| Drag while zoomed in | Move the picture around. |
| Double tap | Make the picture fill the whole screen, centered (the edges that stick out are cut off). Double tap again to go back to the normal view. |
| Hold the right half | Play at 2x while you hold. A speed label shows at the top. |
| Hold, then drag right | Raise the speed from 2x to 4x in 0.1 steps. Drag back left to lower it. Dragging about 30% of the screen width covers the whole range. |
| Release | Return to the previous speed. A video that was paused pauses again. |

Start the hold a little left of the right edge, so the finger has room to drag right.

## Architecture

The app follows Model-View-Controller. Source is in `app/src/main/java/dev/blacktea/videoplayer/`.

| Layer | Package | Role |
|---|---|---|
| Model | `model/` | Playback state and operations. `PlayerModel` is the interface the controller uses; `ExoPlayerModel` implements it and owns the ExoPlayer, `FrameStepper` and `FramePreviewLoader`. |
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
