
package com.deaconliew.mu

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.View
import android.view.Gravity
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.widget.TextView
import android.widget.FrameLayout
import android.content.pm.ActivityInfo
import fi.iki.elonen.NanoHTTPD
import java.io.IOException

class MainActivity : Activity() {

    private var server: NanoHTTPD? = null
    private var webView: WebView? = null
    private var debugView: TextView? = null

    private fun hideSystemUI() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )
    }

    private fun showError(message: String) {
        val text = TextView(this)
        text.text = "MU Offline 启动失败\n\n$message"
        text.textSize = 15f
        text.setTextColor(Color.WHITE)
        text.setBackgroundColor(Color.BLACK)
        text.setPadding(24, 24, 24, 24)
        setContentView(text)
    }

    private fun startGameServer(): Int {
        val assets = assets

        val httpServer = object : NanoHTTPD("127.0.0.1", 8765) {

            override fun serve(session: IHTTPSession): Response {
                var path = session.uri.substringBefore("?")
                if (path == "/" || path.isEmpty()) {
                    path = "/index.html"
                }

                val name = path.removePrefix("/")

                if (name.contains("..") || name.startsWith("/")) {
                    return newFixedLengthResponse(
                        Response.Status.FORBIDDEN,
                        "text/plain",
                        "Forbidden"
                    )
                }

                val mime = when (name.substringAfterLast(".", "")) {
                    "html" -> "text/html"
                    "js" -> "application/javascript"
                    "css" -> "text/css"
                    "wasm" -> "application/wasm"
                    "data" -> "application/octet-stream"
                    "json" -> "application/json"
                    "png" -> "image/png"
                    "jpg", "jpeg" -> "image/jpeg"
                    "svg" -> "image/svg+xml"
                    "woff", "woff2" -> "font/woff2"
                    else -> "application/octet-stream"
                }

                return try {
                    val input = assets.open(name)
                    newChunkedResponse(
                        Response.Status.OK,
                        mime,
                        input
                    )
                } catch (e: IOException) {
                    newFixedLengthResponse(
                        Response.Status.NOT_FOUND,
                        "text/plain",
                        "Not found: $name"
                    )
                }
            }
        }

        httpServer.start()
        server = httpServer
        return httpServer.listeningPort
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        hideSystemUI()
        window.addFlags(
            android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
        )

        try {
            val port = startGameServer()

            val browser = WebView(this)
            webView = browser

            browser.settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                allowFileAccess = true
                allowContentAccess = true
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            }

            browser.webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    view?.evaluateJavascript("""(function(){
                      if(window.__muCoordProbe)return;window.__muCoordProbe=1;
                      var c=document.getElementById("canvas");if(!c)return;
                      function log(k,x,y,t){var r=c.getBoundingClientRect(),sx=c.width/r.width,sy=c.height/r.height;
                        console.log("[MU Touch Debug] "+k+" xy="+x.toFixed(1)+","+y.toFixed(1)+" rect="+[r.left,r.top,r.width,r.height].map(Math.round).join(",")+" canvas="+c.width+","+c.height+" scale="+sx.toFixed(3)+","+sy.toFixed(3)+" mapped="+((x-r.left)*sx).toFixed(1)+","+((y-r.top)*sy).toFixed(1)+" dpr="+devicePixelRatio+" target="+t);}
                      document.addEventListener("touchstart",function(e){var t=e.changedTouches[0];if(t)log("RAW_TOUCH",t.clientX,t.clientY,e.target.tagName);},true);
                      ["mousedown","mouseup","click"].forEach(function(k){c.addEventListener(k,function(e){log("SYN_"+k,e.clientX,e.clientY,e.target.tagName);},true);});
                    })();""",null);
                }
            }
            browser.webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(message: android.webkit.ConsoleMessage): Boolean {
                    val line = message.message()
                    if (line.startsWith("[MU Touch Debug]")) runOnUiThread { if (!line.contains("SYN_") || debugView?.text?.contains("GAME_INPUT") != true) debugView?.text = line }
                    return true
                }
            }

            browser.loadUrl("http://127.0.0.1:$port/index.html?android=1")

            val root = FrameLayout(this)
            root.addView(browser, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT))
            debugView = TextView(this).apply { setTextColor(Color.WHITE); setBackgroundColor(0x99000000.toInt()); textSize = 11f; setPadding(8, 6, 8, 6); maxLines = 4 }
            root.addView(debugView, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START))
            setContentView(root)

        } catch (e: Throwable) {
            showError(e.stackTraceToString())
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUI()
    }

    override fun onDestroy() {
        webView?.destroy()
        server?.stop()
        super.onDestroy()
    }
}
