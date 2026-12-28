package com.drdisagree.teledrive.core.transfer

interface TransferScheduler {

    fun kick(allowMetered: Boolean)

    fun rekick(allowMetered: Boolean)

    /**
     * Schedules work without expediting it. Copy runs already hold their own foreground
     * service/card, so their hidden queue work must not make WorkManager post an extra
     * "preparing" foreground card on older Android versions.
     */
    fun kickDeferred(allowMetered: Boolean) = kick(allowMetered)
}
