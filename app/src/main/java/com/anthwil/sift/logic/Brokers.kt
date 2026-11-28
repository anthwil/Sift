package com.anthwil.sift.logic

import java.net.URLEncoder

data class Broker(
    val id: String,
    val name: String,
    val optOutUrl: String,
    val steps: String,
    val searchUrl: (name: String, city: String, state: String) -> String,
)

/**
 * People-search sites. The user searches for themselves in their own browser,
 * so nothing passes through us.
 * TODO before launch: re-verify every URL and step; these sites change often.
 */
object Brokers {
    private fun enc(s: String) = URLEncoder.encode(s.trim(), "UTF-8")
    private fun dash(s: String) = s.trim().split(Regex("\\s+")).joinToString("-")

    val all = listOf(
        Broker("spokeo", "Spokeo", "https://www.spokeo.com/optout",
            "Find your listing, copy its URL, paste it on the opt-out page, and confirm by email.") { n, c, s ->
            "https://www.spokeo.com/search?q=${enc("$n $c $s")}"
        },
        Broker("whitepages", "Whitepages", "https://www.whitepages.com/suppression-requests",
            "Find your listing, copy its URL into the suppression form, and verify with a phone call.") { n, c, s ->
            "https://www.whitepages.com/name/${dash(n)}/${dash(c)}-${s.trim().uppercase()}"
        },
        Broker("truepeoplesearch", "TruePeopleSearch", "https://www.truepeoplesearch.com/removal",
            "Enter your email on the removal page, find your record, and click \"Remove this record\".") { n, c, s ->
            "https://www.truepeoplesearch.com/results?name=${enc(n)}&citystatezip=${enc("$c, $s")}"
        },
        Broker("fastpeoplesearch", "FastPeopleSearch", "https://www.fastpeoplesearch.com/removal",
            "Search for yourself on the removal page and select your record to remove it.") { n, c, s ->
            "https://www.fastpeoplesearch.com/name/${dash(n).lowercase()}_${dash(c).lowercase()}-${s.trim().lowercase()}"
        },
        Broker("beenverified", "BeenVerified", "https://www.beenverified.com/app/optout/search",
            "Search on the opt-out page, pick your record, and confirm the email they send.") { _, _, _ ->
            "https://www.beenverified.com/app/optout/search"
        },
    )
}
