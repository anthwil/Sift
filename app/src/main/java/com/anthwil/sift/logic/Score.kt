package com.anthwil.sift.logic

import com.anthwil.sift.Features
import com.anthwil.sift.data.AppState

object Score {
    private const val DAY_MS = 24L * 60 * 60 * 1000

    fun brokerDue(state: AppState, brokerId: String, now: Long = System.currentTimeMillis()): Boolean {
        val at = state.brokerDoneAt[brokerId] ?: return true
        return now - at > Features.BROKER_RECHECK_DAYS * DAY_MS
    }

    data class Parts(
        val phoneOk: Int, val phoneTotal: Int,
        val stepsDone: Int, val stepsTotal: Int,
        val accountPoints: Int, val accountTotal: Int,
        val score: Int,
    )

    /** 0-100 plus the pieces behind it. Goes up as the user finishes steps and fixes phone settings. */
    fun parts(state: AppState, device: List<DeviceResult>): Parts {
        val tasks = FixPlan.build(state)
        val taskTotal = tasks.sumOf { it.weight }
        val taskEarned = tasks.filter { it.id in state.completedTasks }.sumOf { it.weight }
        val phoneOk = device.count { it.ok }
        val accTotal = state.accounts.size * 2
        val accPts = state.accounts.sumOf { (if (it.has2fa) 1 else 0) + (if (it.uniquePassword) 1 else 0) }

        val total = taskTotal + device.size * 3 + accTotal
        val earned = taskEarned + phoneOk * 3 + accPts
        return Parts(
            phoneOk, device.size,
            tasks.count { it.id in state.completedTasks }, tasks.size,
            accPts, accTotal,
            if (total == 0) 100 else 100 * earned / total,
        )
    }

    fun compute(state: AppState, device: List<DeviceResult>): Int = parts(state, device).score
}
