package com.ghostgramlabs.speakalert.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ghostgramlabs.speakalert.R
import com.ghostgramlabs.speakalert.domain.PAUSE_UNTIL_RESUMED
import com.ghostgramlabs.speakalert.domain.nextLocalMidnight
import kotlinx.coroutines.delay

@Composable
internal fun reminderPauseIsActive(until: Long): Boolean {
    val now = remember(until) { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        if (until == PAUSE_UNTIL_RESUMED) return@LaunchedEffect
        while (until > now.value) {
            // Recheck periodically so clock changes do not leave an expired pause displayed.
            delay((until - now.value).coerceAtMost(60_000L))
            now.value = System.currentTimeMillis()
        }
    }
    return until > now.value
}

@Composable
internal fun ReminderPauseDialog(
    title: String,
    onDismiss: () -> Unit,
    onPause: (Long) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.reminder_pause_description))
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onPause(nextLocalMidnight()) }
                ) { Text(stringResource(R.string.reminder_pause_today)) }
                OutlinedButton(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onPause(PAUSE_UNTIL_RESUMED) }
                ) { Text(stringResource(R.string.reminder_pause_until_resumed)) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        }
    )
}
