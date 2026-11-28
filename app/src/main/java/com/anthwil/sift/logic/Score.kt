package com.anthwil.sift.logic

import com.anthwil.sift.Features
import com.anthwil.sift.data.AppState

object Score {
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun brokerDue(state: AppState, brokerId: String, now: Long = System.currentTimeMillis()): Boolean {
        val at = state.brokerDoneAt[brokerId] ?: return true
        return now - at > Features.BROKER_RECHECK_DAYS * DAY_MS
    }

    /** 0-100. Goes up as the user finishes tasks and fixes phone settings. */
    fun compute(state: AppState, device: List<DeviceResult>): Int {
        var total = 0
        var earned = 0

        FixPlan.build(state).forEach {
            total += it.weight
            if (it.id in state.completedTasks) earned += it.weight
        }
        device.forEach {
            total += 3
            if (it.ok) earned += 3
        }
        state.accounts.forEach {
            total += 2
            if (it.has2fa) earned += 1
            if (it.uniquePassword) earned += 1
        }
        return if (total == 0) 100 else (100 * earned / total)
    }
}
