package com.anthwil.sift.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.anthwil.sift.SiftApp
import com.anthwil.sift.logic.Brokers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Which site the removal helper should open. Set before navigating to "optout". */
object OptOutNav {
    val brokerId = MutableStateFlow<String?>(null)
}

/**
 * Removal helper. Opens the site inside Sift:
 *  1. (Spokeo, Whitepages) the user finds their listing and taps "This is me";
 *  2. Sift opens the opt-out form and fills in their name, email and listing link;
 *  3. the user does the "I'm not a robot" check and taps the site's Submit button.
 * Everything typed stays between the user's phone and that website.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun OptOutScreen(onFinished: () -> Unit) {
    val ctx = LocalContext.current
    val store = SiftApp.instance.store
    val state by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val c = MaterialTheme.colorScheme
    val id by OptOutNav.brokerId.collectAsStateWithLifecycle()
    val broker = id?.let { Brokers.byId(it) }
    if (broker == null) {
        Text("Something went wrong. Go back and try again.", Modifier.padding(16.dp))
        return
    }

    val listing = state.brokerListing[broker.id]
    var findMode by remember { mutableStateOf(broker.needsListing && listing.isNullOrBlank()) }
    var loading by remember { mutableStateOf(true) }
    var webView by remember { mutableStateOf<WebView?>(null) }

    val parts = state.fullName.trim().split(Regex("\\s+"))
    val first = parts.firstOrNull().orEmpty()
    val last = if (parts.size > 1) parts.last() else ""
    val email = state.contactEmail.ifBlank { state.emails.firstOrNull()?.address.orEmpty() }

    fun autofillJs(listingUrl: String?): String {
        fun q(s: String?) = JSONObject.quote(s ?: "")
        return """
            (function(f,l,full,e,url,city,st){
              function set(el,v){ if(!el||!v||el.value) return;
                var proto = el.tagName==='TEXTAREA' ? HTMLTextAreaElement.prototype : HTMLInputElement.prototype;
                Object.getOwnPropertyDescriptor(proto,'value').set.call(el,v);
                el.dispatchEvent(new Event('input',{bubbles:true})); el.dispatchEvent(new Event('change',{bubbles:true})); }
              document.querySelectorAll('input,textarea').forEach(function(i){
                var t=(i.type||'').toLowerCase(); if(t==='hidden'||t==='checkbox'||t==='radio'||t==='submit') return;
                var k=((i.name||'')+' '+(i.id||'')+' '+(i.placeholder||'')+' '+(i.getAttribute('aria-label')||'')).toLowerCase();
                if(t==='email'||k.indexOf('email')>=0) set(i,e);
                else if(k.indexOf('first')>=0) set(i,f);
                else if(k.indexOf('last')>=0) set(i,l);
                else if(k.indexOf('city')>=0) set(i,city);
                else if(k.indexOf('url')>=0||k.indexOf('link')>=0||k.indexOf('profile')>=0) set(i,url);
                else if(k.indexOf('middle')<0 && k.indexOf('user')<0 && (k.indexOf('full')>=0||/\bname\b/.test(k))) set(i,full);
              });
            })(${q(first)},${q(last)},${q(state.fullName)},${q(email)},${q(listingUrl)},${q(state.city)},${q(state.stateCode)});
        """.trimIndent()
    }

    BackHandler(enabled = webView?.canGoBack() == true) { webView?.goBack() }

    Column(Modifier.fillMaxSize()) {
        // Plain-language guide at the top
        Surface(color = c.primaryContainer, shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    if (findMode) "Step 1: Find yourself on ${broker.name}" else "Almost done: send the form",
                    style = MaterialTheme.typography.titleMedium, color = c.onPrimaryContainer,
                )
                Text(
                    if (findMode) "Tap the result that's you so your details open. Then tap \"This is me\" below."
                    else "We filled in what we could. Check it, tick \"I'm not a robot\" if you see it, then tap the site's Submit or Opt Out button.",
                    style = MaterialTheme.typography.bodyLarge, color = c.onPrimaryContainer,
                )
            }
        }
        if (loading) LinearProgressIndicator(Modifier.fillMaxWidth())

        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { context ->
                WebView(context).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) { loading = true }
                        override fun onPageFinished(view: WebView, url: String?) {
                            loading = false
                            if (!findMode) {
                                val js = autofillJs(SiftApp.instance.store.state.value.brokerListing[broker.id])
                                view.evaluateJavascript(js, null)
                                // Some forms appear a moment after the page loads.
                                view.postDelayed({ view.evaluateJavascript(js, null) }, 1500)
                            }
                        }
                    }
                    loadUrl(
                        if (findMode) broker.searchUrl(state.fullName, state.city, state.stateCode)
                        else broker.optOutUrl
                    )
                    webView = this
                }
            },
        )

        // Big, simple actions at the bottom
        Surface(tonalElevation = 3.dp) {
            Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (findMode) {
                    Button(
                        onClick = {
                            val url = webView?.url.orEmpty()
                            scope.launch { store.update { it.copy(brokerListing = it.brokerListing + (broker.id to url)) } }
                            findMode = false
                            webView?.loadUrl(broker.optOutUrl)
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) { Text("This is me", style = MaterialTheme.typography.titleSmall) }
                    TextButton(onClick = { findMode = false; webView?.loadUrl(broker.optOutUrl) }, modifier = Modifier.fillMaxWidth()) {
                        Text("I can't find myself. Go to the form anyway")
                    }
                } else {
                    Button(
                        onClick = {
                            scope.launch {
                                store.update { it.copy(brokerDoneAt = it.brokerDoneAt + (broker.id to System.currentTimeMillis())) }
                            }
                            onFinished()
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                    ) { Text("I sent it", style = MaterialTheme.typography.titleSmall) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { webView?.reload() }, modifier = Modifier.weight(1f)) { Text("Fill it in again") }
                        OutlinedButton(onClick = { openUrl(ctx, webView?.url ?: broker.optOutUrl) }, modifier = Modifier.weight(1f)) {
                            Text("Open in browser")
                        }
                    }
                    if (broker.optOutUrl.isNotBlank()) Text(
                        "Watch your email for a confirmation link. Most sites need you to tap it to finish.",
                        style = MaterialTheme.typography.bodySmall, color = c.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
