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

        val input = EditText(this).apply { hint = "Type question" }
        val btnGo = Button(this).apply { text = "Send" }
        val btnAgents = Button(this).apply { text = "Select Agents" }
        val btnOpen = Button(this).apply { text = "Open Accessibility Settings" }
        val btnCopy = Button(this).apply { text = "Export Log" }

        layout.addView(btnOpen, LinearLayout.LayoutParams(-1, -2))
        layout.addView(btnAgents, LinearLayout.LayoutParams(-1, -2))
        layout.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        layout.addView(input, LinearLayout.LayoutParams(-1, -2))
        layout.addView(btnGo, LinearLayout.LayoutParams(-1, -2))
        layout.addView(btnCopy, LinearLayout.LayoutParams(-1, -2))
        setContentView(layout)

        btnOpen.setOnClickListener { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        btnAgents.setOnClickListener { showAgentPicker() }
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

    private fun showAgentPicker() {
        val agents = AgentRegistry.ALL
        val names = agents.map { "${it.name}  (${it.packageName})" }.toTypedArray()
        val enabledSet = AgentPrefs.load(this)
        val checked = agents.map { it.name in enabledSet }.toBooleanArray()

        android.app.AlertDialog.Builder(this)
            .setTitle("Select AI Agents")
            .setMultiChoiceItems(names, checked) { _, which, isChecked ->
                checked[which] = isChecked
            }
            .setPositiveButton("OK") { _, _ ->
                val selected = agents.filterIndexed { i, _ -> checked[i] }.map { it.name }.toSet()
                AgentPrefs.save(this, selected)
                if (selected.isEmpty()) {
                    ChatLog.d("Agents: none selected, will use default (DeepSeek)")
                } else {
                    ChatLog.d("Agents enabled: $selected")
                }
                refresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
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
            ChatLog.d("==== AI response ====")
            ChatLog.d(response)
        }
    }
}
