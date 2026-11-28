package com.anthwil.sift.logic

import com.anthwil.sift.data.AppState
import com.anthwil.sift.data.MonitoredEmail

data class FixTask(
    val id: String,
    val title: String,
    /** One plain-language sentence: why this matters. */
    val detail: String,
    val weight: Int,
    /** Lower = more urgent. */
    val priority: Int,
    /** https:// opens the browser; app:// opens a screen in Sift (see StepCard). */
    val link: String? = null,
    /** Text on the main button. */
    val linkLabel: String = "Start",
    /** Rough time, shown as "About N minutes". 0 = don't show. */
    val minutes: Int = 0,
    /** Simple numbered instructions behind "Show me how". */
    val howTo: List<String> = emptyList(),
    /** Good habit for everyone, not tied to a leak. Shown in its own Plan section. */
    val habit: Boolean = false,
)

/**
 * Turns breach results into a personal action plan, written for people who
 * aren't comfortable with tech: plain words, one reason, a time estimate, and
 * simple steps for each task.
 */
object FixPlan {
    const val THIS_WEEK_COUNT = 5

    private fun freeze(id: String, bureau: String, url: String) = FixTask(
        "freeze-$id", "Lock your credit at $bureau",
        "This stops anyone from opening a loan or credit card in your name. It's free. You'll just need to unlock it before you apply for credit yourself.",
        4, 5, url, "Open $bureau", 5,
        listOf(
            "Tap the button to open $bureau's website.",
            "Create a free account (you'll need your Social Security number to prove it's you).",
            "Choose \"Freeze\" or \"Lock\" your credit.",
            "Write down any PIN they give you and keep it somewhere safe.",
        ),
        habit = true,
    )

    private val freezes = listOf(
        freeze("equifax", "Equifax", "https://www.equifax.com/personal/credit-report-services/credit-freeze/"),
        freeze("experian", "Experian", "https://www.experian.com/freeze/center.html"),
        freeze("transunion", "TransUnion", "https://www.transunion.com/credit-freeze"),
    )

    private val carrierPin = FixTask(
        "carrier-pin", "Add a PIN to your phone number",
        "Your phone number was leaked. A PIN stops scammers from moving your number to their phone.",
        4, 1, "app://carrier", "Show steps for my carrier", 5,
        listOf(
            "Tap the button to see instructions for your phone company.",
            "Or simply call your phone company and say: \"I'd like to add a port-out PIN to my account.\"",
            "Pick a PIN you'll remember, and don't share it with anyone who calls you.",
        ),
    )

    private val brokers = FixTask(
        "brokers", "Take your address off people-search websites",
        "Your home address was leaked. Some websites show it to anyone who searches your name. Removing it is free.",
        3, 2, "app://brokers", "Start removing", 15,
        listOf(
            "Tap the button. Sift lists each website for you.",
            "For each one, tap \"Find my listing\", then follow the short steps.",
            "Tap \"I've removed myself\" when you're done so Sift can remind you later.",
        ),
    )

    private val ipPin = FixTask(
        "irs-ip-pin", "Get a free tax PIN from the IRS",
        "Your ID numbers were leaked. This PIN stops anyone from filing taxes in your name.",
        3, 2, "https://www.irs.gov/identity-theft-fraud-scams/get-an-identity-protection-pin", "Open IRS website", 10,
        listOf(
            "Tap the button to open the IRS page.",
            "Choose \"Get an IP PIN\" and sign in or create an account.",
            "You'll get a new 6-digit PIN each year to use when you file taxes.",
        ),
    )

