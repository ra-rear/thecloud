package com.drdisagree.teledrive.core.files

import java.io.File
import java.io.IOException

/** Detects cloud-backed placeholders that exist on disk but cannot be read without downloading. */
object OnlineOnlyFile {

    fun isUnreadable(file: File): Boolean = try {
        file.inputStream().use { it.read() != -1 }
    } catch (_: IOException) {
        true
    }
}
