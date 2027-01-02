package mg.sitraka.fiangonana.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.os.Handler
import android.os.Looper
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import mg.sitraka.fiangonana.util.MG
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** Pejy novangiana voatahiry (MHTML) ao amin'ny finday ho an'ny fijerena offline */
object RegistreArchive {
    const val START_URL = "https://www.acmsnet.org"

    data class Entry(val url: String, val title: String, val file: String, val time: Long)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("registre", Context.MODE_PRIVATE)
    fun dir(ctx: Context): File = File(ctx.filesDir, "registre").also { it.mkdirs() }
    fun fileFor(ctx: Context, url: String): File = File(dir(ctx), "p" + Integer.toHexString(url.hashCode()) + ".mht")

    fun list(ctx: Context): List<Entry> = try {
        val arr = JSONArray(prefs(ctx).getString("index", "[]"))
        (0 until arr.length()).map {
            val o = arr.getJSONObject(it)
            Entry(o.getString("url"), o.optString("title"), o.getString("file"), o.optLong("time"))
        }.sortedByDescending { it.time }
    } catch (e: Exception) {
        emptyList()
    }

    private fun write(ctx: Context, l: List<Entry>) {
        val arr = JSONArray()
        l.forEach { arr.put(JSONObject().put("url", it.url).put("title", it.title).put("file", it.file).put("time", it.time)) }
        prefs(ctx).edit().putString("index", arr.toString()).apply()
    }

    fun put(ctx: Context, e: Entry) = write(ctx, list(ctx).filterNot { it.url == e.url } + e)

    fun clear(ctx: Context) {
        dir(ctx).listFiles()?.forEach { it.delete() }
        prefs(ctx).edit().remove("index").apply()
    }

    @Suppress("DEPRECATION")
    fun online(ctx: Context): Boolean = try {
        (ctx.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).activeNetworkInfo?.isConnected == true
    } catch (e: Exception) {
        false
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun RegistreScreen() {
    val ctx = LocalContext.current
    var web by remember { mutableStateOf<WebView?>(null) }
    var canBack by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf(0) }
    var showSaved by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(RegistreArchive.list(ctx)) }
    var isOnline by remember { mutableStateOf(RegistreArchive.online(ctx)) }
    val handler = remember { Handler(Looper.getMainLooper()) }

    LaunchedEffect(Unit) {
        if (!RegistreArchive.online(ctx) && RegistreArchive.list(ctx).isNotEmpty()) showSaved = true
        while (true) {
            isOnline = RegistreArchive.online(ctx)
            delay(5000)
        }
    }
    BackHandler(canBack) { web?.goBack() }
    DisposableEffect(Unit) { onDispose { handler.removeCallbacksAndMessages(null); web?.destroy() } }

    /** Mitahiry ny pejy ankehitriny (mandeha ho azy rehefa en ligne) */
    fun scheduleSave(view: WebView) {
        val url = view.url ?: return
        if (!RegistreArchive.online(ctx) || !url.startsWith("http") || !url.contains("acmsnet.org")) return
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({
            val u = view.url ?: return@postDelayed
            if (!u.contains("acmsnet.org")) return@postDelayed
            val f = RegistreArchive.fileFor(ctx, u)
            view.saveWebArchive(f.absolutePath, false) { path ->
                if (path != null) {
                    RegistreArchive.put(ctx, RegistreArchive.Entry(u, view.title ?: u, f.name, System.currentTimeMillis()))
                    saved = RegistreArchive.list(ctx)
                }
            }
        }, 2500)
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { saved = RegistreArchive.list(ctx); showSaved = true }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Filled.Folder, null); HSpace(4); Text("Voatahiry (${saved.size})", maxLines = 1)
            }
            OutlinedButton(onClick = { web?.reload() }) { Icon(Icons.Filled.Refresh, "Havaozina") }
            OutlinedButton(onClick = { web?.loadUrl(RegistreArchive.START_URL) }) { Icon(Icons.Filled.Home, "Fandraisana") }
        }
        Text(
            if (isOnline) "En ligne · voatahiry ho an'ny offline ho azy ny pejy novangiana" else "Offline · pejy voatahiry ihany no azo jerena",
            fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp),
            color = if (isOnline) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
        )
        if (progress in 1..99) LinearProgressIndicator(progress = progress / 100f, modifier = Modifier.fillMaxWidth())
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { c ->
                WebView(c).apply {
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = true
                    settings.builtInZoomControls = true
                    settings.displayZoomControls = false
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    settings.cacheMode = if (RegistreArchive.online(c)) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val u = request.url.toString()
                            if (u.startsWith("http") || u.startsWith("file")) return false
                            try {
                                c.startActivity(Intent(Intent.ACTION_VIEW, request.url).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            } catch (_: Exception) {
                            }
                            return true
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            canBack = view.canGoBack()
                            scheduleSave(view)
                        }

                        override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                            canBack = view.canGoBack()
                            scheduleSave(view)
                        }

                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame && !RegistreArchive.online(c) && RegistreArchive.list(c).isNotEmpty()) showSaved = true
                        }
                    }
                    loadUrl(RegistreArchive.START_URL)
                    web = this
                }
            },
            update = { v ->
                v.settings.cacheMode = if (isOnline) WebSettings.LOAD_DEFAULT else WebSettings.LOAD_CACHE_ELSE_NETWORK
            }
        )
    }

    if (showSaved) {
        AlertDialog(
            onDismissRequest = { showSaved = false },
            title = { Text("Pejy voatahiry (offline)") },
            text = {
                Column {
                    if (saved.isEmpty()) {
                        Text("Mbola tsy misy pejy voatahiry. Vangio rehefa misy internet ny pejy tianao hojerena offline.")
                    } else {
                        LazyColumn(Modifier.heightIn(max = 340.dp)) {
                            items(saved) { e ->
                                Column(
                                    Modifier.fillMaxWidth()
                                        .clickable {
                                            web?.loadUrl("file://" + File(RegistreArchive.dir(ctx), e.file).absolutePath)
                                            showSaved = false
                                        }
                                        .padding(vertical = 8.dp)
                                ) {
                                    Text(e.title.ifBlank { e.url }, fontWeight = FontWeight.Bold, maxLines = 2)
                                    Text(MG.dateTime(e.time), fontSize = 12.sp, color = MaterialTheme.colorScheme.outline)
                                }
                                HorizontalDivider()
                            }
                        }
                        TextButton(onClick = { RegistreArchive.clear(ctx); saved = emptyList() }) {
                            Text("Fafana ny pejy voatahiry rehetra", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSaved = false }) { Text("Akatona") } }
        )
    }
}
