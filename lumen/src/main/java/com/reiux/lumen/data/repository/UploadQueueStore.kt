package com.reiux.lumen.data.repository

import com.reiux.lumen.data.model.AlbumTargetMode
import com.reiux.lumen.data.model.UploadItem
import com.reiux.lumen.data.model.UploadStatus
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Atomic JSON store for [UploadRepository]'s persistent upload queue, including Scotty
 * resumable upload checkpoints (`resumeUploadToken` + `resumeOffset`).
 */
internal class UploadQueueStore(private val file: File) {

    fun load(): List<UploadItem> {
        if (!file.isFile) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.let { add(itemFromJson(it)) }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveAtomic(items: List<UploadItem>) {
        if (items.isEmpty()) {
            clear()
            return
        }
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(queueToJson(items).toString())
            if (!tmp.renameTo(file)) {
                file.delete()
                tmp.renameTo(file)
            }
        }
    }

    fun clear() {
        runCatching { if (file.exists()) file.delete() }
    }

    fun exists(): Boolean = file.exists()

    companion object {
        fun queueToJson(queue: List<UploadItem>): JSONArray =
            JSONArray().apply { queue.forEach { put(itemToJson(it)) } }

        fun itemToJson(item: UploadItem): JSONObject = JSONObject().apply {
            put("id", item.id)
            put("filePath", item.filePath)
            put("fileName", item.fileName)
            put("fileSize", item.fileSize)
            put("status", item.status.name)
            put("bytesUploaded", item.bytesUploaded)
            put("error", item.error ?: JSONObject.NULL)
            put("mediaKey", item.mediaKey ?: JSONObject.NULL)
            put("targetAlbumMode", item.targetAlbumMode.name)
            put("customAlbumName", item.customAlbumName ?: JSONObject.NULL)
            put("customAlbumNickname", item.customAlbumNickname ?: JSONObject.NULL)
            put("accountEmail", item.accountEmail ?: JSONObject.NULL)
            put("originalFilePath", item.originalFilePath ?: JSONObject.NULL)
            put("storageSaver", item.storageSaver)
            put("useQuota", item.useQuota)
            put("allowDeleteAfterBackup", item.allowDeleteAfterBackup)
            put("isManualTrigger", item.isManualTrigger)
            put("resumeUploadToken", item.resumeUploadToken ?: JSONObject.NULL)
            put("resumeOffset", item.resumeOffset)
        }

        fun itemFromJson(json: JSONObject): UploadItem = UploadItem(
            id = json.getString("id"),
            filePath = json.getString("filePath"),
            fileName = json.optString("fileName"),
            fileSize = json.optLong("fileSize"),
            status = runCatching { UploadStatus.valueOf(json.optString("status")) }
                .getOrDefault(UploadStatus.QUEUED),
            bytesUploaded = json.optLong("bytesUploaded"),
            error = json.optStringOrNull("error"),
            mediaKey = json.optStringOrNull("mediaKey"),
            targetAlbumMode = runCatching {
                AlbumTargetMode.valueOf(json.optString("targetAlbumMode"))
            }.getOrDefault(AlbumTargetMode.NONE),
            customAlbumName = json.optStringOrNull("customAlbumName"),
            customAlbumNickname = json.optStringOrNull("customAlbumNickname"),
            accountEmail = json.optStringOrNull("accountEmail"),
            originalFilePath = json.optStringOrNull("originalFilePath"),
            storageSaver = json.optBoolean("storageSaver"),
            useQuota = json.optBoolean("useQuota"),
            allowDeleteAfterBackup = json.optBoolean("allowDeleteAfterBackup"),
            isManualTrigger = json.optBoolean("isManualTrigger"),
            resumeUploadToken = json.optStringOrNull("resumeUploadToken"),
            resumeOffset = json.optLong("resumeOffset", 0L).coerceAtLeast(0L)
        )

        private fun JSONObject.optStringOrNull(key: String): String? =
            if (isNull(key)) null else optString(key).takeIf { it.isNotEmpty() }
    }
}
