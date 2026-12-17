package eu.kanade.presentation.more

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.data.profile.LocalProfile
import kotlinx.coroutines.launch
import mihon.icons.materialsymbols.MaterialSymbols
import mihon.icons.materialsymbols.rounded.Edit
import tachiyomi.i18n.MR
import tachiyomi.presentation.core.components.material.padding
import tachiyomi.presentation.core.i18n.stringResource

@Composable
fun ProfileDialog(
    profiles: List<LocalProfile>,
    activeId: Long,
    onSave: suspend (Long?, String) -> Boolean,
    onSelect: suspend (Long) -> Boolean,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var editing by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var name by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableLongStateOf(activeId) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val duplicate = profiles.any { it.id != editingId && it.name.equals(name.trim(), ignoreCase = true) }
    val cancel = {
        if (!busy) {
            if (editing) editing = false else onDismiss()
            failed = false
        }
    }

    AlertDialog(
        onDismissRequest = cancel,
        title = {
            val title = when {
                !editing -> MR.strings.local_profiles
                editingId == null -> MR.strings.add_profile
                else -> MR.strings.rename_profile
            }
            Text(stringResource(title))
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (editing) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        enabled = !busy,
                        label = { Text(stringResource(MR.strings.name)) },
                        isError = duplicate,
                        supportingText = {
                            if (duplicate) Text(stringResource(MR.strings.profile_exists))
                        },
                    )
                } else {
                    Text(stringResource(MR.strings.profile_scope), style = MaterialTheme.typography.bodyMedium)
                    for (profile in profiles) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.weight(1f).selectable(
                                    selected = selected == profile.id,
                                    enabled = !busy,
                                    role = Role.RadioButton,
                                    onClick = {
                                        selected = profile.id
                                        failed = false
                                    },
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = selected == profile.id, onClick = null)
                                Text(profile.name, Modifier.padding(start = MaterialTheme.padding.medium))
                            }
                            IconButton(
                                enabled = !busy,
                                onClick = {
                                    editingId = profile.id
                                    name = profile.name
                                    editing = true
                                    failed = false
                                },
                            ) {
                                Icon(MaterialSymbols.Rounded.Edit, stringResource(MR.strings.rename_profile))
                            }
                        }
                    }
                    TextButton(
                        enabled = !busy,
                        onClick = {
                            editingId = null
                            name = ""
                            editing = true
                            failed = false
                        },
                    ) { Text(stringResource(MR.strings.add_profile)) }
                    if (selected != activeId) Text(stringResource(MR.strings.profile_restart))
                }
                if (failed) {
                    val message = if (editing) MR.strings.internal_error else MR.strings.profile_busy
                    Text(stringResource(message), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            val enabled = if (editing) name.isNotBlank() && !duplicate else selected != activeId
            TextButton(
                enabled = !busy && enabled,
                onClick = {
                    busy = true
                    scope.launch {
                        if (editing) {
                            failed = !onSave(editingId, name)
                            editing = failed
                            busy = false
                        } else {
                            failed = !onSelect(selected)
                            busy = !failed
                        }
                    }
                },
            ) {
                Text(stringResource(if (editing) MR.strings.action_save else MR.strings.switch_profile))
            }
        },
        dismissButton = {
            TextButton(enabled = !busy, onClick = cancel) { Text(stringResource(MR.strings.action_cancel)) }
        },
    )
}
