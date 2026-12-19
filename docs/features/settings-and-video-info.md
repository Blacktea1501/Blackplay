# Settings and video info

[Docs home](../README.md) › Features › Settings and video info

A full-screen settings page with a scrolling list. It opens from the three-dot button in the top bar, and Back closes it.

## What the user sees

**Controls**

- Hide controls automatically (switch)
- Fade controls in and out (switch)
- Hide controls after: 3, 5, 10, 15 or 30 seconds (shown only while auto-hide is on)

**Skip interval**: 5, 10, 15, 30 or 60 seconds.

**Video information**

| Row | Source |
|---|---|
| Resolution | Video format width and height, named by the short side (`1920×1080 (1080p)`, `4K` from 2160). |
| Frame rate (file) | The format's declared frame rate, or Unknown. |
| Frame rate (playing) | Measured: rendered frames per second over the last second. 0 while paused and for the first second. |
| Dropped frames | The decoder's dropped buffer count. |
| Video codec, Decoder | MIME type shown as a name, and the decoder's component name. |
| Video bitrate | Average bitrate, else the bitrate, in Mbps or kbps. |
| Dynamic range | SDR, HDR10 (PQ) or HLG, from the color transfer. |
| Duration | `m:ss` or `h:mm:ss`. |
| Audio codec, channels, sample rate | From the audio format. Unknown when there is no audio. |

Without an open video the list shows "No video loaded".

## How it works

- `controller.onSettingsButtonClicked()` sets `settingsVisible`; `PlayerScreen` then draws `SettingsScreen` on top. Back (button or system) calls `onSettingsClosed()`.
- While the page is open, the [controller's loop](../architecture/controller.md#the-background-loop) calls `model.refreshVideoInfo()` every 100 ms. It reads the player's video and audio formats and decoder counters into a `VideoInfo`.
- The playing frame rate is measured by `ExoPlayerModel`: every second or more it compares the decoder's rendered-buffer count with the last sample. A count that goes down (the decoder restarted) counts as zero frames.
- Formatting is done by pure functions in [VideoInfoFormat.kt](../../app/src/main/java/dev/blacktea/videoplayer/util/VideoInfoFormat.kt), which have unit tests.
- Setting changes go through the controller (`onSkipSecondsSelected`, `onAutoHideToggled`, ...) to `PlayerSettings`. The app's `PreferencesPlayerSettings` saves them in `SharedPreferences` and exposes them as Compose state, which `SettingsScreen` and `PlayerScreen` read. The settings are kept apart from `PlayerModel`, which only plays videos. See [Model](../architecture/model.md#settings).

The system bars are shown on this page. See [System bars and screen on](system-bars-and-screen-on.md). The video keeps playing underneath, so the live frame rate is meaningful.

## Settings reference

| Setting | Options | Default | Property |
|---|---|---|---|
| Skip interval | 5, 10, 15, 30, 60 s | 10 | `skipSeconds` |
| Auto-hide | on, off | on | `autoHideControls` |
| Auto-hide delay | 3, 5, 10, 15, 30 s | 5 | `autoHideSeconds` |
| Fade | on, off | on | `fadeControls` |

The option lists are `PlayerSettings.SKIP_OPTIONS` and `AUTO_HIDE_OPTIONS`.

## Code

- View: [SettingsScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/SettingsScreen.kt), rows in [SettingsRows.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/SettingsRows.kt)
- Model: [PlayerSettings.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/PlayerSettings.kt), [VideoInfo.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/VideoInfo.kt), `refreshVideoInfo` in [ExoPlayerModel.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/ExoPlayerModel.kt)
- Tests: `PlayerSettingsTest` (instrumented), `VideoInfoFormatTest`

## Related

- [Auto-hide controls](auto-hide-controls.md), [Playback controls](playback-controls.md) (skip), [Model](../architecture/model.md)
