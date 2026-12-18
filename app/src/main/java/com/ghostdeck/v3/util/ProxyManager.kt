package com.ghostdeck.v3.util

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.webkit.ProxyConfig
import androidx.webkit.ProxyController
import androidx.webkit.WebViewFeature

object ProxyManager {

    fun applyProxy(
        context: Context,
        proxyRule: String,
        onComplete: (Boolean, String) -> Unit
    ) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            onComplete(false, "Perangkat tidak mendukung Proxy Override WebView")
            return
        }

        val executor = ContextCompat.getMainExecutor(context)
        val controller = ProxyController.getInstance()

        if (proxyRule.isBlank()) {
            controller.clearProxyOverride(executor) {
                onComplete(true, "DIRECT")
            }
            return
        }

        try {
            val config = ProxyConfig.Builder()
                .addProxyRule(proxyRule.trim())
                .build()
            controller.setProxyOverride(config, executor) {
                onComplete(true, "PROXY AKTIF: $proxyRule")
            }
        } catch (e: Exception) {
            onComplete(false, "Format proxy tidak valid: ${e.message}")
        }
    }
}
