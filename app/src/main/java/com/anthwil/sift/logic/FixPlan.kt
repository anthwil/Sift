package com.anthwil.sift.logic

import com.anthwil.sift.data.AppState
import com.anthwil.sift.data.MonitoredEmail

data class FixTask(
    val id: String,
    val title: String,
    val detail: String,
    val weight: Int,
    /** Lower = more urgent. Drives the "This week" list. */
    val priority: Int,
    /** https:// opens the browser; app:// opens a screen in Sift (see StepCard). */
    val link: String? = null,
    /** Text on the action button. */
    val linkLabel: String = "Do it",
)

/**
 * Turns breach results into a personal action plan. Each type of exposed data
 * maps to concrete steps. Written once, works for every user, costs nothing.
 */
object FixPlan {
    const val THIS_WEEK_COUNT = 5

    private val freezes = listOf(
        FixTask("freeze-equifax", "Freeze your credit at Equifax",
            "A freeze stops anyone from opening credit in your name. It's free and doesn't affect your score. You can lift it any time you apply for credit.",
            4, 2, "https://www.equifax.com/personal/credit-report-services/credit-freeze/", "Freeze at Equifax"),
        FixTask("freeze-experian", "Freeze your credit at Experian",
            "Same as Equifax: free, no score impact, and you can lift it when needed.",
            4, 2, "https://www.experian.com/freeze/center.html", "Freeze at Experian"),
        FixTask("freeze-transunion", "Freeze your credit at TransUnion",
            "The third bureau. All three need a freeze to fully protect you.",
            4, 2, "https://www.transunion.com/credit-freeze", "Freeze at TransUnion"),
    )

    private val carrierPin = FixTask("carrier-pin", "Set a port-out PIN with your carrier",
        "Your phone number was exposed. A carrier PIN blocks \"SIM swap\" scams, where someone moves your number to their phone to steal your 2FA codes. Most carriers call it \"Number Lock\" or \"SIM protection\".",
        4, 1, "app://carrier", "Show me how")

    private val brokers = FixTask("brokers", "Remove yourself from people-search sites",
        "Your home address was exposed. People-search sites combine leaks like this into public profiles. Sift walks you through finding and removing your listings.",
        3, 2, "app://brokers", "Start removing")

    private val ipPin = FixTask("irs-ip-pin", "Get an IRS Identity Protection PIN",
        "Sensitive ID data was exposed. An IP PIN stops anyone else from filing a tax return in your name.",
        3, 2, "https://www.irs.gov/identity-theft-fraud-scams/get-an-identity-protection-pin", "Get my IP PIN")

    private val baseline = listOf(
        FixTask("2fa-email", "Turn on two-factor login for your email",
            "Your email is the master key: it can reset every other password. Use an authenticator app or passkey rather than text messages if you can.",
            5, 1),
        FixTask("password-manager", "Start using a password manager",
            "Unique passwords for every site mean one breach can't unlock the rest. Google Password Manager is built into Android and free.",
            3, 3, "https://passwords.google.com", "Open Password Manager"),
    )

    /** Links straight to the 2-step setup page for the user's email provider. */
    fun twoFactorFor(address: String?): FixTask {
        val base = baseline.first { it.id == "2fa-email" }
        val domain = address?.substringAfter('@')?.lowercase() ?: return base.copy(link = GENERIC_2FA, linkLabel = "Show me how")
        val (name, url) = when {
            domain in setOf("gmail.com", "googlemail.com") -> "Gmail" to "https://myaccount.google.com/signinoptions/two-step-verification"
            domain.startsWith("yahoo.") || domain in setOf("ymail.com", "rocketmail.com") -> "Yahoo" to "https://login.yahoo.com/myaccount/security/"
            domain.startsWith("outlook.") || domain.startsWith("hotmail.") || domain.startsWith("live.") || domain == "msn.com" ->
                "Outlook" to "https://account.microsoft.com/security"
            domain in setOf("icloud.com", "me.com", "mac.com") -> "iCloud" to "https://support.apple.com/en-us/102660"
            domain == "aol.com" -> "AOL" to "https://login.aol.com/myaccount/security/"
            domain.startsWith("proton") || domain == "pm.me" -> "Proton" to "https://account.proton.me/u/0/mail/account-password"
            else -> return base.copy(link = GENERIC_2FA, linkLabel = "Show me how")
        }
        return base.copy(title = "Turn on 2-step login for $name", link = url, linkLabel = "Set up on $name")
    }

