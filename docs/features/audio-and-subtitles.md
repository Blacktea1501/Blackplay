# Audio and subtitles

[Docs home](../README.md) › Features › Audio and subtitles

Pick the audio track, show or hide subtitles, and load a subtitle file.

## What the user sees

1. Press the subtitles icon in the top bar. A menu opens.
2. **Audio** lists the audio tracks, such as "English · 5.1". It only shows when the video has more than one.
3. **Subtitles** lists the subtitle tracks. `Off` hides them.
4. **Load subtitle file…** pauses the video and opens the file picker. Choosing a `.srt`, `.vtt`, `.ass`, `.ssa` or `.ttml` file adds it to the list and shows it. The video then carries on from where it was.
5. A file of another kind shows a message and changes nothing.

A track with no language or name is called "Track 1", "Track 2" and so on. The menu stays open while it is on screen, so the controls do not hide.

## How it works

| Piece | Job |
|---|---|
| `PlayerModel` | `audioTracks`, `subtitleTracks`, `subtitlesOff`, `selectAudioTrack`, `selectSubtitleTrack` and `addSubtitleFile`. |
| `ExoPlayerModel` | Rebuilds the two lists on every `onTracksChanged`. Picking a track sets a `TrackSelectionOverride`; `Off` disables the text track type. |
| `TrackChoices` | Menu state, which audio tracks are listed, and the picker flow. Reached as `controller.tracks`. |
| `TracksControl` | The button and the menu. Draws what it is given. |
| `trackTitle`, `subtitleMimeType` (`util/TrackFormat.kt`) | The track name, and which subtitle format a file name means. |

### Track ids

A track's id is `group:track`, its position in the player's current track list. It is valid only for the open video, and the lists are rebuilt whenever the player reports new tracks. Tracks the device cannot play are left out.

### Loading a file

The player reads a subtitle file only when it prepares a media item. So `addSubtitleFile` sets the same video again with the file added, at the current position, and prepares it. When the player lists the new track, the model selects it. The files added so far are kept until another video opens.

The picker is shown by `PlayerScreen`, driven by `tracks.pickerRequested`. The controller pauses the video first, so Android does not shrink the app to a floating window while the picker covers it, and resumes it afterwards, also when the user backs out.

### Limits

- Subtitle files are read as UTF-8. See [Known issues](../reference/known-issues.md).
- The choice is not remembered for the next video.
- The loaded files are not remembered after the video closes.

## Related

- [Playback controls](playback-controls.md), [Auto-hide controls](auto-hide-controls.md), [Picture in picture](picture-in-picture.md)
