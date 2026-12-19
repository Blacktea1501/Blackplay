package dev.blacktea.videoplayer.view

import dev.blacktea.videoplayer.R
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.controller.PlayerController
import dev.blacktea.videoplayer.model.*
import dev.blacktea.videoplayer.util.*
import dev.blacktea.videoplayer.view.components.*
import dev.blacktea.videoplayer.view.theme.*

/** The settings page: a scrolling list of the [settings], then information about the open video from the [model]. */
@Composable
fun SettingsScreen(model: PlayerModel, settings: PlayerSettings, controller: PlayerController, modifier: Modifier = Modifier) {
    BackHandler(onBack = controller::onSettingsClosed)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SettingsPageColor)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(
                onClick = controller::onSettingsClosed,
                colors = IconButtonDefaults.iconButtonColors(contentColor = ContentColor),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
            }
            Text(stringResource(R.string.settings), color = ContentColor, style = MaterialTheme.typography.titleLarge)
        }

        val unknown = stringResource(R.string.info_unknown)
        LazyColumn {
            item { SettingsSectionHeader(stringResource(R.string.settings_controls)) }
            item {
                SwitchRow(
                    label = stringResource(R.string.settings_hide_controls),
                    checked = settings.autoHideControls,
                    onCheckedChange = controller::onAutoHideToggled,
                )
            }
            item {
                SwitchRow(
                    label = stringResource(R.string.settings_fade_controls),
                    checked = settings.fadeControls,
                    onCheckedChange = controller::onFadeToggled,
                )
            }
            if (settings.autoHideControls) {
                item { SettingsSectionHeader(stringResource(R.string.settings_hide_after)) }
                items(PlayerSettings.AUTO_HIDE_OPTIONS) { seconds ->
                    RadioRow(
                        label = pluralStringResource(R.plurals.seconds_count, seconds, seconds),
                        selected = seconds == settings.autoHideSeconds,
                        onClick = { controller.onAutoHideSecondsSelected(seconds) },
                    )
                }
            }

            item { SettingsSectionHeader(stringResource(R.string.settings_skip_interval)) }
            items(PlayerSettings.SKIP_OPTIONS) { seconds ->
                RadioRow(
                    label = pluralStringResource(R.plurals.seconds_count, seconds, seconds),
                    selected = seconds == settings.skipSeconds,
                    onClick = { controller.onSkipSecondsSelected(seconds) },
                )
            }

            item { SettingsSectionHeader(stringResource(R.string.settings_video_information)) }
            val info = model.videoInfo
            if (info == null) {
                item { InfoRow(stringResource(R.string.info_video), stringResource(R.string.info_no_video)) }
            } else {
                item { InfoRow(stringResource(R.string.info_resolution), formatResolution(info.width, info.height) ?: unknown) }
                item { InfoRow(stringResource(R.string.info_frame_rate_file), info.frameRate?.let(::formatFps) ?: unknown) }
                item { InfoRow(stringResource(R.string.info_frame_rate_playing), formatFps(info.renderedFps)) }
                item { InfoRow(stringResource(R.string.info_dropped_frames), info.droppedFrames.toString()) }
                item { InfoRow(stringResource(R.string.info_video_codec), info.videoMimeType?.let(::formatCodec) ?: unknown) }
                item { InfoRow(stringResource(R.string.info_decoder), info.decoderName ?: unknown) }
                item { InfoRow(stringResource(R.string.info_video_bitrate), info.bitrate?.let(::formatBitrate) ?: unknown) }
                item { InfoRow(stringResource(R.string.info_dynamic_range), formatDynamicRange(info.dynamicRange)) }
                item { InfoRow(stringResource(R.string.info_duration), formatTime(info.durationMs)) }
                item { InfoRow(stringResource(R.string.info_audio_codec), info.audioMimeType?.let(::formatCodec) ?: unknown) }
                item { InfoRow(stringResource(R.string.info_audio_channels), info.audioChannels?.let { channelsText(it) } ?: unknown) }
                item { InfoRow(stringResource(R.string.info_audio_sample_rate), info.audioSampleRate?.let { stringResource(R.string.sample_rate_hz, it) } ?: unknown) }
            }
        }
    }
}

/** The channel layout in words: mono, stereo, a surround name such as 5.1, or the count. */
@Composable
private fun channelsText(channels: Int): String = when (channels) {
    1 -> stringResource(R.string.channels_mono)
    2 -> stringResource(R.string.channels_stereo)
    else -> formatChannels(channels) ?: pluralStringResource(R.plurals.channels_count, channels, channels)
}
