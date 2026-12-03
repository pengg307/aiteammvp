package com.local.teamtalk

import android.view.accessibility.AccessibilityNodeInfo

object DeepSeekAdapter {
    const val PACKAGE = "com.deepseek.chat"

    fun findInputBox(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        root.refresh()
        val found = search(root)
        if (found != null) return found
        // 没找到就dump整棵树到日志，用于诊断
        ChatLog.d("DeepSeek: input box NOT found, dumping tree:")
        dumpTree(root, 0)
        return null
    }

    private fun search(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        var visited = 0
        while (stack.isNotEmpty() && visited < 3000) {
            val n = stack.removeFirst(); visited++
            val cls = n.className?.toString() ?: ""
            if (n.isEditable || cls.contains("EditText", ignoreCase = true)) {
                ChatLog.d("FOUND input: cls=$cls id=${n.viewIdResourceName} hint=${n.hintText} text=${n.text?.take(20)}")
                return n
            }
            for (i in 0 until n.childCount) n.getChild(i)?.let { stack.add(it) }
        }
        ChatLog.d("search exhausted: visited=$visited nodes")
        return null
    }

    private fun dumpTree(node: AccessibilityNodeInfo, depth: Int) {
        if (depth > 30) return
        val r = android.graphics.Rect()
        node.getBoundsInScreen(r)
        ChatLog.d("  ".repeat(depth) + "cls=${node.className} id=${node.viewIdResourceName} " +
            "editable=${node.isEditable} focusable=${node.isFocusable} clickable=${node.isClickable} " +
            "text=${node.text?.take(20)} hint=${node.hintText} rect=[${r.left},${r.top},${r.right},${r.bottom}]")
        for (i in 0 until node.childCount) node.getChild(i)?.let { dumpTree(it, depth + 1) }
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
        // 修复：原来这里逻辑是反的（跳过文本节点），现在改为只在文本节点收集
        node.text?.let { t ->
            if (t.length > 20) {
                val r = android.graphics.Rect()
                node.getBoundsInScreen(r)
                out.add(r.bottom to t.toString())
            }
        }
        for (i in 0 until node.childCount) node.getChild(i)?.let { collect(it, out, depth + 1) }
    }
}
