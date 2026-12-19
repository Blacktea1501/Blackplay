# Known issues

[Docs home](../README.md) › Reference › Known issues

Quirks of the emulator, the tools and the app, with what to do about each. Add an entry when you spend time on something that will trip up the next person.

## Emulator

| Issue | Cause | What to do |
|---|---|---|
| The API 37.0 emulator image boot-loops | The surface compositor aborts at start-up, whatever the GPU mode | Use the API 36 image (`Pixel_API36`). See [Setup](../guides/setup.md). |
| 1080p 59.94 fps H.264 can freeze, and the log shows `no frame!` | The emulator's host-side ffmpeg decoder (`c2.goldfish.h264.decoder`) struggles with that stream | Not an app bug. Test on a real phone, or use other test files. |
| The screen can be portrait or landscape between runs | The emulator may rotate | Check the orientation before using screen coordinates in adb commands. |

## App

| Issue | Details | What to do |
|---|---|---|
| A video that played to the end can show black after you leave the app and come back | The surface is recreated and a paused, finished video draws no new frame | Press replay. Probably not new, but not fixed. |
| Reinstalling clears the storage permission | Android removes grants on uninstall | Grant again with `adb shell pm grant dev.blacktea.videoplayer android.permission.READ_MEDIA_VIDEO`. The app restarts when the permission changes. |
| Pinch cannot be tested with adb | `adb shell input` has no two-finger gesture | Test pinch by hand. Double tap and the zoom math are covered; see [Zoom](../features/zoom.md). |
| Double tap with adb is flaky | Two `input tap` commands can be more than 300 ms apart | Send both in one shell call, with the first in the background. |
| A subtitle file in an old text encoding (for example Latin-1 German) shows broken umlauts | The player reads loaded subtitle files as UTF-8 | Save the file as UTF-8. |

## Things that broke before and why

| Symptom | Cause | Fix |
|---|---|---|
| Taps stopped toggling the controls | The double-tap detector used `detectTapGestures`, which consumes every tap | Use a detector that does not consume. See [View](../architecture/view.md#the-gesture-layer). |
| The picture stayed zoomed after resetting | A Compose `graphicsLayer` transform did not update the `SurfaceView` | Apply the transform to the video surface view. See [Zoom](../features/zoom.md). |
| A queued frame step paused a newly opened video | Pending steps were not cleared when the position jumped | `cancelPendingSteps()` in `open()` and `seekTo()`. See [Frame stepping](../features/frame-stepping.md). |
| After a permission dialog the old video reopened | The restored video won over the requested one | Apply the external video last. See [Open with and permissions](../features/open-with-and-permissions.md). |
| After the process was killed in the background, the video from "Open with" replaced the one that was open | Android recreates the activity with the intent that first started it; clearing `intent` only lasted while the process lived | Save in the instance state that the external video was handled. Reproduce with `adb shell appops set dev.blacktea.videoplayer PICTURE_IN_PICTURE ignore`, leaving the app, then `adb shell am kill dev.blacktea.videoplayer`. |
| Frame stepping did nothing | Exact seeks on software AV1 never finish | Step forward by playing one frame. See [Design decisions](../architecture/decisions.md). |

## Tools

| Issue | Details | What to do |
|---|---|---|
| Git Bash rewrites `/sdcard/...` into a Windows path | MSYS path conversion | `export MSYS_NO_PATHCONV=1` |
| Instrumented tests remove the app from the device | Android Gradle plugin cleans up after the run | Run `installDebug` again. See [Testing](../guides/testing.md). |
| Kotlin language server logs `Invalid PSI Element: KtPackage` | A bug in the JetBrains Kotlin LSP when the cursor rests on a package or import name. Tracked as [LSP-2614](https://youtrack.jetbrains.com/issue/LSP-2614) | Harmless log noise. Move the cursor off package and import lines. |
| Git warns about LF and CRLF | Windows line-ending conversion | Ignore. |
| Pushing a change to [ci.yml](../../.github/workflows/ci.yml) is rejected | The git credentials lack the `workflow` scope | Add the scope and push again, for example with `gh auth refresh -s workflow` when git signs in through `gh`. See [Design decisions](../architecture/decisions.md) for what CI runs. |

## Related

- [Setup](../guides/setup.md), [Testing](../guides/testing.md)
