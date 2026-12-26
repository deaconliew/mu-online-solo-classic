package com.deaconliew.mu

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        try {
            val text = TextView(this)
            text.text = "MU Offline Android OK"
            text.textSize = 24f
            text.setTextColor(Color.BLACK)
            text.setBackgroundColor(Color.WHITE)
            text.gravity = android.view.Gravity.CENTER
            setContentView(text)
        } catch (e: Throwable) {
            val error = TextView(this)
            error.text = "STARTUP ERROR\n\n${e.stackTraceToString()}"
            error.textSize = 14f
            error.setTextColor(Color.RED)
            error.setBackgroundColor(Color.WHITE)
            setContentView(error)
        }
    }
}
