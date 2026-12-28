package com.example.tema3

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

class MainActivity : AppCompatActivity() {

    private val homeUrl = "https://jamilacuisine.ro/"
    private val allowedHost = "jamilacuisine.ro"

    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "adnxs.com",
        "taboola.com",
        "outbrain.com"
    )

    private fun isBlockedHost(host: String): Boolean {
        val cleanHost = host.lowercase()
        return cleanHost.isNotEmpty() &&
                blockedHosts.any { cleanHost == it || cleanHost.endsWith(".$it") }
    }


    private lateinit var webView: WebView
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var progressBar: ProgressBar
    private lateinit var errorLayout: LinearLayout
    private lateinit var backCallback: OnBackPressedCallback
    private var mainFrameError = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val rootContainer = findViewById<View>(R.id.rootContainer)
        ViewCompat.setOnApplyWindowInsetsListener(rootContainer) { view, windowInsets ->
            val insets = windowInsets.getInsets(
                WindowInsetsCompat.Type.systemBars() or
                        WindowInsetsCompat.Type.displayCutout() or
                        WindowInsetsCompat.Type.ime()
            )
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            WindowInsetsCompat.CONSUMED
        }

        webView = findViewById(R.id.webView)
        swipeRefresh = findViewById(R.id.swipeRefresh)
        progressBar = findViewById(R.id.progressBar)
        errorLayout = findViewById(R.id.errorLayout)
        val retryButton = findViewById<Button>(R.id.retryButton)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadWithOverviewMode = true
            useWideViewPort = true
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = "$userAgentString MySiteApp/1.0"
        }

        swipeRefresh.setOnChildScrollUpCallback { _, _ -> webView.scrollY > 0 }
        swipeRefresh.setOnRefreshListener {
            mainFrameError = false
            webView.reload()
        }

        retryButton.setOnClickListener {
            mainFrameError = false
            errorLayout.visibility = View.GONE
            swipeRefresh.visibility = View.VISIBLE
            if (webView.url == null) webView.loadUrl(homeUrl) else webView.reload()
        }

        backCallback = object : OnBackPressedCallback(false) {
            override fun handleOnBackPressed() {
                if (webView.canGoBack()) {
                    webView.goBack()
                }
            }
        }
        onBackPressedDispatcher.addCallback(this, backCallback)

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress < 100) {
                    progressBar.visibility = View.VISIBLE
                    progressBar.progress = newProgress
                } else {
                    progressBar.visibility = View.GONE
                }
            }
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val uri = request?.url ?: return false
                val host = uri.host ?: ""
                val scheme = uri.scheme?.lowercase()
                val isOwnSite = (scheme == "https" || scheme == "http") &&
                        (host == allowedHost || host.endsWith(".$allowedHost"))

                return when {
                    isOwnSite -> false
                    isBlockedHost(host) -> true // Silently drop redirects to blocked ad domains
                    else -> {
                        runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                        true
                    }
                }

            }

            override fun shouldInterceptRequest(
                view: WebView?,
                request: WebResourceRequest?
            ): WebResourceResponse? {
                val host = request?.url?.host ?: return super.shouldInterceptRequest(view, request)

                // Only block subresources (scripts, images, iframes), not main page navigation
                if (request.isForMainFrame == false && isBlockedHost(host)) {
                    return WebResourceResponse(
                        "text/plain",
                        "utf-8",
                        ByteArrayInputStream(ByteArray(0))
                    )
                }

                return super.shouldInterceptRequest(view, request)
            }


            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                mainFrameError = false
                updateBackCallback()
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                swipeRefresh.isRefreshing = false
                if (!mainFrameError) {
                    errorLayout.visibility = View.GONE
                    swipeRefresh.visibility = View.VISIBLE
                    val hideAdsJs = """
                        (function() {
                            if (document.getElementById('hide-ads-style')) return;
                            var style = document.createElement('style');
                            style.id = 'hide-ads-style';
                            style.textContent = 'ins.adsbygoogle, [id^="google_ads_iframe"] { display: none !important; }';
                            (document.head || document.documentElement).appendChild(style);
                        })();
                    """.trimIndent()
                    view?.evaluateJavascript(hideAdsJs, null)

                }
                updateBackCallback()
            }

            override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                updateBackCallback()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
              if (request?.isForMainFrame == true) {
                    mainFrameError = true
                    swipeRefresh.isRefreshing = false
                    swipeRefresh.visibility = View.GONE
                    errorLayout.visibility = View.VISIBLE
                }
            }
        }

        if (savedInstanceState != null) {
            webView.restoreState(savedInstanceState)
        } else {
            webView.loadUrl(homeUrl)
        }
    }

    private fun updateBackCallback() {
        backCallback.isEnabled = webView.canGoBack()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        webView.saveState(outState)
    }

    override fun onDestroy() {
        webView.destroy()
        super.onDestroy()
    }
}
