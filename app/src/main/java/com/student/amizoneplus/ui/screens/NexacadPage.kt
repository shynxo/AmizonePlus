package com.student.amizoneplus.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.student.amizoneplus.logic.Nexacad
import com.student.amizoneplus.ui.kit.Btn
import com.student.amizoneplus.ui.kit.BtnKind
import com.student.amizoneplus.ui.kit.T
import com.student.amizoneplus.ui.theme.P
import com.student.amizoneplus.ui.theme.Type

/** Where the Nexacad window is; kept by the app, so changing tabs doesn't lose your place. */
class NexacadState {
    var query by mutableStateOf("")
    var url by mutableStateOf(Nexacad.ALL)
    var title by mutableStateOf("")
    internal var web by mutableStateOf<WebView?>(null)
    internal var cover by mutableStateOf(true) // until there's something to see
    internal var expect: String? = null // the subject a code was opened for

    /** On the list of subjects, as opposed to inside one. */
    val onList get() = Nexacad.isList(url)

    /** [name]: the subject you'd expect there; codes get reused, so if it's a different one the list is searched instead. */
    fun open(to: String, name: String? = null) { url = to; expect = name; cover = true; web?.loadUrl(to) }

    /** Back to the list, the way the page's own back would go. */
    fun back() { val w = web; if (w != null && w.canGoBack()) w.goBack() else open(if (query.isBlank()) Nexacad.ALL else Nexacad.search(query)) }

    /** Types the search into the page's own search box (which filters as you type) and shows the results. */
    fun search() {
        val w = web ?: return
        if (!onList) return
        w.evaluateJavascript(
            """(function(q){var f=document.getElementById('course-filter'),c=document.getElementById('course-count');
            if(!f||!c||!f.elements.q)return;
            if(f.elements.q.value!==q){f.elements.q.value=q;f.elements.q.dispatchEvent(new Event('input',{bubbles:true}));}
            var bar=document.querySelector('header,nav');
            window.scrollTo(0,c.getBoundingClientRect().top+window.scrollY-(bar?bar.offsetHeight:0)-12);
            })(${org.json.JSONObject.quote(Nexacad.expand(query))})""", null)
    }
}

/**
 * Nexacad's site, live, in a window of the Study Material tab. The page is as the site serves it, and
 * its bot check is left to run (or ask) as it would in a browser; the app only types into its search
 * box and scrolls to the results. Tapped files go to [onFile]; lectures and other links open in their
 * own apps. Nothing of Amizone's is sent here.
 */
@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun NexacadWindow(st: NexacadState, onFile: (String) -> Unit, modifier: Modifier = Modifier) {
    var progress by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var round by remember { mutableIntStateOf(0) } // a new WebView after a crash

    fun reload() { failed = false; st.cover = true; if (st.web == null) round++ else st.web?.loadUrl(st.url) }

    // Filters as you type, a beat after the last letter.
    LaunchedEffect(st.query) { kotlinx.coroutines.delay(220); st.search() }

    Box(modifier.background(P.bg)) {
        key(round) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    fun outside(u: Uri) { if (Nexacad.viewer(u.toString()) != null) onFile(u.toString()) else openOutside(ctx, u) }
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true) // the bot check runs in a frame
                        setBackgroundColor(P.bg.toArgb())
                        // Touches on the page are the page's alone: otherwise the swipe between tabs
                        // weighs up every scroll first, which makes it stutter and sometimes changes tab.
                        setOnTouchListener { v, ev ->
                            if (ev.actionMasked == android.view.MotionEvent.ACTION_DOWN) v.parent?.requestDisallowInterceptTouchEvent(true)
                            false
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView, newProgress: Int) { progress = newProgress }
                            override fun onReceivedTitle(view: WebView, title: String?) { st.title = title.orEmpty() }
                        }
                        setDownloadListener { dUrl, _, _, _, _ -> outside(Uri.parse(dUrl)) }
                        webViewClient = object : WebViewClient() {
                            private var forget = false // drop a missing page from "back"

                            /** No page for the subject under this code: look it up by name. */
                            private fun lookUp(view: WebView) {
                                forget = true; st.cover = true; st.expect = null
                                view.post { view.loadUrl(if (st.query.isBlank()) Nexacad.ALL else Nexacad.search(st.query)) }
                            }

                            override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                                if (!req.isForMainFrame || Nexacad.owns(req.url.toString())) return false
                                outside(req.url); return true
                            }
                            override fun onPageStarted(view: WebView, u: String?, favicon: Bitmap?) { failed = false }
                            override fun doUpdateVisitedHistory(view: WebView, u: String?, isReload: Boolean) { if (u != null && !forget && Nexacad.owns(u)) st.url = u }
                            override fun onPageFinished(view: WebView, u: String?) {
                                if (u != null && Nexacad.isList(u)) {
                                    if (forget) { forget = false; st.url = u; view.clearHistory() }
                                    st.search()
                                }
                                // (Still wanted after a failed try, for the next one.)
                                val want = if (failed) null else st.expect.also { st.expect = null }?.let { Nexacad.words(it).split(' ') }
                                if (want != null && !forget && want.none { view.title.orEmpty().contains(it, true) }) lookUp(view)
                                if (!forget) st.cover = false
                            }
                            override fun onPageCommitVisible(view: WebView, u: String?) { if (!forget && st.expect == null && u != null && !Nexacad.isList(u)) st.cover = false }
                            override fun onReceivedHttpError(view: WebView, req: WebResourceRequest, res: WebResourceResponse) {
                                if (req.isForMainFrame && res.statusCode == 404 && !forget && !Nexacad.isList(req.url.toString())) lookUp(view)
                            }
                            override fun onReceivedError(view: WebView, req: WebResourceRequest, err: WebResourceError) {
                                if (req.isForMainFrame) { failed = true; forget = false; st.cover = false }
                            }
                            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                                st.web = null; failed = true; st.cover = false; return true // the page crashed, not the app
                            }
                        }
                        st.web = this
                        st.cover = true
                        loadUrl(st.url)
                    }
                },
                onRelease = { if (st.web === it) st.web = null; it.stopLoading(); it.destroy() },
            )
        }
        androidx.compose.animation.AnimatedVisibility(st.cover, enter = fadeIn(tween(120)), exit = fadeOut(tween(260))) {
            Box(Modifier.fillMaxSize().background(P.bg), Alignment.Center) { CircularProgressIndicator(color = P.text) }
        }
        if (progress in 1..99) Box(Modifier.fillMaxWidth(progress / 100f).height(2.dp).background(P.sky))
        if (failed) Column(Modifier.fillMaxSize().background(P.bg).padding(horizontal = 32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            T("CAN'T REACH NEXACAD", Type.title, align = TextAlign.Center)
            T("Check your internet and try again.", Type.body, sub = true, align = TextAlign.Center, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
            Row(Modifier.widthIn(max = 320.dp)) { Btn("Try again", BtnKind.Lav, onClick = ::reload) }
        }
    }
}

