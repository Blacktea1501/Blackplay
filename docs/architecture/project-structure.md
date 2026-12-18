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
| `MainActivity.kt` | Wiring | Creates model and controller, reads "Open with" intents. See [Open with and permissions](../features/open-with-and-permissions.md). |
| `model/PlayerModel.kt` | Model | The interface. See [Model](model.md). |
| `model/ExoPlayerModel.kt` | Model | The real implementation on ExoPlayer. |
| `model/PlayerSettings.kt` | Model | Saved settings. |
| `model/FrameStepper.kt` | Model | [Frame stepping](../features/frame-stepping.md). |
| `model/FramePreviewLoader.kt` | Model | [Seek bar preview frames](../features/seek-bar-and-preview.md). |
| `model/VideoInfo.kt` | Model | Data for the [settings page](../features/settings-and-video-info.md). |
| `controller/PlayerController.kt` | Controller | All user actions and interaction state. See [Controller](controller.md). |
| `view/PlayerScreen.kt` | View | The main screen. See [View](view.md). |
| `view/SettingsScreen.kt` | View | The settings page. |
| `view/StoragePermission.kt` | View | The permission name and check. |
| `view/components/` | View | Stateless widgets, one file per widget or small group. |
| `view/theme/` | View | Theme and colors. |
| `util/TimeFormat.kt` | Util | `m:ss` and `h:mm:ss`. |
| `util/SpeedFormat.kt` | Util | `1x`, `2.3x` without float noise. |
| `util/VideoInfoFormat.kt` | Util | Resolution, fps, bitrate, codec, dynamic range, channels. |
| `library/` | Placeholder | A planned feature for browsing local videos. Not implemented. |

## Resources and manifest

| Path | What it is |
|---|---|
| `app/src/main/AndroidManifest.xml` | Permissions, the launcher entry and the "Open with" intent filter. |
| `app/src/main/res/values/themes.xml` | Black window background. |
| `app/src/main/res/values/strings.xml` | The permission message. |

## Tests

| Path | Kind | Covers |
|---|---|---|
| `app/src/test/.../controller/` | Unit | The controller: auto-hide, hold speed, zoom, skip, seek bar. Includes `FakePlayerModel`. |
| `app/src/test/.../util/` | Unit | Formatting helpers. |
| `app/src/androidTest/.../model/PlayerSettingsTest.kt` | Instrumented | Saved settings. |

How to run them: [Testing](../guides/testing.md).

## Related

- [Adding a feature](../guides/adding-a-feature.md) tells you which of these files to touch.
- [Glossary](../reference/glossary.md)
