package com.gyropad.app

import android.annotation.SuppressLint
import android.app.Activity
import android.content.SharedPreferences
import android.graphics.Color
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : Activity() {
    private lateinit var prefs: SharedPreferences
    private var web: WebView? = null
    private var allowedHost = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("gyropad", MODE_PRIVATE)
        if (Build.VERSION.SDK_INT >= 28) {
            window.attributes = window.attributes.also {
                it.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        showConnect()
    }

    private fun closeWeb() {
        web?.let { (it.parent as? ViewGroup)?.removeView(it); it.destroy() }
        web = null
    }

    private fun showConnect(message: String? = null) {
        closeWeb()
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        try { stopLockTask() } catch (e: Exception) { }
        bars(true)
        val dp = resources.displayMetrics.density
        fun pad(v: Int) = (v * dp).toInt()

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad(32), pad(16), pad(32), pad(16))
        }
        col.addView(TextView(this).apply { text = "Gyropad"; textSize = 28f; setTextColor(Color.WHITE); gravity = Gravity.CENTER })
        col.addView(TextView(this).apply {
            text = "Open the Gyropad laptop app, then type the address it shows (just the numbers is fine)."
            setTextColor(Color.LTGRAY); gravity = Gravity.CENTER; setPadding(0, pad(6), 0, pad(10))
        })
        message?.let {
            col.addView(TextView(this).apply { text = it; setTextColor(Color.parseColor("#FF7B7B")); gravity = Gravity.CENTER; setPadding(0, 0, 0, pad(8)) })
        }
        val addr = EditText(this).apply {
            hint = "e.g. 192.168.1.5"
            setText(prefs.getString("addr", ""))
            setTextColor(Color.WHITE); setHintTextColor(Color.GRAY)
            inputType = InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine()
        }
        val pin = CheckBox(this).apply {
            text = "Pin screen while playing"
            isChecked = prefs.getBoolean("pin", false)
            setTextColor(Color.WHITE)
        }
        val go = Button(this).apply {
            text = "Connect"
            setOnClickListener {
                val url = normalize(addr.text.toString())
                if (url == null) {
                    Toast.makeText(this@MainActivity, "Enter the laptop address", Toast.LENGTH_SHORT).show()
                } else {
                    prefs.edit().putString("addr", addr.text.toString().trim()).putBoolean("pin", pin.isChecked).apply()
                    showPlay(url, pin.isChecked)
                }
            }
        }
        col.addView(addr, LinearLayout.LayoutParams(pad(320), ViewGroup.LayoutParams.WRAP_CONTENT))
        col.addView(pin)
        col.addView(go)

        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#111111"))
            isFillViewport = true
            addView(col, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        })
    }

    private fun normalize(input: String): String? {
        var t = input.trim()
        if (t.isEmpty()) return null
        if (!t.startsWith("http://") && !t.startsWith("https://")) t = "https://$t"
        val u = Uri.parse(t)
        val h = u.host ?: return null
        return if (u.port == -1) "${u.scheme}://$h:8443" else "${u.scheme}://$h:${u.port}"
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun showPlay(url: String, pin: Boolean) {
        allowedHost = Uri.parse(url).host ?: ""
        val w = WebView(this)
        w.settings.javaScriptEnabled = true
        w.settings.domStorageEnabled = true
        w.setBackgroundColor(Color.parseColor("#111111"))
        w.webViewClient = object : WebViewClient() {
            // The laptop uses its own self-signed certificate: accept it for that one host only.
            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                if (Uri.parse(error.url).host == allowedHost) handler.proceed() else handler.cancel()
            }

            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame) {
                    view.post { showConnect("Could not reach $allowedHost. Is the laptop app running, on the same Wi-Fi?") }
                }
            }
        }
        web = w
        setContentView(w)
        w.loadUrl(url)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        bars(false)
        if (pin) try { startLockTask() } catch (e: Exception) { }
    }

    private fun bars(show: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, show)
        val c = WindowCompat.getInsetsController(window, window.decorView)
        if (show) {
            c.show(WindowInsetsCompat.Type.systemBars())
        } else {
            c.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            c.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    @Suppress("DEPRECATION")
    override fun onBackPressed() {
        if (web != null) showConnect() else super.onBackPressed()
    }

    override fun onPause() { super.onPause(); web?.onPause() }
    override fun onResume() { super.onResume(); web?.onResume() }
    override fun onDestroy() { closeWeb(); super.onDestroy() }
}
