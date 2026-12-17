package dev.blacktea.videoplayer.view

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.controller.PlayerController
import dev.blacktea.videoplayer.model.PlayerModel
import dev.blacktea.videoplayer.model.PlayerSettings
import dev.blacktea.videoplayer.util.formatChannels
import dev.blacktea.videoplayer.util.formatCodec
import dev.blacktea.videoplayer.util.formatBitrate
import dev.blacktea.videoplayer.util.formatDynamicRange
import dev.blacktea.videoplayer.util.formatFps
import dev.blacktea.videoplayer.util.formatResolution
import dev.blacktea.videoplayer.util.formatTime
import dev.blacktea.videoplayer.view.components.InfoRow
import dev.blacktea.videoplayer.view.components.RadioRow
import dev.blacktea.videoplayer.view.components.SettingsSectionHeader
import dev.blacktea.videoplayer.view.components.SwitchRow

/** The settings page: a scrolling list of settings, then information about the open video. */
@Composable
fun SettingsScreen(model: PlayerModel, controller: PlayerController, modifier: Modifier = Modifier) {
    BackHandler(onBack = controller::onSettingsClosed)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF121212))
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
            IconButton(
                onClick = controller::onSettingsClosed,
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Settings", color = Color.White, style = MaterialTheme.typography.titleLarge)
        }

        LazyColumn {
            item { SettingsSectionHeader("Controls") }
            item {
                SwitchRow(
                    label = "Hide controls automatically",
                    checked = model.autoHideControls,
                    onCheckedChange = controller::onAutoHideToggled,
                )
            }
            item {
                SwitchRow(
                    label = "Fade controls in and out",
                    checked = model.fadeControls,
                    onCheckedChange = controller::onFadeToggled,
                )
            }
            if (model.autoHideControls) {
                item { SettingsSectionHeader("Hide controls after") }
                items(PlayerSettings.AUTO_HIDE_OPTIONS) { seconds ->
                    RadioRow(
                        label = "$seconds seconds",
                        selected = seconds == model.autoHideSeconds,
                        onClick = { controller.onAutoHideSecondsSelected(seconds) },
                    )
                }
            }

            item { SettingsSectionHeader("Skip interval") }
            items(PlayerSettings.SKIP_OPTIONS) { seconds ->
                RadioRow(
                    label = "$seconds seconds",
                    selected = seconds == model.skipSeconds,
                    onClick = { controller.onSkipSecondsSelected(seconds) },
                )
            }

            item { SettingsSectionHeader("Video information") }
            val info = model.videoInfo
            if (info == null) {
                item { InfoRow("Video", "No video loaded") }
            } else {
                item { InfoRow("Resolution", formatResolution(info.width, info.height)) }
                item { InfoRow("Frame rate (file)", info.frameRate?.let(::formatFps) ?: "Unknown") }
                item { InfoRow("Frame rate (playing)", formatFps(info.renderedFps)) }
                item { InfoRow("Dropped frames", info.droppedFrames.toString()) }
                item { InfoRow("Video codec", formatCodec(info.videoMimeType)) }
                item { InfoRow("Decoder", info.decoderName ?: "Unknown") }
                item { InfoRow("Video bitrate", info.bitrate?.let(::formatBitrate) ?: "Unknown") }
                item { InfoRow("Dynamic range", formatDynamicRange(info.dynamicRange)) }
                item { InfoRow("Duration", formatTime(info.durationMs)) }
                item { InfoRow("Audio codec", formatCodec(info.audioMimeType)) }
                item { InfoRow("Audio channels", info.audioChannels?.let(::formatChannels) ?: "Unknown") }
                item { InfoRow("Audio sample rate", info.audioSampleRate?.let { "$it Hz" } ?: "Unknown") }
            }
        }
    }
}
