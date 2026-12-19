package dev.blacktea.videoplayer.view.components

import dev.blacktea.videoplayer.R
import androidx.compose.ui.res.stringResource
import android.graphics.Bitmap
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.view.theme.LibraryCardColor

/**
 * One video in the library grid: its picture with the length in a corner, then the title and details.
 * The picture is loaded on demand by [loadThumbnail], so a long list only loads what is on screen.
 * While videos are being picked ([selecting]) every card shows a round mark, filled with a tick when [selected].
 */
@Composable
fun VideoCard(
    title: String,
    durationText: String,
    details: String,
    loadThumbnail: suspend () -> Bitmap?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selecting: Boolean = false,
    selected: Boolean = false,
    favorite: Boolean = false,
    onFavoriteClick: () -> Unit = {},
) {
    val thumbnail by produceState<Bitmap?>(initialValue = null, key1 = title, key2 = durationText) {
        value = loadThumbnail()
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(14.dp))
                .background(LibraryCardColor),
        ) {
            val picture = thumbnail
            if (picture != null) {
                Image(
                    bitmap = picture.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.18f),
                    modifier = Modifier.align(Alignment.Center).size(40.dp),
                )
            }
            if (selected) Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.22f)))
            if (selecting) SelectionMark(selected = selected, modifier = Modifier.align(Alignment.TopStart).padding(8.dp))
            if (!selecting) FavoriteHeart(favorite = favorite, onClick = onFavoriteClick, modifier = Modifier.align(Alignment.TopEnd))
            if (durationText.isNotEmpty()) {
                Text(
                    text = durationText,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.72f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            color = Color.White,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp),
        )
        if (details.isNotEmpty()) {
            Text(
                text = details,
                color = Color.White.copy(alpha = 0.55f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                modifier = Modifier.padding(start = 2.dp, end = 2.dp, top = 2.dp, bottom = 4.dp),
            )
        }
    }
}

/** The small heart in the corner of a picture: filled for a favorite. Tapping it adds or removes the video from the favorites. */
@Composable
private fun FavoriteHeart(favorite: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // The touch area is bigger than the dark circle it draws.
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(28.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
        ) {
            Icon(
                if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = stringResource(if (favorite) R.string.remove_from_favorites else R.string.add_to_favorites),
                tint = if (favorite) Color(0xFFFF4D6D) else Color.White,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

/** The round mark in the corner of a card while videos are being picked. */
@Composable
private fun SelectionMark(selected: Boolean, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(if (selected) Color.White else Color.Black.copy(alpha = 0.45f))
            .border(2.dp, Color.White, CircleShape),
    ) {
        if (selected) Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.selected), tint = Color.Black, modifier = Modifier.size(16.dp))
    }
}
