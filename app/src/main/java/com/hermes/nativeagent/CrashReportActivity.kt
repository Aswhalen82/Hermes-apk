package com.hermes.nativeagent

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.database.sqlite.SQLiteDatabase
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

/**
 * Ultra-lightweight crash screen running in an isolated `:crash` process using pure Android
 * framework widgets (zero Compose, zero ViewModel, zero Keystore, zero serialization).
 * Ensures splash-screen or startup crashes display the exact stacktrace immediately instead of
 * trapping the user in an unreadable "keeps stopping" loop.
 */
class CrashReportActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val report = intent.getStringExtra(EXTRA_REPORT)
            ?.takeIf { it.isNotBlank() }
            ?: runCatching {
                val f = java.io.File(filesDir, HermesApp.CRASH_LOG_FILE)
                if (f.exists()) f.readText(Charsets.UTF_8) else ""
            }.getOrDefault("")
            .ifBlank { "Tidak ada detail stacktrace yang tersimpan." }

        val bg = Color.parseColor("#0F1416")
        val cardBg = Color.parseColor("#171C1E")
        val border = Color.parseColor("#2A3235")
        val teal = Color.parseColor("#80D5D2")
        val danger = Color.parseColor("#FFB4AB")
        val textMain = Color.parseColor("#DEE3E5")
        val textMuted = Color.parseColor("#9BA6A9")

        val pad = dp(16)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bg)
            setPadding(pad, dp(42), pad, dp(24))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        val title = TextView(this).apply {
            text = "Hermes berhenti saat dibuka"
            setTextColor(danger)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 20f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitle = TextView(this).apply {
            text = "Salin log di bawah ini dan kirimkan ke developer agar bug langsung bisa diperbaiki tepat sasaran."
            setTextColor(textMuted)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(6), 0, dp(14))
        }

        val codeBoxShape = GradientDrawable().apply {
            setColor(cardBg)
            cornerRadius = dp(12).toFloat()
            setStroke(dp(1), border)
        }
        val scroll = ScrollView(this).apply {
            background = codeBoxShape
            setPadding(dp(12), dp(12), dp(12), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }
        val logView = TextView(this).apply {
            text = report
            setTextColor(textMain)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = Typeface.MONOSPACE
            setTextIsSelectable(true)
        }
        scroll.addView(logView)

        val copyBtn = makeButton("Salin Error", teal, bg).apply {
            setOnClickListener {
                runCatching {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Hermes Crash Log", report))
                    Toast.makeText(this@CrashReportActivity, "Log crash disalin!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val resetBtn = makeButton("Reset Setelan & Coba Lagi", cardBg, textMain, border).apply {
            setOnClickListener {
                resetAppSettingsOnly()
                relaunchMain()
            }
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
        val retryBtn = makeButton("Buka Ulang", cardBg, teal, border).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
            setOnClickListener { relaunchMain() }
        }
        val closeBtn = makeButton("Tutup", cardBg, textMuted, border).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(6)
            }
            setOnClickListener { finishAffinity() }
        }
        row.addView(retryBtn)
        row.addView(closeBtn)

        root.addView(title)
        root.addView(subtitle)
        root.addView(scroll)
        root.addView(spacer(dp(12)))
        root.addView(copyBtn)
        root.addView(spacer(dp(8)))
        root.addView(resetBtn)
        root.addView(row)

        setContentView(root)
    }

    private fun resetAppSettingsOnly() {
        runCatching {
            val dbFile = getDatabasePath("hermes_native.db")
            if (dbFile.exists()) {
                val db = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READWRITE)
                db.use {
                    it.delete("kv_store", "k = ?", arrayOf("app_settings_v1"))
                }
            }
        }
        runCatching {
            getSharedPreferences(HermesApp.CRASH_GUARD_PREFS, Context.MODE_PRIVATE)
                .edit().clear().commit()
        }
    }

    private fun relaunchMain() {
        runCatching {
            val i = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(i)
        }
        finish()
    }

    private fun makeButton(label: String, bgColor: Int, fgColor: Int, strokeColor: Int? = null): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(fgColor)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = dp(12).toFloat()
                if (strokeColor != null) setStroke(dp(1), strokeColor)
            }
            setPadding(dp(14), dp(12), dp(14), dp(12))
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

    private fun spacer(heightPx: Int) = TextView(this).apply {
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, heightPx)
    }

    private fun dp(value: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        value.toFloat(),
        resources.displayMetrics
    ).toInt()

    companion object {
        const val EXTRA_REPORT = "hermes_crash_report"
    }
}