    private val baseline = listOf(
        FixTask(
            "2fa-email", "Add a second lock to your email",
            "Your email can reset all your other passwords. A second lock means someone would need your phone, not just your password.",
            5, 1, null, "Show me how", 5,
        ),
        FixTask(
            "password-manager", "Let your phone remember your passwords",
            "Your phone can make a strong password for every account and fill it in for you, so you don't have to remember them.",
            3, 5, "https://passwords.google.com", "Open my saved passwords", 5,
            listOf(
                "Tap the button to see the passwords your phone already saves.",
                "Next time a website asks you to make a password, tap \"Use suggested password\".",
                "Your phone fills it in for you next time.",
            ),
            habit = true,
        ),
        FixTask(
            "auto-updates", "Let your apps update themselves",
            "Updates fix safety holes. Turning on automatic updates means you never have to remember.",
            3, 5, "app://check-phone", "Check my phone", 2,
            listOf(
                "Tap the button. Sift opens your phone check.",
                "Scroll to \"Your apps\" and follow \"Turn on automatic updates\".",
            ),
            habit = true,
        ),
        FixTask(
            "spot-fakes", "Learn to spot fake messages",
            "Most scams start with a text or email that looks real. Real companies never ask for your password or a code.",
            2, 5, PHISHING_QUIZ, "Take a 2-minute quiz", 2,
            listOf(
                "Tap the button to open Google's short quiz.",
                "It shows you real-looking emails and helps you spot the fakes.",
                "Remember: when in doubt, open the app or website yourself instead of tapping a link.",
            ),
            habit = true,
        ),
    )

    /** Second lock (2-step login) for the user's email provider, with a direct link when we know it. */
    fun twoFactorFor(address: String?): FixTask {
        val base = baseline.first { it.id == "2fa-email" }
        val domain = address?.substringAfter('@')?.lowercase()
        val (name, url) = when {
            domain == null -> null to GENERIC_2FA
            domain in setOf("gmail.com", "googlemail.com") -> "Gmail" to "https://myaccount.google.com/signinoptions/two-step-verification"
            domain.startsWith("yahoo.") || domain in setOf("ymail.com", "rocketmail.com") -> "Yahoo" to "https://login.yahoo.com/myaccount/security/"
            domain.startsWith("outlook.") || domain.startsWith("hotmail.") || domain.startsWith("live.") || domain == "msn.com" ->
                "Outlook" to "https://account.microsoft.com/security"
            domain in setOf("icloud.com", "me.com", "mac.com") -> "iCloud" to "https://support.apple.com/en-us/102660"
            domain == "aol.com" -> "AOL" to "https://login.aol.com/myaccount/security/"
            domain.startsWith("proton") || domain == "pm.me" -> "Proton" to "https://account.proton.me/u/0/mail/account-password"
            else -> null to GENERIC_2FA
        }
        val who = name ?: "your email"
        return base.copy(
            title = if (name != null) "Add a second lock to your $name email" else base.title,
            link = url,
            linkLabel = if (name != null) "Open $name settings" else "Show me how",
            howTo = listOfNotNull(
                if (name != null) "Tap the button to open $who security settings." else "Tap the button and search for your email provider.",
                "Sign in if it asks you to.",
                "Look for \"2-Step Verification\" or \"Two-step verification\" and turn it on.",
                "Follow the prompts. From now on, signing in on a new device will send a code to your phone.",
            ),
        )
    }

    private const val GENERIC_2FA = "https://2fa.directory/"
    private const val PHISHING_QUIZ = "https://phishingquiz.withgoogle.com/"

