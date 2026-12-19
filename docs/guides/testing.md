# Testing

[Docs home](../README.md) › Guides › Testing

Tests use JUnit 4. They cover the business logic, not the screens: the controller (auto-hide, hold speed, zoom, skip, seek bar, library selection), the formatting helpers and the saved settings. Drawing code is left out.

## Running the tests

| Kind | Where | Runs on | Command |
|---|---|---|---|
| Unit tests | `app/src/test/` | The computer (JVM), no device needed | `.\gradlew.bat testDebugUnitTest` |
| Instrumented tests | `app/src/androidTest/` | The emulator or a connected phone | `.\gradlew.bat connectedDebugAndroidTest` |

Reports are written to `app/build/reports/tests/testDebugUnitTest` and `app/build/reports/androidTests/connected`.

Running the instrumented tests removes the app from the device afterwards, so run `.\gradlew.bat installDebug` again to use it.

Put pure logic in unit tests. Put anything that needs a `Context` (such as saved settings) in instrumented tests.

## What is tested

| Area | Kind | Where |
|---|---|---|
| Controller rules: auto-hide, hold speed, zoom, skip, seek bar, settings, system bars, navigation, library search, folders and sort, select mode, move, delete and share | Unit | `app/src/test/.../controller/` |
| Formatting helpers | Unit | `app/src/test/.../util/` |
| Saved settings | Instrumented | `app/src/androidTest/.../model/PlayerSettingsTest.kt` |
| `ExoPlayerModel` and `FrameStepper`: opening, play and pause, seeking, skipping, ending and replay, loop, speed, frame stepping, audio and subtitle tracks, loaded subtitle files, video details, closing | Instrumented | `app/src/androidTest/.../model/ExoPlayerModelTest.kt` |
| `MediaStoreVideoLibrary`: listing a video with its details, thumbnails and their cache, moving to another folder, trash and write dialogs | Instrumented | `app/src/androidTest/.../model/MediaStoreVideoLibraryTest.kt` |
| Compose screens and components | Not tested | Drawing code, checked by looking at it. |
| `Uri`-based opening and permission flow | Not tested | Plain unit tests cannot create a `Uri`. |

## Why the controller can be unit tested

The controller works against the `PlayerModel` interface. Tests give it `FakePlayerModel`, a model with plain fields and a log of calls, so no ExoPlayer or Android runtime is needed. See [Model](../architecture/model.md) and [Design decisions](../architecture/decisions.md).

`FakePlayerModel` lives in `app/src/test/.../controller/FakePlayerModel.kt`. Set its fields (`isPlaying`, `durationMs`, `videoAspectRatio`, ...) to arrange a test, and read its logs (`skips`, `seeks`, `steps`, `plays`, `pauses`) to check what the controller asked for.

Settings work the same way: a test that needs a setting makes a `MemoryPlayerSettings`, sets its fields (`skipSeconds`, `autoHideSeconds`, ...) and passes it to the controller. Tests that do not care get the defaults.

## Virtual time

The controller's background loop and its idle clock make timing tests easy:

```kotlin
private fun TestScope.newController() =
    PlayerController(model, backgroundScope, clock = { currentTime })
```

- `backgroundScope` is cancelled when the test ends, so the loop, which runs until `onAppHidden()`, does not hang the test.
- `clock = { currentTime }` ties the idle clock to the test's virtual time.
- `advanceTimeBy(ms)` then `runCurrent()` moves time forward at no real cost.

See `AutoHideTest` for examples.

## Writing a controller test

1. Create a `FakePlayerModel` and set what the test needs.
2. Build the controller as above.
3. Call the `on...` functions the user would trigger.
4. Assert on the controller's state and on the fake's call log.

Name tests with backticks as sentences: ``fun `controls stay while the seek bar is dragged`()``.

## When to use an instrumented test

Use one when the code needs an Android `Context` or a real device feature, like `PlayerSettings` with `SharedPreferences`, or a real player. Instrumented tests need an emulator or phone and are slower. Start the emulator first (see [Setup](setup.md)); it runs on the same computer.

Two rules for instrumented tests:

- Name test functions in camelCase. Backtick names with spaces fail to build for `minSdk` 26.
- The player only works on the main thread. `ExoPlayerModelTest` creates the model inside `runOnMainSync`, and its `waitUntil` helper polls the state on the main thread until it holds or a timeout fails the test.

### The test clip

`ExoPlayerModelTest` plays `app/src/androidTest/assets/clip.mkv`: 3 seconds, 192x108 at 25 fps, with two audio tracks (English "First audio", German "Second audio") and one embedded subtitle track. `loaded.srt` next to it is a separate subtitle file. If you need to make the clip again, with `ffmpeg` and a file `embedded.srt`:

```
ffmpeg -f lavfi -i testsrc2=size=192x108:rate=25:duration=3 -f lavfi -i sine=frequency=440:duration=3 -f lavfi -i sine=frequency=880:duration=3 -i embedded.srt \
  -map 0:v -map 1:a -map 2:a -map 3:s -c:v libx264 -pix_fmt yuv420p -profile:v baseline -g 25 -c:a aac -b:a 32k -c:s srt \
  -metadata:s:a:0 language=eng -metadata:s:a:0 title="First audio" -metadata:s:a:1 language=deu -metadata:s:a:1 title="Second audio" \
  -metadata:s:s:0 language=eng -metadata:s:s:0 title="Embedded subtitle" clip.mkv
```

`MediaStoreVideoLibraryTest` uses the same clip. It inserts the clip into the device's MediaStore (in `Movies/BlackplayTest/`) and removes it after each test, so it leaves no video or folder behind. The app owns the file it inserts, so the test needs no storage permission.

The player only reports a picture size once it has a surface, so a test that needs `videoAspectRatio` gives the player one with `setVideoSurface`.

## Coverage

<!-- coverage:start -->
Line coverage of the unit tests, measured with JaCoCo. These numbers are from 2026-12-20, at version 0.5.0.

| Package | Lines covered | Coverage |
|---|---|---|
| `controller` | 652 / 690 | 94% |
| `util` | 66 / 76 | 87% |
| `model` | 62 / 450 | 14% |
| `view` (all) | 0 / 1557 | 0% |
| `(root)` (`MainActivity`) | 0 / 74 | 0% |
| **All** | **780 / 2847** | **27%** |

The business logic in `controller` and `util` is covered 94% together.
<!-- coverage:end -->

`model` is mostly code that talks to ExoPlayer, and `view` is drawing code, so neither is unit tested on purpose. The saved settings in `model` are covered by instrumented tests, which this report does not include.

To run the tests and refresh the table above, run this. It stops on a failing test and leaves the table alone:

```powershell
python scripts/coverage_summary.py
```

Use `--no-run` to reuse the last report, or `--print` to only print the table. The script reads the JaCoCo XML report at `app/build/reports/coverage/test/debug/report.xml`. The HTML report next to it shows every line. Coverage is only a guide: the model and view are left out on purpose, so the overall number is low and the `controller` and `util` numbers are the ones to watch.

## Related

- [Controller](../architecture/controller.md), [Adding a feature](adding-a-feature.md)
- [Known issues](../reference/known-issues.md)
