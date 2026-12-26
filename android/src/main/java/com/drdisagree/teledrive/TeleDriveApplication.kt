package com.drdisagree.teledrive

import android.app.Application
import android.content.ComponentCallbacks2
import android.os.StrictMode
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import com.drdisagree.teledrive.core.common.AppNotifications
import com.drdisagree.teledrive.core.common.SafeLog
import com.drdisagree.teledrive.core.logging.DebugLogController
import com.drdisagree.teledrive.core.network.NetworkMonitor
import com.drdisagree.teledrive.core.network.NetworkStatus
import com.drdisagree.teledrive.core.proxy.ProxyFailover
import com.drdisagree.teledrive.core.telegram.ForegroundReconnector
import com.drdisagree.teledrive.core.telegram.TelegramClient
import com.drdisagree.teledrive.core.publish.PublishScheduler
import com.drdisagree.teledrive.core.transfer.MaintenanceScheduler
import com.drdisagree.teledrive.core.transfer.MediaStoreWatcher
import com.drdisagree.teledrive.core.transfer.TransferScheduler
import com.drdisagree.teledrive.di.appModules
import com.drdisagree.teledrive.data.repository.FolderOwnershipRepair
import com.drdisagree.teledrive.domain.repository.FileRepository
import com.drdisagree.teledrive.domain.repository.SettingsRepository
import com.drdisagree.teledrive.domain.repository.TransferRepository
import com.drdisagree.teledrive.domain.repository.TrashRepository
import com.drdisagree.teledrive.presentation.transfer.GPhotosCopyHolder
import com.drdisagree.teledrive.presentation.transfer.GPhotosUploadHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import org.koin.android.ext.koin.androidContext
import org.koin.androidx.workmanager.koin.workManagerFactory
import org.koin.core.context.startKoin

class TeleDriveApplication : Application(), SingletonImageLoader.Factory {

    private val imageLoader: ImageLoader by inject()

    private val appNotifications: AppNotifications by inject()

    private val maintenanceScheduler: MaintenanceScheduler by inject()

    private val settingsRepository: SettingsRepository by inject()

    private val transferRepository: TransferRepository by inject()

    private val fileRepository: FileRepository by inject()

    private val folderOwnershipRepair: FolderOwnershipRepair by inject()

    private val trashRepository: TrashRepository by inject()

    private val mediaStoreWatcher: MediaStoreWatcher by inject()

    private val publishScheduler: PublishScheduler by inject()

    private val proxyFailover: ProxyFailover by inject()

    private val debugLogController: DebugLogController by inject()

    private val telegramClient: TelegramClient by inject()

    private val networkMonitor: NetworkMonitor by inject()

    private val transferScheduler: TransferScheduler by inject()

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun newImageLoader(context: PlatformContext): ImageLoader = imageLoader

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            imageLoader.memoryCache?.clear()
            // The G-photos loader has its own memory cache; clear it on the same signal.
            runCatching { com.reiux.lumen.LumenEngine.get(this).trimGPhotosImageCache() }
        }
    }

    override fun onLowMemory() {
        super.onLowMemory()
        imageLoader.memoryCache?.clear()
        runCatching { com.reiux.lumen.LumenEngine.get(this).trimGPhotosImageCache() }
    }

    override fun onCreate() {
        super.onCreate()
        // First thing: a crash here (before LumenEngine/LumenLogger init) must still
        // leave a report file the user can copy/share on the next launch.
        runCatching { com.reiux.lumen.util.CrashLogManager.install(this) }
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .detectCustomSlowCalls()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedSqlLiteObjects()
                    .detectLeakedClosableObjects()
                    .detectActivityLeaks()
                    .penaltyLog()
                    .build()
            )
        }
        com.drdisagree.teledrive.presentation.LauncherIconController.init(this)
        SafeLog.verbose = BuildConfig.DEBUG
        startKoin {
            androidContext(this@TeleDriveApplication)
            workManagerFactory()
            modules(appModules)
        }
        appNotifications.createChannels()
        mediaStoreWatcher.start()
        proxyFailover.start(applicationScope)
        ForegroundReconnector(
            scope = applicationScope,
            connectionState = { telegramClient.connectionState.value },
            reconnect = telegramClient::reconnect
        ).register(this)
        debugLogController.start(applicationScope, alwaysVerbose = BuildConfig.DEBUG)
        // Single universal Debug Logging toggle: TeleDrive -> Settings -> Advanced -> Debug logging
        // drives BOTH TeleDrive's DebugLogRecorder and G-photos' LumenLogger verbosely to disk.
        applicationScope.launch(Dispatchers.IO) {
            runCatching {
                com.reiux.lumen.LumenEngine.get(this@TeleDriveApplication)
                settingsRepository.preferences
                    .map { it.debugLogging }
                    .distinctUntilChanged()
                    .collect { debugEnabled ->
                        com.reiux.lumen.util.LumenLogger.setDevDiagnostics(
                            debugEnabled, this@TeleDriveApplication
                        )
                        com.reiux.lumen.util.LumenLogger.setFileLogging(
                            debugEnabled, this@TeleDriveApplication
                        )
                    }
            }
        }
        applicationScope.launch(Dispatchers.IO) {
            runCatching { com.reiux.lumen.LumenEngine.get(this@TeleDriveApplication) }
        }
        // Smart reconnect: kick pending TeleDrive transfers, G-photos uploads/downloads,
        // and copy engines immediately when internet connectivity returns.
        applicationScope.launch(Dispatchers.IO) {
            var wasOffline = networkMonitor.currentStatus() == NetworkStatus.UNAVAILABLE
            networkMonitor.status.collect { status ->
                val isOnlineNow = status != NetworkStatus.UNAVAILABLE
                if (wasOffline && isOnlineNow) {
                    runCatching {
                        val allowMetered = settingsRepository.preferences.first().allowMeteredTransfers
                        if (allowMetered || status == NetworkStatus.UNMETERED) {
                            transferScheduler.kick(allowMetered)
                        }
                    }
                    runCatching {
                        val lumen = com.reiux.lumen.LumenEngine.get(this@TeleDriveApplication)
                        lumen.uploadRepository.onNetworkRestored()
                        lumen.downloadRepository.onNetworkRestored()
                    }
                    runCatching { GPhotosCopyHolder.current()?.onNetworkRestored() }
                    runCatching { GPhotosUploadHolder.current()?.onNetworkRestored() }
                }
                wasOffline = !isOnlineNow
            }
        }
        // checkOnLaunch() scans the updates directory for stale APKs; keep that off the main
        // thread so it cannot extend cold start.
        applicationScope.launch(Dispatchers.IO) {
            runCatching {
                com.drdisagree.teledrive.update.CloudAppUpdater.get(this@TeleDriveApplication)
                    .checkOnLaunch()
            }
        }
        applicationScope.launch {
            transferRepository.recoverOrphanedTransfers()
            fileRepository.sweepImportOrphans()
            folderOwnershipRepair.runOnce()
            folderOwnershipRepair.refileStrayFiles()
            publishScheduler.kick()
            trashRepository.repairTrashTree()
            val prefs = settingsRepository.preferences.first()
            maintenanceScheduler.scheduleAll(
                backupEnabled = prefs.autoBackupEnabled && prefs.backupIntervalHours > 0,
                backupIntervalHours = prefs.backupIntervalHours,
                wifiOnly = prefs.backupWifiOnly,
                chargingOnly = prefs.backupChargingOnly,
                instantBackup = prefs.instantBackupEnabled,
                updateChecks = false
            )
        }
    }
}
