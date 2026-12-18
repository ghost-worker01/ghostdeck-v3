package com.ghostdeck.v3.ui

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.ghostdeck.v3.databinding.ActivityWebviewBinding
import com.ghostdeck.v3.util.ProxyManager

class WebViewActivity : AppCompatActivity() {

    private lateinit var binding: ActivityWebviewBinding
    private var isDesktop = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityWebviewBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val slotName = intent.getStringExtra("SLOT_NAME") ?: "Akun"
        val targetUrl = intent.getStringExtra("TARGET_URL") ?: "https://muse.ai"
        val proxyConfig = intent.getStringExtra("PROXY_CONFIG") ?: ""

        binding.tvWebTitle.text = slotName
        binding.tvWebNet.text = if (proxyConfig.isBlank()) "DIRECT" else "PROXY: $proxyConfig"

        val webView = binding.webViewSlot
        with(webView.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            cacheMode = WebSettings.LOAD_DEFAULT
            useWideViewPort = true
            loadWithOverviewMode = true
        }

        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)

        webView.webViewClient = object : WebViewClient() {}
        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                binding.webProgress.progress = newProgress
                binding.webProgress.visibility = if (newProgress < 100) View.VISIBLE else View.GONE
            }
        }

        ProxyManager.applyProxy(this, proxyConfig) { ok, msg ->
            if (!ok && proxyConfig.isNotBlank()) {
                Toast.makeText(this, "Fail-safe: $msg", Toast.LENGTH_LONG).show()
            } else {
                webView.loadUrl(targetUrl)
            }
        }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnReload.setOnClickListener { webView.reload() }
        binding.btnDesktop.setOnClickListener {
            isDesktop = !isDesktop
            webView.settings.userAgentString = if (isDesktop) {
                "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36"
            } else {
                null
            }
            Toast.makeText(this, if (isDesktop) "Mode Desktop Aktif" else "Mode Mobile Aktif", Toast.LENGTH_SHORT).show()
            webView.reload()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (binding.webViewSlot.canGoBack()) {
            binding.webViewSlot.goBack()
        } else {
            super.onBackPressed()
        }
    }
}
