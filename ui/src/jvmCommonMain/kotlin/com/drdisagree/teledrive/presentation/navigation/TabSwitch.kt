package com.drdisagree.teledrive.presentation.navigation

import com.drdisagree.teledrive.presentation.gallery.GalleryTab

class TabSwitch {

    internal var forward: Boolean? = null
        private set

    internal var pendingGalleryTab: GalleryTab? = null
        private set

    fun begin(from: Int, to: Int) {
        forward = to > from
    }

    fun requestGalleryTab(tab: GalleryTab) {
        pendingGalleryTab = tab
    }

    internal fun consumeGalleryTab(): GalleryTab? {
        val tab = pendingGalleryTab
        pendingGalleryTab = null
        return tab
    }

    internal fun end() {
        forward = null
    }
}