private fun openOutside(ctx: android.content.Context, u: Uri) {
    if (u.scheme !in setOf("https", "http", "mailto")) return
    runCatching { ctx.startActivity(Intent(if (u.scheme == "mailto") Intent.ACTION_SENDTO else Intent.ACTION_VIEW, u)) }
        .onFailure { Toast.makeText(ctx, "No app can open that link.", Toast.LENGTH_SHORT).show() }
}

/** One PDF, PPT or picture in Google's viewer, over the list it was tapped in. The bar's button hands it to Drive (to save it, say). */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun DriveFile(url: String, onClose: () -> Unit) {
    val link = remember(url) { Uri.parse(url) }
    val ctx = LocalContext.current
    var name by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    var cover by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    var web by remember { mutableStateOf<WebView?>(null) }
    BackHandler(onBack = onClose)
    Column(Modifier.fillMaxSize().background(P.bg).statusBarsPadding().padding(top = 10.dp)) {
        WebBar(name.ifEmpty { "Opening…" }, "Google Drive", onClose, { openOutside(ctx, link) }, onClose, Icons.AutoMirrored.Outlined.OpenInNew)
        Box(Modifier.fillMaxSize().clipToBounds()) { // (a page can paint past its edges while it loads)
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { c ->
                    WebView(c).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        setBackgroundColor(P.bg.toArgb())
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView, newProgress: Int) { progress = newProgress }
                            override fun onReceivedTitle(view: WebView, title: String?) {
                                title?.substringBeforeLast(" - Google")?.takeIf { it.isNotBlank() && "://" !in it && "google.com" !in it }?.let { name = it }
                            }
                        }
                        setDownloadListener { dUrl, _, _, _, _ -> openOutside(ctx, Uri.parse(dUrl)) }
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                                // Google's own hops while it opens; anything you tap goes to its app.
                                if (!req.isForMainFrame || (req.isRedirect && req.url.host.orEmpty().endsWith(".google.com"))) return false
                                openOutside(ctx, req.url); return true
                            }
                            // (Not once it's finished: a long PowerPoint keeps loading slides for a while.)
                            override fun onPageCommitVisible(view: WebView, u: String?) { cover = false }
                            override fun onPageFinished(view: WebView, u: String?) { cover = false }
                            override fun onReceivedError(view: WebView, req: WebResourceRequest, err: WebResourceError) {
                                if (req.isForMainFrame) { failed = true; cover = false }
                            }
                            override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                                web = null; failed = true; cover = false; return true // a huge file ran out of memory: not the app's end
                            }
                        }
                        web = this
                        loadUrl(Nexacad.viewer(link.toString()) ?: link.toString())
                    }
                },
                onRelease = { it.stopLoading(); it.destroy() },
            )
            androidx.compose.animation.AnimatedVisibility(cover, enter = fadeIn(), exit = fadeOut(tween(260))) {
                Box(Modifier.fillMaxSize().background(P.bg), Alignment.Center) { CircularProgressIndicator(color = P.text) }
            }
            if (progress in 1..99) Box(Modifier.fillMaxWidth(progress / 100f).height(3.dp).background(P.sky))
            if (failed) Column(Modifier.fillMaxSize().background(P.bg).padding(horizontal = 32.dp), Arrangement.Center, Alignment.CenterHorizontally) {
                T("COULDN'T OPEN THIS FILE", Type.title, align = TextAlign.Center)
                T("Check your internet, or open it in Drive.", Type.body, sub = true, align = TextAlign.Center, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
                Row(Modifier.widthIn(max = 420.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (web != null) Btn("Try again", BtnKind.Lav) { failed = false; cover = true; web?.loadUrl(Nexacad.viewer(link.toString()) ?: link.toString()) }
                    Btn("Open in Drive", BtnKind.Lav) { openOutside(ctx, link) }
                }
            }
        }
    }
}
