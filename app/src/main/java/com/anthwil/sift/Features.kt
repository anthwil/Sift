package com.anthwil.sift

/** One place to decide what's free and what's paid. */
object Features {
    /** Must match the free-trial offer set up in Play Console (Google's minimum is 3 days). */
    const val TRIAL_DAYS = 3

    /** Free users can check this many emails. They see the result, but fix steps need Premium. */
    const val FREE_EMAIL_LIMIT = 1

    // Only the email breach check is free. Flip any of these to false to make it free.
    const val DEVICE_CHECK_PREMIUM = true
    const val SERVICE_CHECK_PREMIUM = true

    // Paid features
    const val PASSWORD_CHECK_PREMIUM = true
    const val BROKERS_PREMIUM = true
    const val ACCOUNTS_PREMIUM = true

    /** Data brokers relist people, so nudge a re-check this often. */
    const val BROKER_RECHECK_DAYS = 90
}
