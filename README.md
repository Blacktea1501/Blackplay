# Blackplay

A native Android video player for people who want precise control over playback. It is built with Kotlin, Jetpack Compose and Media3 (ExoPlayer), follows a Model-View-Controller architecture, and is developed without Android Studio.

## What it does

- Shows a searchable gallery of the videos on the device, with thumbnails, folders and sorting. Hold a video to pick several, then share them, move them to another folder or delete them (Android 11 and up).
- Plays local video files and offers itself in Android's "Open with" list.
- Steps through a video frame by frame, forward and backward.
- Moves the picture live while you drag the seek bar.
- Jumps to the next or previous video in the library list, skips forward and back by a set interval, and plays at 0.25x to 2x, or up to 4x while you hold the screen.
- Zooms with pinch, drag and double tap.
- Hides its controls after a few seconds, with a fade, and hides the system bars while a video plays.
- Shrinks to a floating window when you leave the app while a video plays.
- Shows details about the video: resolution, real frame rate, codecs, bitrate and dynamic range.

See [Controls and gestures](docs/reference/controls-and-gestures.md) for the full list.

## Quick start

You need JDK 25, the Android SDK (with `ANDROID_HOME` set) and an emulator or a phone with USB debugging. [Setup](docs/guides/setup.md) has the details, including how to create an emulator.

From the project root, with a device connected:

```powershell
.\gradlew.bat installDebug
& "$env:ANDROID_HOME\platform-tools\adb.exe" shell am start -n dev.blacktea.videoplayer/.MainActivity
```

Run the unit tests with `.\gradlew.bat testDebugUnitTest`. See [Testing](docs/guides/testing.md).

## Documentation

Everything else is in the [docs](docs/README.md):

| Topic | Page |
|---|---|
| Setup, emulator, Linux | [Setup](docs/guides/setup.md) |
| Controls and gestures | [Controls and gestures](docs/reference/controls-and-gestures.md) |
| How the code is organized | [Architecture overview](docs/architecture/overview.md) |
| How each feature works | [Features](docs/README.md#features) |
| Tests and coverage | [Testing](docs/guides/testing.md) |
| Adding a feature | [Adding a feature](docs/guides/adding-a-feature.md) |
| Build a release APK | [Releasing](docs/guides/releasing.md) |
| Known issues | [Known issues](docs/reference/known-issues.md) |

## License

Blackplay is released under the [MIT License](LICENSE).
