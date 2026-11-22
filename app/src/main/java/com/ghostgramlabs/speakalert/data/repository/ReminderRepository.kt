package com.ghostgramlabs.speakalert.data.repository

import android.content.Context
import com.ghostgramlabs.speakalert.data.database.ReminderDao
import com.ghostgramlabs.speakalert.data.model.ReminderEntity
import com.ghostgramlabs.speakalert.widget.SpeakAlertWidgetUpdater
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import com.ghostgramlabs.speakalert.data.retention.RecordedReminderExpiry
import com.ghostgramlabs.speakalert.data.retention.RecordedReminderExpiryWorker
import java.io.File

interface ReminderRepository {
    fun getAllRemindersStream(): Flow<List<ReminderEntity>>
    fun getActiveRemindersStream(): Flow<List<ReminderEntity>>
    fun getCompletedRemindersStream(): Flow<List<ReminderEntity>>
    suspend fun getReminder(id: Long): ReminderEntity?
    suspend fun getAllActiveReminders(): List<ReminderEntity>
    suspend fun insertReminder(reminder: ReminderEntity): Long
    suspend fun updateReminder(reminder: ReminderEntity)
    suspend fun setAlertsPausedUntil(id: Long, until: Long)
    suspend fun extendUnfiredReminder(id: Long, expectedTime: Long, updatedTime: Long, now: Long): Boolean
    suspend fun deleteReminder(reminder: ReminderEntity)
}

class OfflineReminderRepository(
    private val context: Context,
    private val reminderDao: ReminderDao,
    private val now: () -> Long = System::currentTimeMillis,
    private val scheduleExpiry: (ReminderEntity) -> Unit = { RecordedReminderExpiryWorker.schedule(context, it) }
) : ReminderRepository {
    private val expiry = RecordedReminderExpiry(File(context.filesDir, "reminders"))
    private fun unexpired(reminders: List<ReminderEntity>): List<ReminderEntity> {
        val at = now()
        return reminders.filterNot { expiry.isExpired(it, at) }
    }
    // Canonical path checks can touch storage. Keep them off Compose's UI dispatcher.
    override fun getAllRemindersStream(): Flow<List<ReminderEntity>> = reminderDao.getAllReminders().map(::unexpired).flowOn(Dispatchers.Default)
    override fun getActiveRemindersStream(): Flow<List<ReminderEntity>> = reminderDao.getActiveReminders().map(::unexpired).flowOn(Dispatchers.Default)
    override fun getCompletedRemindersStream(): Flow<List<ReminderEntity>> = reminderDao.getCompletedReminders().map(::unexpired).flowOn(Dispatchers.Default)
    override suspend fun getReminder(id: Long): ReminderEntity? = reminderDao.getReminderById(id)?.takeUnless { expiry.isExpired(it, now()) }
    override suspend fun getAllActiveReminders(): List<ReminderEntity> = unexpired(reminderDao.getAllActiveRemindersOnce())
    override suspend fun insertReminder(reminder: ReminderEntity): Long {
        val id = reminderDao.insertReminder(reminder)
        requestExpiry(reminder.copy(id = id))
        SpeakAlertWidgetUpdater.requestUpdate(context)
        return id
    }
    override suspend fun updateReminder(reminder: ReminderEntity) {
        // Alarm and editor snapshots may predate a pause change. Keep the current pause and
        // creation time under the same database transaction as the update.
        val original = reminderDao.updatePreservingPause(reminder) ?: return
        val updated = reminder.copy(createdAt = original.createdAt)
        // Playback, snooze and Done do not change expiry. Avoid another WorkManager database
        // transaction for each of those updates; the existing job and periodic sweep remain.
        if (expiry.expiresAt(original) != expiry.expiresAt(updated)) requestExpiry(updated)
        SpeakAlertWidgetUpdater.requestUpdate(context)
    }

    override suspend fun setAlertsPausedUntil(id: Long, until: Long) {
        reminderDao.setAlertsPausedUntil(id, until)
    }
    override suspend fun deleteReminder(reminder: ReminderEntity) {
        reminderDao.deleteReminder(reminder)
        SpeakAlertWidgetUpdater.requestUpdate(context)
    }

    private fun requestExpiry(reminder: ReminderEntity) {
        // A maintenance scheduling failure must not turn an already-saved reminder into a
        // failed save. Startup and periodic sweeps also enforce retention.
        runCatching { scheduleExpiry(reminder) }
            .onFailure { android.util.Log.w("RecordingExpiry", "Could not schedule recording cleanup", it) }
    }

    override suspend fun extendUnfiredReminder(id: Long, expectedTime: Long, updatedTime: Long, now: Long): Boolean {
        val updated = reminderDao.extendUnfiredReminder(id, expectedTime, updatedTime, now) == 1
        if (updated) SpeakAlertWidgetUpdater.requestUpdate(context)
        return updated
    }
}
