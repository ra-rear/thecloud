package com.drdisagree.teledrive.core.transfer

import android.content.Context
import com.drdisagree.teledrive.R
import com.drdisagree.teledrive.core.common.AppNotifications

class AndroidBackupIssueNotifier(
    private val context: Context,
    private val appNotifications: AppNotifications
) : BackupIssueNotifier {

    override suspend fun foldersUnreadable(chatId: Long) {
        appNotifications.notifyBackupResult(
            title = context.getString(R.string.notification_backup_complete),
            message = context.getString(R.string.notification_backup_unreadable),
            chatId = chatId
        )
    }

    override fun foldersReadable(chatId: Long) = Unit
}
