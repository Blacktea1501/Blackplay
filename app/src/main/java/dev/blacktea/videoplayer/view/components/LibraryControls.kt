package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.view.theme.LibraryCardColor

/** The search box above the grid. Holds no state: the text lives in the controller. */
@Composable
fun LibrarySearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    TextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        placeholder = { Text("Search videos") },
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                }
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        shape = CircleShape,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = LibraryCardColor,
            unfocusedContainerColor = LibraryCardColor,
            focusedTextColor = Color.White,
            unfocusedTextColor = Color.White,
            cursorColor = Color.White,
            focusedPlaceholderColor = Color.White.copy(alpha = 0.5f),
            unfocusedPlaceholderColor = Color.White.copy(alpha = 0.5f),
            focusedLeadingIconColor = Color.White.copy(alpha = 0.7f),
            unfocusedLeadingIconColor = Color.White.copy(alpha = 0.7f),
            focusedTrailingIconColor = Color.White.copy(alpha = 0.7f),
            unfocusedTrailingIconColor = Color.White.copy(alpha = 0.7f),
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent,
        ),
        modifier = modifier.fillMaxWidth(),
    )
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
