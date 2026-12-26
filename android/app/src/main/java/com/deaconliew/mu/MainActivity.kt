package com.deaconliew.mu

import android.app.Activity
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.view.View
import fi.iki.elonen.NanoHTTPD

class MainActivity : Activity() {

    private lateinit var webView: WebView
    private lateinit var server: GameServer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.decorView.systemUiVisibility =
            (View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)

        server = GameServer()
        server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)

        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = false
        webView.settings.allowContentAccess = true
        webView.webViewClient = WebViewClient()

        setContentView(webView)

        webView.loadData(
  "<html><body style='background:white;color:black'><h2>MU Offline WebView OK</h2></body></html>",
    "text/html",
    "UTF-8"
)

    override fun onDestroy() {
        webView.destroy()
        server.stop()
        super.onDestroy()
    }

    private inner class GameServer : NanoHTTPD("127.0.0.1", 0) {

        override fun serve(session: IHTTPSession): Response {
            var path = session.uri.removePrefix("/")
            if (path.isEmpty()) path = "index.html"

            if (path.contains("..")) {
                return newFixedLengthResponse(
                    Response.Status.FORBIDDEN, "text/plain", "Forbidden"
                )
            }

            val mime = when {
                path.endsWith(".html") -> "text/html"
                path.endsWith(".js") -> "application/javascript"
                path.endsWith(".wasm") -> "application/wasm"
                path.endsWith(".data") -> "application/octet-stream"
                path.endsWith(".css") -> "text/css"
                path.endsWith(".png") -> "image/png"
                path.endsWith(".jpg") -> "image/jpeg"
                path.endsWith(".webmanifest") -> "application/manifest+json"
                else -> "application/octet-stream"
            }

            return try {
                val response = if (
                    path.endsWith(".data") || path.endsWith(".wasm")
                ) {
                    val descriptor = assets.openFd(path)
                    val input = descriptor.createInputStream()

                    newFixedLengthResponse(
                        Response.Status.OK,
                        mime,
                        input,
                        descriptor.length
                    )
                } else {
                    newChunkedResponse(
                        Response.Status.OK,
                        mime,
                        assets.open(path)
                    )
                }

                response.addHeader("Access-Control-Allow-Origin", "*")
                response.addHeader("Cross-Origin-Opener-Policy", "same-origin")
                response.addHeader("Cross-Origin-Embedder-Policy", "require-corp")
                response.addHeader("Cross-Origin-Resource-Policy", "same-origin")
                response
            } catch (e: Exception) {
                newFixedLengthResponse(
                    Response.Status.NOT_FOUND,
                    "text/plain",
                    "Not found"
                )
            }
        }
    }
}
