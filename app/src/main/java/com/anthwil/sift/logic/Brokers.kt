package com.anthwil.sift.logic

import java.net.URLEncoder

data class Broker(
    val id: String,
    val name: String,
    val optOutUrl: String,
    /** e.g. "~5 min · email confirm" */
    val effort: String,
    val steps: List<String>,
    /** True if the opt-out form asks for the web address of your listing. */
    val needsListing: Boolean = false,
    /** Address that accepts removal requests by email, if the site documents one. */
    val optOutEmail: String? = null,
    val searchUrl: (name: String, city: String, state: String) -> String,
)

/**
 * People-search sites. The user searches for themselves in their own browser,
 * so nothing passes through Sift.
 * Opt-out pages and steps checked against current guides, November 2026.
 * These sites change often: re-check every few months.
 */
object Brokers {
    private fun enc(s: String) = URLEncoder.encode(s.trim(), "UTF-8")
    private fun dash(s: String) = s.trim().split(Regex("\\s+")).joinToString("-")

    val all = listOf(
        Broker(
            "spokeo", "Spokeo", "https://www.spokeo.com/optout", "~5 min · email confirm",
            listOf(
                "Tap Find my listing and open the profile that's you.",
                "Copy the profile's web address (it looks like spokeo.com/Your-Name/State/…).",
                "Open the opt-out form, paste the address, add your email, and tap Opt Out.",
                "Click the confirmation link Spokeo emails you.",
            ),
            needsListing = true,
        ) { n, _, s -> "https://www.spokeo.com/${dash(n)}/${stateName(s)}" },
        Broker(
            "whitepages", "Whitepages", "https://www.whitepages.com/suppression-requests", "~10 min · phone call",
            listOf(
                "Tap Find my listing and open the profile that's you.",
                "Copy the profile's web address.",
                "Open the opt-out form, paste it, tap Next, then Remove Me and pick any reason.",
                "Enter your phone number. Whitepages calls you with a code to confirm.",
            ),
            needsListing = true,
            optOutEmail = "privacyrequest@whitepages.com",
        ) { n, c, s -> "https://www.whitepages.com/name/${dash(n)}/${dash(c)}-${s.trim().uppercase()}" },
        Broker(
            "truepeoplesearch", "TruePeopleSearch", "https://www.truepeoplesearch.com/removal", "~5 min · email confirm",
            listOf(
                "Open the opt-out form and enter your name and email.",
                "Click the link in the email they send you.",
                "Find your record in the form that opens and submit it.",
            ),
        ) { n, c, s -> "https://www.truepeoplesearch.com/results?name=${enc(n)}&citystatezip=${enc("$c, $s")}" },
        Broker(
            "fastpeoplesearch", "FastPeopleSearch", "https://www.fastpeoplesearch.com/optout", "~5 min · email confirm",
            listOf(
                "Open the opt-out form and enter your name and email.",
                "Fill in the second form with your city and state, then submit.",
                "Click the link in the confirmation email.",
            ),
        ) { n, c, s -> "https://www.fastpeoplesearch.com/name/${dash(n).lowercase()}_${dash(c).lowercase()}-${s.trim().lowercase()}" },
        Broker(
            "beenverified", "BeenVerified", "https://www.beenverified.com/app/optout/search", "~10 min · email confirm",
            listOf(
                "Open the opt-out page, enter your name and state, and tap Search.",
                "Find your record and tap Proceed to Opt Out.",
                "Enter your email and tap Send Verification Email.",
                "Click Verify Opt-Out in the email. If the page doesn't load, use \"Do Not Sell My Info\" at the bottom of beenverified.com.",
            ),
            optOutEmail = "ccpa@beenverified.com",
        ) { _, _, _ -> "https://www.beenverified.com/app/optout/search" },
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }

    fun emailSubject(b: Broker) = "Request to remove my personal information"

    fun emailBody(b: Broker, name: String, city: String, state: String, listing: String?): String = buildString {
        appendLine("Hello ${b.name} privacy team,")
        appendLine()
        appendLine("Please remove my personal information from ${b.name} and its people-search results, and do not sell or share it.")
        appendLine()
        appendLine("Name: $name")
        appendLine("Location: $city, $state")
        if (!listing.isNullOrBlank()) appendLine("My listing: $listing")
        appendLine()
        appendLine("Please confirm when this has been done.")
        appendLine()
        appendLine("Thank you,")
        append(name)
    }

    private val states = mapOf(
        "AL" to "Alabama", "AK" to "Alaska", "AZ" to "Arizona", "AR" to "Arkansas", "CA" to "California",
        "CO" to "Colorado", "CT" to "Connecticut", "DE" to "Delaware", "DC" to "District-of-Columbia",
        "FL" to "Florida", "GA" to "Georgia", "HI" to "Hawaii", "ID" to "Idaho", "IL" to "Illinois",
        "IN" to "Indiana", "IA" to "Iowa", "KS" to "Kansas", "KY" to "Kentucky", "LA" to "Louisiana",
        "ME" to "Maine", "MD" to "Maryland", "MA" to "Massachusetts", "MI" to "Michigan", "MN" to "Minnesota",
        "MS" to "Mississippi", "MO" to "Missouri", "MT" to "Montana", "NE" to "Nebraska", "NV" to "Nevada",
        "NH" to "New-Hampshire", "NJ" to "New-Jersey", "NM" to "New-Mexico", "NY" to "New-York",
        "NC" to "North-Carolina", "ND" to "North-Dakota", "OH" to "Ohio", "OK" to "Oklahoma", "OR" to "Oregon",
        "PA" to "Pennsylvania", "RI" to "Rhode-Island", "SC" to "South-Carolina", "SD" to "South-Dakota",
        "TN" to "Tennessee", "TX" to "Texas", "UT" to "Utah", "VT" to "Vermont", "VA" to "Virginia",
        "WA" to "Washington", "WV" to "West-Virginia", "WI" to "Wisconsin", "WY" to "Wyoming",
    )

    private fun stateName(code: String) = states[code.trim().uppercase()] ?: code.trim()
}

/** Common accounts worth protecting, with direct links to their 2-step login setup. */
data class KnownAccount(val id: String, val name: String, val emoji: String, val twoFactorUrl: String)

object KnownAccounts {
    val all = listOf(
        KnownAccount("google", "Google", "🔍", "https://myaccount.google.com/signinoptions/two-step-verification"),
        KnownAccount("apple", "Apple ID", "🍎", "https://support.apple.com/en-us/102660"),
        KnownAccount("amazon", "Amazon", "📦", "https://www.amazon.com/a/settings/approval"),
        KnownAccount("microsoft", "Microsoft", "🪟", "https://account.microsoft.com/security"),
        KnownAccount("facebook", "Facebook", "👍", "https://accountscenter.facebook.com/password_and_security/two_factor"),
        KnownAccount("instagram", "Instagram", "📸", "https://accountscenter.instagram.com/password_and_security/two_factor"),
        KnownAccount("paypal", "PayPal", "💸", "https://www.paypal.com/myaccount/security/"),
        KnownAccount("yahoo", "Yahoo", "📬", "https://login.yahoo.com/myaccount/security/"),
        KnownAccount("bank", "My bank", "🏦", ""),
        KnownAccount("carrier", "Phone carrier", "📶", ""),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }

    /** Direct setup page when we know it, otherwise a search for the account's own instructions. */
    fun setupUrl(kind: String, name: String): String =
        byId(kind)?.twoFactorUrl?.takeIf { it.isNotBlank() }
            ?: "https://www.google.com/search?q=" + URLEncoder.encode("$name turn on two-step verification", "UTF-8")
}