    private const val GENERIC_2FA = "https://2fa.directory/"
    private const val PHISHING_QUIZ = "https://phishingquiz.withgoogle.com/"

    /** Tasks triggered by one email's breaches (no general baseline tasks). */
    fun tasksFor(email: MonitoredEmail): List<FixTask> {
        val out = LinkedHashMap<String, FixTask>()
        fun add(t: FixTask) { out.putIfAbsent(t.id, t) }

        for (b in email.breaches) {
            val classes = b.exposedData.map { it.lowercase() }
            fun has(vararg keys: String) = classes.any { c -> keys.any { c.contains(it) } }
            // Combo lists and scraped dumps have no real website behind them.
            val isSite = b.domain.isNotBlank()
            val site = if (isSite) "https://${b.domain}" else null
            val year = b.date.take(4).toIntOrNull()

            if (has("password")) {
                if (isSite) add(FixTask("pw:${b.name}", "Change your ${b.name} password",
                    "Your ${b.name} password (${email.address}) was leaked. Change it, and change it anywhere else you used the same one.",
                    5, 1, site, "Go to ${b.name}"))
                else add(FixTask("pw-old:${email.address}", "Retire your old passwords",
                    "A password linked to ${email.address} showed up in a leaked password list" +
                        (if (year != null) " from around $year" else "") +
                        ". Change any password you've used since then, starting with your email and bank.",
                    5, 1, "https://passwords.google.com/checkup", "Run Password Checkup"))
            }
            if (has("security question")) add(FixTask("secq:${b.name}", "Change your ${b.name} security answers",
                "Security questions and answers were exposed. Update them, and avoid real answers (use random ones saved in a password manager).",
                3, 2, site ?: "https://passwords.google.com", if (isSite) "Go to ${b.name}" else "Open Password Manager"))
            if (has("phone")) add(carrierPin)
            if (has("physical address", "home address", "geographic")) add(brokers)
            if (has("date of birth", "social security", "ssn", "government", "passport", "driver")) {
                freezes.forEach { add(it.copy(priority = 1)) }
                add(ipPin)
            }
            if (has("credit card", "bank", "payment", "card")) add(FixTask("card:${b.name}", "Check your statements for ${b.name}",
                "Payment details were exposed. Look for charges you don't recognize, and ask your bank for a new card if the one you used is still active.",
                4, 1, "https://www.identitytheft.gov/", "What to do if misused"))
            if (has("email")) {
                if (isSite) add(FixTask("phish:${b.name}", "Watch for fake ${b.name} emails",
                    "Scammers use leaked lists to send convincing messages. If you get an unexpected email about ${b.name}, don't click its links: go to the site yourself.",
                    1, 4, PHISHING_QUIZ, "Practice spotting fakes"))
                else add(FixTask("phish-lists:${email.address}", "Expect more spam and phishing",
                    "${email.address} is on lists that spammers trade. Be extra careful with links in unexpected emails, and turn on your email's spam filter.",
                    1, 4, PHISHING_QUIZ, "Practice spotting fakes"))
            }
        }
        return out.values.sortedBy { it.priority }
    }

    /** Top steps to suggest right under an email's result. */
    fun suggestedFor(email: MonitoredEmail, done: Set<String>, max: Int = 3): List<FixTask> =
        (tasksFor(email) + twoFactorFor(email.address))
            .distinctBy { it.id }
            .filter { it.id !in done }
            .sortedBy { it.priority }
            .take(max)

    fun build(state: AppState): List<FixTask> {
        val out = LinkedHashMap<String, FixTask>()
        fun add(t: FixTask) { out.putIfAbsent(t.id, t) }
        state.emails.forEach { e -> tasksFor(e).forEach { add(it) } }
        add(twoFactorFor(state.emails.firstOrNull()?.address))
        baseline.forEach { add(it) }
        freezes.forEach { add(it) }
        return out.values.sortedBy { it.priority }
    }
}
