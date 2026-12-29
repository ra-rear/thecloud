package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType

class DriveProgressTracker {

    fun update(active: List<TransferEntity>, openChatId: Long?): List<DriveTransferProgress> {
        // Simple per-drive progress: group by chatId and return one progress per drive
        val byDrive = active.groupBy { it.chatId ?: openChatId }
        return byDrive.keys.map { chatId ->
            val driveTransfers = byDrive[chatId]!!
            val running = driveTransfers.filter { it.state == TransferState.RUNNING }
            DriveTransferProgress(
                chatId = chatId,
                position = running.size + 1,
                total = driveTransfers.size,
                percent = if (driveTransfers.isNotEmpty()) 50 else 0, // simplified
                speedBytesPerSecond = running.sumOf { it.speedBytesPerSecond },
                currentName = running.firstOrNull()?.displayName ?: driveTransfers.first().displayName,
                runningCount = running.size,
                uploading = active.any { it.type == TransferType.UPLOAD || it.type == TransferType.BACKUP },
                downloading = active.any { it.type == TransferType.DOWNLOAD || it.type == TransferType.RESTORE }
            )
        }
    }
}
