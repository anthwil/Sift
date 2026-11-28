package com.anthwil.sift

/** One place to decide what's free and what's paid. */
object Features {
    /** Free users can check this many emails, and only see the breach count. */
    const val FREE_EMAIL_LIMIT = 1

    // Free "hooks" that show value before the paywall. Flip to true to make them paid.
    const val DEVICE_CHECK_PREMIUM = false
    const val SERVICE_CHECK_PREMIUM = false

    // Paid features
    const val PASSWORD_CHECK_PREMIUM = true
    const val BROKERS_PREMIUM = true
    const val ACCOUNTS_PREMIUM = true

    /** Data brokers relist people, so nudge a re-check this often. */
    const val BROKER_RECHECK_DAYS = 90
}
