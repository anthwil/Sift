package com.anthwil.sift.data

import kotlinx.serialization.Serializable

@Serializable
data class Breach(
    val name: String,
    val domain: String = "",
    val date: String = "",
    val exposedData: List<String> = emptyList(),
    val records: Long = 0,
    val description: String = "",
)

@Serializable
data class MonitoredEmail(
    val address: String,
    val breaches: List<Breach> = emptyList(),
    val lastChecked: Long = 0,
)

@Serializable
data class AccountEntry(
    val id: String,
    val name: String,
    /** KnownAccounts id ("google", "bank"…) or "" for a custom account. */
    val kind: String = "",
    val has2fa: Boolean = false,
    val uniquePassword: Boolean = false,
)

/**
 * Everything the app knows lives here, on the device only.
 * Passwords are never stored.
 */
@Serializable
data class AppState(
    val emails: List<MonitoredEmail> = emptyList(),
    val completedTasks: Set<String> = emptySet(),
    val accounts: List<AccountEntry> = emptyList(),
    /** broker id -> time the user last marked their opt-out done */
    val brokerDoneAt: Map<String, Long> = emptyMap(),
    val fullName: String = "",
    val city: String = "",
    val stateCode: String = "",
    val lastReportAt: Long = 0,
    /** Cached from Google Play so the background worker can check it offline. */
    val premiumActive: Boolean = false,
    /** Debug builds only: lets you test premium screens without a purchase. */
    val devPremium: Boolean = false,
    val askedNotificationPermission: Boolean = false,
    val onboarded: Boolean = false,
    /** 1.0 normal, 1.15 large, 1.3 extra large. Multiplies the phone's own text size. */
    val textScale: Float = 1f,
    /** User said they turned on Play Store automatic updates. */
    val autoUpdatesOn: Boolean = false,
    /** Where people-search sites should send confirmation links. */
    val contactEmail: String = "",
    /** broker id -> the user's own listing page, found with "This is me". */
    val brokerListing: Map<String, String> = emptyMap(),
)
