package com.example.calendario

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource

enum class EditRecurringOption { SINGLE_EVENT, ALL_EVENTS }

@Composable
fun EditRecurringEventDialog(onDismissRequest: () -> Unit, onConfirm: (EditRecurringOption) -> Unit) {
    var selectedOption by remember { mutableStateOf<EditRecurringOption?>(null) }
    AppDialog(
        onDismissRequest = onDismissRequest,
        title = stringResource(id = R.string.edit_recurring_event_dialog_title),
        confirmButton = { 
            DialogConfirmButton(
                text = stringResource(id = R.string.accept),
                onClick = { selectedOption?.let(onConfirm) },
                enabled = selectedOption != null
            )
        },
        dismissButton = { DialogDismissButton(onDismiss = onDismissRequest) }
    ) {
        Column { 
            listOf(
                EditRecurringOption.SINGLE_EVENT to stringResource(R.string.edit_recurring_event_dialog_single_event), 
                EditRecurringOption.ALL_EVENTS to stringResource(R.string.edit_all_events_option)
            ).forEach { (opt, txt) ->
                DialogOptionRow(
                    text = txt,
                    isSelected = selectedOption == opt,
                    onClick = { selectedOption = opt }
                )
            }
        }
    }
}
