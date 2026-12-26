package com.reiux.lumen.data.repository

import com.reiux.lumen.data.model.AlbumTargetMode
import com.reiux.lumen.data.model.UploadItem
import com.reiux.lumen.data.model.UploadStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UploadQueueStoreTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `saveAtomic and load preserve all fields including resumable checkpoints`() {
        val store = UploadQueueStore(tempFolder.newFile("upload_queue.json"))
        val original = listOf(
            UploadItem(
                id = "item-1",
                filePath = "/cache/staged.mp4",
                fileName = "vacation.mp4",
                fileSize = 512L * 1024 * 1024,
                status = UploadStatus.UPLOADING,
                bytesUploaded = 128L * 1024 * 1024,
                targetAlbumMode = AlbumTargetMode.CUSTOM_NAME,
                customAlbumName = "album_key_123",
                customAlbumNickname = "Summer",
                accountEmail = "user@example.com",
                originalFilePath = "/DCIM/Camera/vacation.mp4",
                storageSaver = true,
                useQuota = false,
                allowDeleteAfterBackup = true,
                isManualTrigger = true,
                resumeUploadToken = "scotty_token_abc",
                resumeOffset = 128L * 1024 * 1024
            )
        )

        store.saveAtomic(original)
        assertTrue(store.exists())

        val restored = store.load()
        assertEquals(1, restored.size)
        assertEquals(original.first(), restored.first())
    }

    @Test
    fun `saving empty list deletes backing file`() {
        val store = UploadQueueStore(tempFolder.newFile("upload_queue.json"))
        store.saveAtomic(
            listOf(
                UploadItem(
                    id = "item-2",
                    filePath = "/tmp/a.jpg",
                    fileName = "a.jpg",
                    fileSize = 1024L
                )
            )
        )
        assertTrue(store.exists())

        store.saveAtomic(emptyList())
        assertFalse(store.exists())
        assertTrue(store.load().isEmpty())
    }

    @Test
    fun `corrupted json safely returns empty list`() {
        val file = tempFolder.newFile("upload_queue.json")
        file.writeText("{not valid json")
        val store = UploadQueueStore(file)
        assertTrue(store.load().isEmpty())
    }
}
