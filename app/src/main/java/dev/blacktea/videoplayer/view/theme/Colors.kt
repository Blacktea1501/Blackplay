package dev.blacktea.videoplayer.view.theme

import androidx.compose.ui.graphics.Color

// The app is always dark, whatever the system theme: light content on black. These are its colors, named by what they
// are for, so a view never picks a raw color and a change of shade happens in one place.

// Backgrounds

/** Behind the video and the library. */
val ScreenColor = Color.Black

/** The settings page: a little lighter than the screen, so it reads as a page on top. */
val SettingsPageColor = Color(0xFF121212)

/** Background of the cards and the search box in the video library. */
val LibraryCardColor = Color(0xFF1C1C1E)

/** Menus: the card color, slightly see-through. */
val MenuColor = Color(0xE61C1C1E)

/** Translucent dark background for buttons drawn over the video. */
val OverlayColor = Color.Black.copy(alpha = 0.55f)

/** The shade behind the controls at the bottom of the video, so they stay readable on a bright picture. */
val ControlsShadeColor = Color.Black.copy(alpha = 0.75f)

/** The badge with the duration on a video card's thumbnail. */
val DurationBadgeColor = Color.Black.copy(alpha = 0.72f)

/** The round buttons on a thumbnail: the heart and the pick circle. */
val ThumbnailButtonColor = Color.Black.copy(alpha = 0.45f)

/** The name field in the move dialog. */
val TextFieldColor = Color.Black.copy(alpha = 0.35f)

// Content

/** Text and icons. */
val ContentColor = Color.White

/** A control that stands out, drawn light with dark content: play, an active loop, a checked switch, a picked card. */
val HighlightColor = Color.White

/** Text and icons on [HighlightColor]. */
val OnHighlightColor = Color.Black

/** A secondary action, a little quieter than the content. */
val QuietActionColor = ContentColor.copy(alpha = 0.8f)

/** Icons and values next to the content: the search icons, a setting's value. */
val SoftContentColor = ContentColor.copy(alpha = 0.7f)

/** Headers and explanations that read quieter than the content. */
val MutedContentColor = ContentColor.copy(alpha = 0.6f)

/** Details under a title: counts, sizes, where a folder's videos go. */
val DetailColor = ContentColor.copy(alpha = 0.55f)

/** Placeholder text in an empty field. */
val HintColor = ContentColor.copy(alpha = 0.5f)

/** A control that cannot be used right now. */
val DisabledContentColor = ContentColor.copy(alpha = 0.35f)

/** The part of the seek bar that has not played yet. */
val SeekTrackColor = ContentColor.copy(alpha = 0.3f)

/** The veil over a picked video card. */
val PickedCardVeilColor = ContentColor.copy(alpha = 0.22f)

/** The play icon on a card before its thumbnail is there. */
val ThumbnailPlaceholderColor = ContentColor.copy(alpha = 0.18f)

/** The chosen item in a menu. */
val MenuSelectedColor = ContentColor.copy(alpha = 0.14f)

/** The edge of a menu. */
val MenuBorderColor = ContentColor.copy(alpha = 0.12f)

/** Delete: a soft red that reads on the dark bar. */
val DeleteColor = Color(0xFFFF8A80)

/** The heart of a favorite video. */
val FavoriteColor = Color(0xFFFF4D6D)
