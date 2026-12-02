package net.mercadosocial.moneda.features.appupdate.domain

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/** Answers [check] with [result] (after [gate], when set) and records every call. */
class FakeAppUpdateChecker(var result: StoreUpdate? = null) : AppUpdateChecker {
    var checkCalls = 0
    /** When set, [check] suspends until it is completed (to cancel a check in flight). */
    var gate: CompletableDeferred<Unit>? = null
    val status = MutableStateFlow(DownloadStatus.None)
    val started = mutableListOf<StoreUpdate>()
    var completeCalls = 0
    var resumedCalls = 0

    override suspend fun check(): StoreUpdate? {
        checkCalls++
        gate?.await()
        return result
    }

    override val downloadStatus = status

    override fun startUpdate(update: StoreUpdate) {
        started += update
    }

    override fun completeUpdate() {
        completeCalls++
    }

    override fun onResumed() {
        resumedCalls++
    }
}
