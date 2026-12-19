package dev.blacktea.videoplayer.view.components

import dev.blacktea.videoplayer.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.view.theme.LibraryCardColor

/** A folder the videos can move to, as the dialog lists it. */
data class FolderOption(val name: String, val details: String)

/**
 * The dialog for choosing where picked videos move to: one of the existing [folders], or a new folder
 * named in [nameState]. The text of the new name lives in [nameState], which the controller owns.
 */
@Composable
fun MoveFolderDialog(
    folders: List<FolderOption>,
    nameState: TextFieldState,
    canCreate: Boolean,
    onFolderChosen: (index: Int) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LibraryCardColor,
        title = { Text(stringResource(R.string.move_to), color = Color.White) },
        text = {
            Column {
                if (folders.isNotEmpty()) {
                    LazyColumn(modifier = Modifier.heightIn(max = 240.dp)) {
                        itemsIndexed(folders) { index, folder ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onFolderChosen(index) }
                                    .padding(vertical = 10.dp, horizontal = 4.dp),
                            ) {
                                Text(folder.name, color = Color.White, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
                                Text(folder.details, color = Color.White.copy(alpha = 0.55f), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                Text(stringResource(R.string.new_folder), color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(6.dp))
                BasicTextField(
                    state = nameState,
                    lineLimits = TextFieldLineLimits.SingleLine,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    cursorBrush = SolidColor(Color.White),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    onKeyboardAction = { if (canCreate) onCreate() },
                    decorator = { innerTextField ->
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                                .padding(horizontal = 16.dp),
                        ) {
                            if (nameState.text.isEmpty()) Text(stringResource(R.string.folder_name), color = Color.White.copy(alpha = 0.5f), maxLines = 1)
                            innerTextField()
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onCreate, enabled = canCreate) { Text(stringResource(R.string.create_and_move)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), color = Color.White) }
        },
    )
}
