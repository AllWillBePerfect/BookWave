package com.awbp.bookwave.core.ui.reader

import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType

internal fun pageIndexForInput(input: String, pageCount: Int): Int? =
    input.trim().toIntOrNull()?.takeIf { it in 1..pageCount }?.minus(1)

@Composable
internal fun PageJumpDialog(pageCount: Int, onDismiss: () -> Unit, onSeek: (Int) -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    val page = pageIndexForInput(input, pageCount)
    val focus = remember { FocusRequester() }
    fun submit() {
        if (page == null) return
        onDismiss()
        onSeek(page)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Перейти к странице") },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.focusRequester(focus),
                singleLine = true,
                label = { Text("Номер страницы") },
                supportingText = { Text("От 1 до $pageCount") },
                isError = input.isNotEmpty() && page == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { submit() }),
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        },
        confirmButton = { TextButton(enabled = page != null, onClick = { submit() }) { Text("Перейти") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } },
    )
}
