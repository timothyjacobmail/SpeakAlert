package com.ghostgramlabs.speakalert.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ghostgramlabs.speakalert.data.repository.SettingsRepository
import com.ghostgramlabs.speakalert.util.APP_DISPLAY_NAME
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
    private val reminderRepository: com.ghostgramlabs.speakalert.data.repository.ReminderRepository,
    private val alarmScheduler: com.ghostgramlabs.speakalert.alarm.AlarmScheduler
) : ViewModel() {

    val autoPlayEnabled = settingsRepository.autoPlayEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val autoPlayOnUnlockOnly = settingsRepository.autoPlayOnUnlockOnly
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val defaultSnoozeDuration = settingsRepository.defaultSnoozeDuration
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 5)

    val defaultFollowUpMinutes = settingsRepository.defaultFollowUpMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val speakTextIfNoVoice = settingsRepository.speakTextIfNoVoice
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val privatePlaybackEnabled = settingsRepository.privatePlaybackEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val dndBypassEnabled = settingsRepository.dndBypassEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val toneOnlyMode = settingsRepository.toneOnlyMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val toneOnlyAlertToneUri = settingsRepository.toneOnlyAlertToneUri
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val ttsLanguageMode = settingsRepository.ttsLanguageMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val persistUntilDone = settingsRepository.persistUntilDone
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val followUpMaxRepeats = settingsRepository.followUpMaxRepeats
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val themeMode = settingsRepository.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    
    val fullScreenAlertEnabled = settingsRepository.fullScreenAlertEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val showVoiceRecordingSection = settingsRepository.showVoiceRecordingSection
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val experimentalVoiceEnhancementEnabled = settingsRepository.experimentalVoiceEnhancementEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val showAudioFileSection = settingsRepository.showAudioFileSection
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val showTypedReminderSection = settingsRepository.showTypedReminderSection
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val showShortLabelSection = settingsRepository.showShortLabelSection
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    fun setAutoPlayEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoPlayEnabled(enabled)
        }
    }

    fun setAutoPlayOnUnlockOnly(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoPlayOnUnlockOnly(enabled)
        }
    }

    fun setDefaultSnoozeDuration(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultSnoozeDuration(minutes)
        }
    }

    fun setDefaultFollowUpMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setDefaultFollowUpMinutes(minutes)
        }
    }

    fun setFollowUpMaxRepeats(count: Int) {
        viewModelScope.launch {
            settingsRepository.setFollowUpMaxRepeats(count)
        }
    }

    fun setSpeakTextIfNoVoice(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setSpeakTextIfNoVoice(enabled)
        }
    }

    fun setPrivatePlaybackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPrivatePlaybackEnabled(enabled)
        }
    }

    fun setDndBypassEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDndBypassEnabled(enabled)
        }
    }

    fun setToneOnlyMode(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setToneOnlyMode(enabled)
        }
    }

    fun setToneOnlyAlertToneUri(uri: String?) {
        viewModelScope.launch {
            settingsRepository.setToneOnlyAlertToneUri(uri)
        }
    }

    fun setTtsLanguageMode(mode: Int) {
        viewModelScope.launch {
            settingsRepository.setTtsLanguageMode(mode)
        }
    }

    fun setPersistUntilDone(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setPersistUntilDone(enabled)
        }
    }

    fun setThemeMode(mode: Int) {
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun setFullScreenAlertEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setFullScreenAlertEnabled(enabled)
        }
    }

    fun setShowVoiceRecordingSection(visible: Boolean) {
        viewModelScope.launch { settingsRepository.setShowVoiceRecordingSection(visible) }
    }

    fun setExperimentalVoiceEnhancementEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setExperimentalVoiceEnhancementEnabled(enabled) }
    }

    fun setShowAudioFileSection(visible: Boolean) {
        viewModelScope.launch { settingsRepository.setShowAudioFileSection(visible) }
    }

    fun setShowTypedReminderSection(visible: Boolean) {
        viewModelScope.launch { settingsRepository.setShowTypedReminderSection(visible) }
    }

    fun setShowShortLabelSection(visible: Boolean) {
        viewModelScope.launch { settingsRepository.setShowShortLabelSection(visible) }
    }

    // Reflects the device clock until the user chooses explicitly, so the switch opens
    // on the format they already see everywhere else on the phone.
    val use24HourTime = com.ghostgramlabs.speakalert.util.TimeFormat.changes

    fun setUse24HourTime(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setUse24HourTime(enabled) }
    }

    val debugLoggingEnabled = settingsRepository.debugLoggingEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun setDebugLoggingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDebugLoggingEnabled(enabled)
            // If enabled, force a log to confirm
            if (enabled) {
                 com.ghostgramlabs.speakalert.util.FileLogger.isEnabled = true
                 com.ghostgramlabs.speakalert.util.FileLogger.log("Logging enabled via Settings")
            }
        }
    }
    
    val appVolume = settingsRepository.appVolume
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f)
    
    val loopTimeoutMinutes = settingsRepository.loopTimeoutMinutes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 10)

    // Quiet Time State
    val pausedUntil = settingsRepository.pauseRemindersUntil

    fun setPausedUntil(until: Long) {
        viewModelScope.launch { settingsRepository.setPauseRemindersUntil(until) }
    }

    val quietTimeEnabled = settingsRepository.quietTimeEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val quietTimeStartHour = settingsRepository.quietTimeStartHour
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 22)
    val quietTimeStartMinute = settingsRepository.quietTimeStartMinute
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)
    val quietTimeEndHour = settingsRepository.quietTimeEndHour
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 7)
    val quietTimeEndMinute = settingsRepository.quietTimeEndMinute
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    fun setAppVolume(volume: Float) {
        viewModelScope.launch {
            settingsRepository.setAppVolume(volume)
        }
    }
    
    fun setLoopTimeoutMinutes(minutes: Int) {
        viewModelScope.launch {
            settingsRepository.setLoopTimeoutMinutes(minutes)
        }
    }
    
    fun setQuietTimeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setQuietTimeEnabled(enabled)
        }
    }
    
    fun setQuietTimeStart(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setQuietTimeStart(hour, minute)
        }
    }
    
    fun setQuietTimeEnd(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.setQuietTimeEnd(hour, minute)
        }
    }
    
    fun sendLogs(context: android.content.Context) {
        val logFile = com.ghostgramlabs.speakalert.util.FileLogger.getLogFile()
        if (logFile == null || !logFile.exists()) {
             android.widget.Toast.makeText(context, "No log file found", android.widget.Toast.LENGTH_SHORT).show()
             return
        }
        
        val uri = androidx.core.content.FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            logFile
        )
        
        val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_EMAIL, arrayOf("ghostgramlabs@gmail.com"))
            putExtra(android.content.Intent.EXTRA_SUBJECT, "$APP_DISPLAY_NAME App Logs")
            putExtra(android.content.Intent.EXTRA_STREAM, uri)
            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        
        try {
            context.startActivity(android.content.Intent.createChooser(intent, "Send Logs"))
        } catch (e: Exception) {
            android.widget.Toast.makeText(context, "No email app found", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    /** Writes all upcoming (active) reminders, including their audio, to [uri] as a ZIP backup. */
    /**
     * Opens the save dialog only when there is something to save. Checking afterwards left an
     * empty file behind, because the dialog creates the file before the app sees it.
     */
    fun requestBackup(context: android.content.Context, openSaveDialog: () -> Unit) {
        viewModelScope.launch {
            if (reminderRepository.getAllActiveReminders().isEmpty()) {
                showToast(context, context.getString(com.ghostgramlabs.speakalert.R.string.backup_export_none))
            } else {
                openSaveDialog()
            }
        }
    }

    fun exportBackup(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                val reminders = reminderRepository.getAllActiveReminders()
                if (reminders.isEmpty()) {
                    showToast(context, context.getString(com.ghostgramlabs.speakalert.R.string.backup_export_none))
                    return@launch
                }
                val count = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.ghostgramlabs.speakalert.data.backup.ReminderBackupManager.export(context, uri, reminders)
                }
                showToast(context, context.getString(com.ghostgramlabs.speakalert.R.string.backup_export_success, count))
            } catch (e: Exception) {
                com.ghostgramlabs.speakalert.util.FileLogger.logError("BACKUP", "Export failed", e)
                showToast(context, context.getString(com.ghostgramlabs.speakalert.R.string.backup_export_failed))
            }
        }
    }

    /** Restores reminders from a ZIP backup at [uri] and schedules the imported ones. */
    fun importBackup(context: android.content.Context, uri: android.net.Uri) {
        viewModelScope.launch {
            try {
                val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    com.ghostgramlabs.speakalert.data.backup.ReminderBackupManager.import(
                        context, uri, reminderRepository
                    ) { reminder -> alarmScheduler.schedule(reminder) }
                }
                val message = if (result.skippedDuplicates == 0 && result.skippedExpired == 0) {
                    context.getString(com.ghostgramlabs.speakalert.R.string.backup_import_success, result.imported)
                } else {
                    context.getString(
                        com.ghostgramlabs.speakalert.R.string.backup_import_skipped,
                        result.imported, result.skippedDuplicates, result.skippedExpired
                    )
                }
                showToast(context, message)
                com.ghostgramlabs.speakalert.widget.SpeakAlertWidgetUpdater.requestUpdate(context)
            } catch (e: Exception) {
                com.ghostgramlabs.speakalert.util.FileLogger.logError("BACKUP", "Import failed", e)
                showToast(context, context.getString(com.ghostgramlabs.speakalert.R.string.backup_import_failed))
            }
        }
    }

    private fun showToast(context: android.content.Context, message: String) {
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
    }

    fun scheduleTestReminder(context: android.content.Context) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val triggerTime = now + 10_000 // 10 seconds from now
            
            val reminder = com.ghostgramlabs.speakalert.data.model.ReminderEntity(
                title = context.getString(com.ghostgramlabs.speakalert.R.string.set_test_reminder_title),
                reminderText = context.getString(com.ghostgramlabs.speakalert.R.string.set_test_reminder_text),
                nextTriggerAt = triggerTime,
                recurrenceType = com.ghostgramlabs.speakalert.domain.models.RecurrenceType.NONE,
                createdAt = now,
                // updatedAt = now -- Field doesn't exist in Entity
            )
            
            val id = reminderRepository.insertReminder(reminder)
            // We need to schedule it too! insert doesn't auto-schedule usually?
            // "AddEditViewModel" schedules it manually.
            val savedReminder = reminder.copy(id = id)
            alarmScheduler.schedule(savedReminder)
        }
    }
}
