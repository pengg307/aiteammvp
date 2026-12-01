package com.local.teamtalk

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.provider.Settings

class MainActivity : android.app.Activity() {

    private lateinit var chatView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val pad = (16 * resources.displayMetrics.density).toInt()
        layout.setPadding(pad, pad, pad, pad)

        chatView = TextView(this).apply { text = ChatLog.dump() }
        val scroll = ScrollView(this).apply { addView(chatView) }

        val input = EditText(this).apply { hint = "Type question for DeepSeek" }
        val btnGo = Button(this).apply { text = "Send" }
        val btnOpen = Button(this).apply { text = "Open Accessibility Settings" }
        val btnCopy = Button(this).apply { text = "Export Log" }

        layout.addView(btnOpen, LinearLayout.LayoutParams(-1, -2))
        layout.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        layout.addView(input, LinearLayout.LayoutParams(-1, -2))
        layout.addView(btnGo, LinearLayout.LayoutParams(-1, -2))
        layout.addView(btnCopy, LinearLayout.LayoutParams(-1, -2))
        setContentView(layout)

        btnOpen.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        btnGo.setOnClickListener {
            val q = input.text.toString().trim()
            if (q.isEmpty()) return@setOnClickListener
            ChatLog.d("User: $q")
            refresh()
            Dispatcher.askDeepSeek(this, q)
        }
        btnCopy.setOnClickListener {
            val cb = getSystemService(android.content.ClipboardManager::class.java)
            cb.setPrimaryClip(android.content.ClipData.newPlainText("log", ChatLog.dump()))
            android.widget.Toast.makeText(this, "Log copied to clipboard", 1).show()
        }
    }

    override fun onResume() {
        super.onResume()
        val on = TalkAccessibilityService.instance != null
        ChatLog.d("Check service: ${if (on) "ENABLED" else "NOT enabled"}")
        refresh()
    }

    private fun refresh() { chatView.text = ChatLog.dump() }

    companion object {
        fun onAiResponse(response: String) {
            ChatLog.d("==== DeepSeek response ====")
            ChatLog.d(response)
        }
    }
}
