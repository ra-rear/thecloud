package com.drdisagree.teledrive.domain.repository

import com.drdisagree.teledrive.core.common.AppResult
import com.drdisagree.teledrive.domain.model.BackupSession
import com.drdisagree.teledrive.domain.model.BackupTrigger
import kotlinx.coroutines.flow.Flow

interface BackupRepository {

    fun observeActiveSessions(): Flow<List<BackupSession>>

    fun observeLastBackupAt(): Flow<Long?>

    /** Returns the session id of every drive that had something to back up. */
    suspend fun startBackup(trigger: BackupTrigger): AppResult<List<String>>

    suspend fun pauseBackup(sessionId: String)

    suspend fun resumeBackup(sessionId: String)

    suspend fun cancelBackup(sessionId: String)

    suspend fun syncActiveSessionsWithSelection()

    /** Called at startup so sessions whose transfers finished while the app was dead settle. */
    suspend fun refreshActiveSessions()
}