    /** Tasks triggered by one email's breaches (no general baseline tasks). */
    fun tasksFor(email: MonitoredEmail): List<FixTask> {
        val out = LinkedHashMap<String, FixTask>()
        fun add(t: FixTask) { mergeInto(out, t) }

        for (b in email.breaches) {
            val classes = b.exposedData.map { it.lowercase() }
            fun has(vararg keys: String) = classes.any { c -> keys.any { c.contains(it) } }
            // Combo lists and scraped dumps have no real website behind them.
            val isSite = b.domain.isNotBlank()
            val site = if (isSite) "https://${b.domain}" else null
            val year = b.date.take(4).toIntOrNull()

            if (has("password")) {
                if (isSite) add(FixTask(
                    "pw:${b.name}", "Change your ${b.name} password",
                    "Your old ${b.name} password was leaked, so someone could try it to get in.",
                    5, 1, site, "Open ${b.name}", 3,
                    listOf(
                        "Tap the button to open ${b.name}.",
                        "Sign in, then look for Settings or Account.",
                        "Choose \"Change password\" and pick a new one you don't use anywhere else.",
                        "Don't use ${b.name} anymore? You can delete the account instead.",
                    ),
                ))
                else add(FixTask(
                    "pw-old:${email.address}", "Change your old passwords",
                    "An old password of yours" + (if (year != null) " (from around $year)" else "") +
                        " is on a list that scammers share. If you still use it anywhere, it's time to change it.",
                    5, 1, "https://passwords.google.com/checkup", "Check my passwords", 10,
                    listOf(
                        "Tap the button. Google checks the passwords your phone has saved.",
                        "It shows any that were leaked or used more than once.",
                        "Tap each one and choose \"Change password\".",
                        "Start with your email and your bank.",
                    ),
                ))
            }
            if (has("security question")) add(FixTask(
                "secq:${b.name}", "Change your security questions",
                "The answers to questions like \"your first pet's name\" were leaked from ${b.name}.",
                3, 2, site ?: "https://passwords.google.com", if (isSite) "Open ${b.name}" else "Open my saved passwords", 5,
                listOf(
                    "Sign in and find the security questions in your account settings.",
                    "Pick new answers. They don't have to be true, just something you'll remember.",
                ),
            ))
            if (has("phone")) add(carrierPin)
            if (has("physical address", "home address", "geographic")) add(brokers)
            if (has("social security", "ssn", "government", "passport", "driver")) {
                // ID numbers can open credit in your name: freezing comes first.
                freezes.forEach { add(it.copy(priority = 0, habit = false)) }
                add(ipPin)
            } else if (has("birth")) {
                // A birthday alone is a smaller risk: recommended, after the quick wins.
                freezes.forEach { add(it.copy(priority = 3, habit = false)) }
            }
            if (has("credit card", "bank", "payment", "card")) add(FixTask(
                "card:${b.name}", "Look over your bank statements",
                "Card or bank details were leaked from ${b.name}. Check for any charges you didn't make.",
                4, 1, "https://www.identitytheft.gov/", "What to do if something's wrong", 5,
                listOf(
                    "Open your bank's app or a recent statement.",
                    "Look for any charges you don't recognize.",
                    "If you see one, call the number on the back of your card and ask for a new card.",
                ),
            ))
            if (has("email")) {
                if (isSite) add(FixTask(
                    "phish:${b.name}", "Watch out for fake ${b.name} emails",
                    "Scammers may send emails pretending to be ${b.name} to trick you into clicking a link.",
                    1, 4, PHISHING_QUIZ, "Practice spotting fakes", 2,
                    listOf(
                        "Don't click links in emails you weren't expecting.",
                        "If an email seems real, open the app or website yourself instead of using the link.",
                    ),
                ))
                else add(FixTask(
                    "phish-lists:${email.address}", "Be careful with unexpected emails",
                    "Your email is on lists that scammers share, so you may get more fake emails.",
                    1, 4, PHISHING_QUIZ, "Practice spotting fakes", 2,
                    listOf(
                        "Don't click links or open attachments in emails you weren't expecting.",
                        "Real companies won't ask for your password by email.",
                        "When unsure, open the company's app or website yourself.",
                    ),
                ))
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

    /** Same task from two places: keep the most urgent version. */
    private fun mergeInto(out: LinkedHashMap<String, FixTask>, t: FixTask) {
        val existing = out[t.id]
        if (existing == null || t.priority < existing.priority) out[t.id] = t
    }

    fun build(state: AppState): List<FixTask> {
        val out = LinkedHashMap<String, FixTask>()
        fun add(t: FixTask) { mergeInto(out, t) }
        state.emails.forEach { e -> tasksFor(e).forEach { add(it) } }
        add(twoFactorFor(state.emails.firstOrNull()?.address))
        baseline.forEach { add(it) }
        freezes.forEach { add(it) }
        return out.values.sortedBy { it.priority }
    }
}
