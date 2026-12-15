package com.gorman.ourmemoryapp.ui.admin

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gorman.ourmemoryapp.R
import com.gorman.ourmemoryapp.data.content.EditSession

@Composable
fun EditConflictDialog(session: EditSession?, saving: Boolean) {
    val values = session?.conflict?.collectAsStateWithLifecycle()?.value
    if (saving && values == null) {
        androidx.compose.ui.window.Dialog(onDismissRequest = {}) {
            androidx.compose.material3.CircularProgressIndicator()
        }
    }
    if (session == null) return
    val (original, local, remote) = values ?: return
    AlertDialog(
        onDismissRequest = { session.choose(null) },
        title = { Text(stringResource(R.string.edit_conflict)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.edit_original))
                Text(original)
                Text(stringResource(R.string.edit_local))
                Text(local)
                Text(stringResource(R.string.edit_remote))
                Text(remote)
            }
        },
        confirmButton = {
            TextButton(onClick = { session.choose(true) }) { Text(stringResource(R.string.edit_local)) }
        },
        dismissButton = {
            TextButton(onClick = { session.choose(false) }) { Text(stringResource(R.string.edit_remote)) }
            TextButton(onClick = { session.choose(null) }) { Text(stringResource(R.string.edit_back)) }
        }
    )
}
