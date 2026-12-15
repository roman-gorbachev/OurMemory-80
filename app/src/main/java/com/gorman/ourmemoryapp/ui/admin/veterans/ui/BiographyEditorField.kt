package com.gorman.ourmemoryapp.ui.admin.veterans.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.gorman.ourmemoryapp.R
import com.gorman.ourmemoryapp.ui.admin.veterans.models.VeteranEditorUiIntent
import com.gorman.ourmemoryapp.ui.admin.veterans.models.VeteranEditorUiState

@Composable
fun BiographyEditorField(
    value: String,
    field: String,
    label: Int,
    minLines: Int,
    state: VeteranEditorUiState.Editing,
    onValueChange: (String) -> Unit,
    onIntent: (VeteranEditorUiIntent) -> Unit,
    placeholder: (@Composable () -> Unit)? = null
) {
    var input by remember(state.form.language, field) { mutableStateOf(TextFieldValue(value)) }
    var selected by remember { mutableStateOf<TextRange?>(null) }
    var search by remember { mutableStateOf("") }
    val current = if (input.text == value) input else TextFieldValue(value)
    OutlinedTextField(
        value = current,
        onValueChange = {
            input = it;
        if (it.text != value) onValueChange(it.text)
        },
        label = { Text(stringResource(label)) },
        placeholder = placeholder,
        minLines = minLines,
        enabled = !state.isSaving,
        modifier = Modifier.fillMaxWidth()
    )
    TextButton(
        enabled = !state.isSaving && !current.selection.collapsed,
        onClick = {
            selected = current.selection;
        search = ""
        }
    ) { Text(stringResource(R.string.add_veteran_link)) }

    state.form.editorial.links[state.form.language?.key ?: "ru"].orEmpty()
        .filter { it.field == field && it.validIn(value) }
        .forEach { link ->
            TextButton(
                enabled = !state.isSaving,
                onClick = {
                    onIntent(VeteranEditorUiIntent.OnBiographyLinkChange(field, value, link.start, link.end, null))
                }
            ) { Text(stringResource(R.string.remove_veteran_link, value.substring(link.start, link.end))) }
        }

    val range = selected ?: return
    AlertDialog(
        onDismissRequest = { selected = null },
        title = { Text(stringResource(R.string.add_veteran_link)) },
        text = {
            LazyColumn {
                item {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text(stringResource(R.string.search_by_name)) }
                    )
                }
                items(
                    state.veterans.filter {
                    it.id != state.form.id && it.name.contains(search.trim(), ignoreCase = true)
                },
                    key = { it.id }
                ) { veteran ->
                    TextButton(onClick = {
                        if (range.max <= value.length && value.substring(range.min, range.max).isNotBlank()) {
                            onIntent(
                                VeteranEditorUiIntent.OnBiographyLinkChange(
                                    field,
                                    value,
                                    range.min,
                                    range.max,
                                    veteran.id
                                )
                            )
                        }
                        selected = null
                    }) { Text("${veteran.name} · ${veteran.years} · #${veteran.id}") }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { selected = null }) { Text(stringResource(R.string.cancel)) } }
    )
}
