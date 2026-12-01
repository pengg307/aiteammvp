package com.local.teamtalk

import android.view.accessibility.AccessibilityNodeInfo

object DeepSeekAdapter {
    const val PACKAGE = "com.deepseek.chat"

    fun findInputBox(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        var visited = 0
        while (stack.isNotEmpty() && visited < 300) {
            val n = stack.removeFirst(); visited++
            if (n.isEditable && n.className?.toString() == "android.widget.EditText") {
                return n
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { stack.add(it) }
        }
        ChatLog.d("DeepSeek: input box NOT found, nodes visited=$visited")
        return null
    }

    fun findSendButton(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val candidates = mutableListOf<AccessibilityNodeInfo>()
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        while (stack.isNotEmpty()) {
            val n = stack.removeFirst()
            val cls = n.className?.toString() ?: ""
            val txt = (n.text?.toString() ?: "") + (n.contentDescription?.toString() ?: "")
            if ((cls.contains("Button") || txt.contains("send", ignoreCase = true))
                && n.isEnabled && n.isClickable) {
                candidates.add(n)
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { stack.add(it) }
        }
        return candidates.lastOrNull()
    }

    fun extractLatestResponse(root: AccessibilityNodeInfo): String? {
        val texts = mutableListOf<Pair<Int, String>>()
        collect(root, texts, 0)
        val valid = texts.filter { it.second.length > 5 }
        return valid.maxByOrNull { it.first }?.second
    }

    private fun collect(node: AccessibilityNodeInfo, out: MutableList<Pair<Int,String>>, depth: Int) {
        if (depth > 40) return
        val cls = node.className?.toString() ?: ""
        if (cls.contains("TextView") || cls.contains("EditText")) return
        node.text?.let { t ->
            if (t.length > 20) {
                val r = android.graphics.Rect()
                node.getBoundsInScreen(r)
                out.add(r.bottom.toString() + "to" + t.toString())
            }
        }
        for (i in 0 until node.childCount) node.getChild(i)?.let { collect(it, out, depth + 1) }
    }
}
