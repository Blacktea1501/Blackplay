# Project structure

[Docs home](../README.md) › Architecture › Project structure

Use this page to find the file for a thing. For how the pieces fit together, read the [overview](overview.md).

## Top level

| Path | What it is |
|---|---|
| [README.md](../../README.md) | A short description of the app and a quick start. |
| [docs/](../README.md) | These pages. |
| [app/](../../app/) | The single Android module. |
| [scripts/coverage_summary.py](../../scripts/coverage_summary.py) | Prints the unit test coverage table. See [Testing](../guides/testing.md). |
| [build.gradle.kts](../../build.gradle.kts), [settings.gradle.kts](../../settings.gradle.kts), [gradle/libs.versions.toml](../../gradle/libs.versions.toml) | Gradle build and the version catalog. |
| `vids/` | Local test videos. Ignored by git. |

## Source: `app/src/main/java/dev/blacktea/videoplayer/`

| Path | Layer | What it is |
|---|---|---|
| `MainActivity.kt` | Wiring | Reads "Open with" intents and shows `PlayerScreen`. See [Open with and permissions](../features/open-with-and-permissions.md). |
| `PlayerViewModel.kt` | Wiring | Creates the model, the settings and the controllers, and keeps them while Android recreates the activity. |
| `model/PlayerModel.kt` | Model | The interface. See [Model](model.md). |
| `model/ExoPlayerModel.kt` | Model | The real implementation on ExoPlayer. |
| `model/PlayerSettings.kt` | Model | Saved settings: the interface, the `SharedPreferences` one and the in-memory one. |
| `model/FrameStepper.kt` | Model | [Frame stepping](../features/frame-stepping.md). |
| `model/TrackOption.kt` | Model | One audio or subtitle track the user can pick. [Audio and subtitles](../features/audio-and-subtitles.md). |
| `model/VideoInfo.kt` | Model | Data for the [settings page](../features/settings-and-video-info.md). |
| `model/VideoItem.kt`, `model/VideoLibrary.kt`, `model/MediaStoreVideoLibrary.kt` | Model | The [library](../features/library.md): one video, the interface, and the MediaStore implementation with thumbnails. |
| `controller/PlayerController.kt` | Controller | What the views call, and the state the parts share. See [Controller](controller.md). |
| `controller/ZoomState.kt`, `controller/HoldGesture.kt`, `controller/Scrubber.kt`, `controller/PictureTaps.kt` | Controller | Zoom, the hold gesture, seek bar and swipe seeking, and taps. Made by `PlayerController`, which exposes them as `zoom`, `hold`, `scrubber` and `taps`. |
| `controller/TrackChoices.kt` | Controller | The audio and subtitle menu and the subtitle file picker. |
| `util/TrackFormat.kt` | Util | Track names and the subtitle format of a file name. |
| `controller/LibraryController.kt`, `controller/LibraryRequest.kt` | Controller | Library list, search, folder and sort. What the library views call. |
| `controller/LibrarySelection.kt`, `controller/ScrollMemory.kt`, `controller/LibraryOrdering.kt` | Controller | Select mode with move, share and delete; remembered scroll positions; sort orders and folder labels. Used by `LibraryController`, which exposes the selection as `selection`. |
| `view/PlayerScreen.kt` | View | The main screen. See [View](view.md). |
| `view/LibraryScreen.kt` | View | The video gallery. |
| `view/SettingsScreen.kt` | View | The settings page. |
| `view/PictureInPicture.kt` | View | Glue for the floating window. |
| `view/StoragePermission.kt` | View | The permission name and check. |
| `view/components/` | View | Stateless widgets, one file per widget or small group. |
| `view/theme/` | View | Theme and colors. |
| `util/TimeFormat.kt` | Util | `m:ss` and `h:mm:ss`. |
| `util/SpeedFormat.kt` | Util | `1x`, `2.3x` without float noise. |
| `util/VideoInfoFormat.kt` | Util | Resolution, fps, bitrate, codec, dynamic range, channels. |
| `util/LibraryFormat.kt` | Util | File size, resolution label, details line and video count for the library. |

## Resources and manifest

| Path | What it is |
|---|---|
| `app/src/main/AndroidManifest.xml` | Permissions, the launcher entry and the "Open with" intent filter. |
| `app/src/main/res/values/themes.xml` | Black window background. |
| `app/src/main/res/values/strings.xml` | The permission message. |

## Tests

| Path | Kind | Covers |
|---|---|---|
| `app/src/test/.../controller/` | Unit | The controllers: auto-hide, hold speed, zoom, skip, seek bar, navigation, library. Includes `FakePlayerModel` and `FakeVideoLibrary`. |
| `app/src/test/.../util/` | Unit | Formatting helpers. |
| `app/src/androidTest/.../model/PlayerSettingsTest.kt` | Instrumented | Saved settings. |

How to run them: [Testing](../guides/testing.md).

## Related

- [Adding a feature](../guides/adding-a-feature.md) tells you which of these files to touch.
- [Glossary](../reference/glossary.md)
