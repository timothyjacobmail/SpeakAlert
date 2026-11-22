package com.ghostgramlabs.speakalert.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.ghostgramlabs.speakalert.domain.PAUSE_UNTIL_RESUMED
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
