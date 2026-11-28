package com.anthwil.sift.data

import com.anthwil.sift.net.XonApi

/** Checks an email against breach data and saves the result. Shared by onboarding and the Emails tab. */
object EmailChecker {
    suspend fun check(store: Store, address: String): MonitoredEmail {
        val email = address.trim().lowercase()
        val breaches = XonApi.breachesForEmail(email)
        val updated = MonitoredEmail(email, breaches, System.currentTimeMillis())
        store.update { s ->
            val exists = s.emails.any { it.address == email }
            s.copy(emails = if (exists) s.emails.map { if (it.address == email) updated else it } else listOf(updated) + s.emails)
        }
        return updated
    }
}
