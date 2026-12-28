package com.drdisagree.teledrive.core.transfer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.drdisagree.teledrive.data.local.dao.TransferDao
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.model.TransferType
import com.drdisagree.teledrive.domain.repository.TransferRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.koin.mp.KoinPlatform

class TransferActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val transferRepository = KoinPlatform.getKoin().get<TransferRepository>()
                val scheduler = KoinPlatform.getKoin().get<TransferScheduler>()
                val settingsRepository = KoinPlatform.getKoin().get<SettingsRepository>()
                val transferDao = KoinPlatform.getKoin().get<TransferDao>()
                val kind = when (intent.getStringExtra(TransferLiveAlert.EXTRA_TRANSFER_KIND)) {
                    "upload" -> TransferCardKind.UPLOAD
                    "download" -> TransferCardKind.DOWNLOAD
                    else -> null
                }
                val targetTypes = when (kind) {
                    TransferCardKind.UPLOAD -> setOf(TransferType.UPLOAD, TransferType.BACKUP)
                    TransferCardKind.DOWNLOAD -> setOf(TransferType.DOWNLOAD, TransferType.RESTORE)
                    null -> null
                }
                val standalone = intent.getBooleanExtra(TransferLiveAlert.EXTRA_CARD_STANDALONE, false)
                val internalIds = TransferLiveAlert.internalTransferIds()
                when (action) {
                    ACTION_PAUSE_TRANSFERS -> {
                        if (targetTypes != null) {
                            transferRepository.pauseByTypes(targetTypes, internalIds)
                        } else {
                            transferRepository.pauseAll()
                        }
                        if (standalone && kind != null) {
                            refreshStandaloneCard(context, kind, transferDao)
                        }
                    }
                    ACTION_RESUME_TRANSFERS -> {
                        if (targetTypes != null) {
                            transferRepository.resumeByTypes(targetTypes, internalIds)
                        } else {
                            transferRepository.resumeAll()
                        }
                        if (standalone && kind != null) {
                            refreshStandaloneCard(context, kind, transferDao)
                        }
                        val allowMetered = settingsRepository.preferences.first().allowMeteredTransfers
                        scheduler.kick(allowMetered)
                    }
                    ACTION_CANCEL_TRANSFERS -> {
                        if (targetTypes != null) {
                            transferRepository.cancelByTypes(targetTypes, internalIds)
                        } else {
                            transferRepository.cancelAll()
                        }
                        if (kind != null) {
                            TransferLiveAlert.cancelStandalone(context, kind)
                        } else {
                            TransferLiveAlert.cancelAllStandalone(context)
                        }
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    /**
     * Keeps standalone cards responsive when no worker is observing the database (e.g. a paused
     * card, or the instant between Resume and the worker starting): rebuild the card directly
     * from the current rows so Resume/Pause flips immediately.
     */
    private suspend fun refreshStandaloneCard(
        context: Context,
        kind: TransferCardKind,
        transferDao: TransferDao
    ) {
        val rows = runCatching {
            transferDao.observeActive(1_000).first() + transferDao.observePaused(1_000).first()
        }.getOrNull()
        val spec = rows?.let { TransferLiveAlert.snapshot(context, kind, it, it) }
        if (spec != null) {
            TransferLiveAlert.postStandalone(
                context,
                kind,
                TransferLiveAlert.buildNotification(
                    context,
                    kind,
                    spec,
                    TransferLiveAlert.openIntent(context),
                    standalone = true
                )
            )
        } else {
            TransferLiveAlert.cancelStandalone(context, kind)
        }
    }

    companion object {
        const val ACTION_PAUSE_TRANSFERS = "com.drdisagree.teledrive.flow.ACTION_PAUSE_TRANSFERS"
        const val ACTION_RESUME_TRANSFERS = "com.drdisagree.teledrive.flow.ACTION_RESUME_TRANSFERS"
        const val ACTION_CANCEL_TRANSFERS = "com.drdisagree.teledrive.flow.ACTION_CANCEL_TRANSFERS"
    }
}
