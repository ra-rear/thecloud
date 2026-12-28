package com.reiux.lumen.notification

import java.util.concurrent.ConcurrentHashMap

/**
 * Marks queue work that belongs to a copy run. Copy runs publish their own single live card, so
 * the underlying upload/download queues hide those rows instead of stacking extra cards on top.
 */
object InternalWorkRegistry {
    private val hiddenUploadItemIds = ConcurrentHashMap.newKeySet<String>()

    fun hideUploadItem(id: String) {
        hiddenUploadItemIds.add(id)
    }

    fun isUploadItemHidden(id: String): Boolean = id in hiddenUploadItemIds

    fun clearUploadItems() {
        hiddenUploadItemIds.clear()
    }
}
