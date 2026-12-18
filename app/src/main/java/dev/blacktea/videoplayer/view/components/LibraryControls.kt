package dev.blacktea.videoplayer.view.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.*
import androidx.compose.foundation.text.input.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.view.theme.LibraryCardColor

/**
 * The search box above the grid. The text lives in [state], which the controller owns.
 * With [compact] it is a slimmer box, so the header takes less room while the list scrolls.
 */
@Composable
fun LibrarySearchField(
    state: TextFieldState,
    onClear: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val height by animateDpAsState(if (compact) 40.dp else 56.dp, label = "searchHeight")
    val empty = state.text.isEmpty()
    BasicTextField(
        state = state,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
        cursorBrush = SolidColor(Color.White),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier.height(height),
        decorator = { innerTextField ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxSize()
                    .background(LibraryCardColor, CircleShape)
                    .padding(start = 16.dp, end = if (empty) 16.dp else 4.dp),
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (empty) Text("Search videos", color = Color.White.copy(alpha = 0.5f), maxLines = 1)
                    innerTextField()
                }
                if (!empty) {
                    IconButton(onClick = onClear, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.Filled.Clear,
                            contentDescription = "Clear search",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        },
    )
}

/** The chosen folder as a small pill for the compact header. Tapping it shows all folders again. */
@Composable
fun SelectedFolderPill(name: String, onClear: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .widthIn(max = 110.dp)
            .height(32.dp)
            .background(Color.White, CircleShape)
            .clip(CircleShape)
            .clickable(onClick = onClear)
            .padding(start = 12.dp, end = 8.dp),
    ) {
        Text(name, color = Color.Black, style = MaterialTheme.typography.labelLarge, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
        Icon(
            Icons.Filled.Clear,
            contentDescription = "Show all folders",
            tint = Color.Black,
            modifier = Modifier.padding(start = 4.dp).size(16.dp),
        )
    }
}

/** A row of folder chips: "All" first, then each folder. */
@Composable
fun FolderChips(
    folders: List<String>,
    selected: String?,
    onSelected: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        item { FolderChip(label = "All", selected = selected == null, onClick = { onSelected(null) }) }
        items(folders) { name ->
            FolderChip(label = name, selected = selected == name, onClick = { onSelected(name) })
        }
    }
}

@Composable
private fun FolderChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            containerColor = LibraryCardColor,
            labelColor = Color.White.copy(alpha = 0.8f),
            selectedContainerColor = Color.White,
            selectedLabelColor = Color.Black,
        ),
        border = null,
    )
}

/** A centered message for empty states, with room for buttons below the text. */
@Composable
fun LibraryMessage(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(horizontal = 32.dp),
    ) {
        Text(title, color = Color.White, style = MaterialTheme.typography.titleMedium)
        Text(text, color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        actions()
    }
}
