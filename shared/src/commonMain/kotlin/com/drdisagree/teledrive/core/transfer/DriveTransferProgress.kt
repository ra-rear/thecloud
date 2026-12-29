package com.drdisagree.teledrive.core.transfer

import com.drdisagree.teledrive.data.local.entity.TransferEntity
import com.drdisagree.teledrive.domain.model.TransferState
import com.drdisagree.teledrive.domain.model.TransferType

data class DriveTransferProgress(
    val chatId: Long?,
    val position: Int,
    val total: Int,
    val percent: Int,
    val speedBytesPerSecond: Long,
    val currentName: String,
    val runningCount: Int,
    val uploading: Boolean,
    val downloading: Boolean
)
