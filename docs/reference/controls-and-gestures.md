# Controls and gestures

[Docs home](../README.md) › Reference › Controls and gestures

Everything the user can touch, with a link to the page that explains how each one works.

## On screen behavior

While a video is open, the status bar (clock, battery) and navigation bar are hidden. Swipe in from the screen edge to show them briefly. They are visible on the settings page. The screen also stays on while a video is open, so the screen saver and screen timeout do not interrupt it. See [System bars and screen on](../features/system-bars-and-screen-on.md).

Tap the video to hide or show the controls. They also hide on their own after 5 seconds without any interaction (the delay can be changed or turned off in settings). See [Auto-hide controls](../features/auto-hide-controls.md).

## Controls

| Control | What it does | How it works |
|---|---|---|
| Share icon (top bar) | Pause the video and open Android's share sheet for it. | [Playback controls](../features/playback-controls.md) |
| Loop icon (top bar) | Repeat the video. Filled white when on. | [Playback controls](../features/playback-controls.md) |
| Speed (top bar) | Pick 0.25x to 2x from a menu. | [Playback controls](../features/playback-controls.md) |
| Subtitles icon (top bar) | Opens a menu to pick the audio track (when there is more than one), pick a subtitle track or turn subtitles off, and load a subtitle file (`.srt`, `.vtt`, `.ass`, `.ssa`, `.ttml`). | [Audio and subtitles](../features/audio-and-subtitles.md) |
| Library icon, four squares (top bar) | Pause the video and open the video gallery. Back returns to the video. | [Library](../features/library.md) |
| `⋮` (top bar) | Opens the settings page, a scrolling list. Turns the controls' fade animation and auto-hide on or off, sets the auto-hide delay (3 to 30 seconds), sets the skip interval (5, 10, 15, 30 or 60 seconds, saved) and shows video information: resolution, file and playing frame rate, dropped frames, codecs, decoder, bitrate, dynamic range, duration and audio details. Back returns to the player. | [Settings and video info](../features/settings-and-video-info.md) |
| Seek bar | Tap or drag to jump. The video pauses and the picture follows your finger; it carries on when you let go. | [Seek bar](../features/seek-bar.md) |
| Previous / next video | Previous: one press restarts the video, a quick double press goes to the video before it in the library list. Next video: goes to the one after it (dimmed on the last video). | [Playback controls](../features/playback-controls.md) |
| `-10` / `+10` | Skip back or forward by the skip interval (the number on the buttons). | [Playback controls](../features/playback-controls.md) |
| `‹` / `›` | Step one frame back or forward. Forward is fast; backward is slower because the decoder has to restart. | [Frame stepping](../features/frame-stepping.md) |
| Play / pause | Pause or resume. At the end of the video it shows a replay icon and restarts from the beginning. | [Playback controls](../features/playback-controls.md) |

## Gestures

| Gesture | What it does | How it works |
|---|---|---|
| Tap | Hide or show the controls, with a fade. They hide by themselves after 5 seconds of no interaction (configurable). | [Auto-hide controls](../features/auto-hide-controls.md) |
| Pinch | Zoom in or out, up to 8x. The point under your fingers stays in place. | [Zoom](../features/zoom.md) |
| Drag while zoomed in | Move the picture around. | [Zoom](../features/zoom.md) |
| Double tap | Make the picture fill the whole screen, centered (the edges that stick out are cut off). Double tap again to go back to the normal view. | [Zoom](../features/zoom.md) |
| Hold the right half | Play at 2x while you hold. A speed label shows at the top. | [Speed and the hold gesture](../features/speed-and-hold-gesture.md) |
| Hold, then drag right | Raise the speed from 2x to 4x in 0.1 steps. Drag back left to lower it. Dragging about 30% of the screen width covers the whole range. | [Speed and the hold gesture](../features/speed-and-hold-gesture.md) |
| Release | Return to the previous speed. A video that was paused pauses again. | [Speed and the hold gesture](../features/speed-and-hold-gesture.md) |

Start the hold a little left of the right edge, so the finger has room to drag right.

## Opening videos

- The library is the home screen: a searchable grid of the videos on the device. Holding a video card starts select mode, with Share, Move and Delete. See [Library](../features/library.md).
- Back (the back gesture) closes the video and shows the library. In the library over a video it returns to the video, and on the settings page it returns to the player.
- The app is offered in Android's "Open with" list for videos. See [Open with and permissions](../features/open-with-and-permissions.md).

## Related

- [Playback controls](../features/playback-controls.md), [Docs home](../README.md)
