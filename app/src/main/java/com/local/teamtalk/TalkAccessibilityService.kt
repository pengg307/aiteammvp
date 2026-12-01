package com.local.teamtalk

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class TalkAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile var instance: TalkAccessibilityService? = null
        @Volatile var step = 0
        @Volatile var targetText = ""
        @Volatile var lastResponse = ""
        @Volatile var stableCount = 0
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        ChatLog.d("Accessibility service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        if (e.packageName != DeepSeekAdapter.PACKAGE) return
        ChatLog.d("Event: type=${e.eventType} pkg=${e.packageName}")

        val root = rootInActiveWindow ?: return

        when (step) {
            1 -> tryInject(root)
            2 -> tryReadResponse(root)
        }
    }

    private fun tryInject(root: AccessibilityNodeInfo) {
        val box = DeepSeekAdapter.findInputBox(root) ?: return
        val args = Bundle().apply {
            putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, targetText)
        }
        val ok = box.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
        ChatLog.d("Inject text ${if (ok) "OK" else "FAILED"} len=${targetText.length}")

        Thread.sleep(300)
        val btn = DeepSeekAdapter.findSendButton(root)
        if (btn != null) {
            val clicked = btn.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            ChatLog.d("Click send: $clicked")
            if (clicked) {
                lastResponse = ""
                stableCount = 0
                step = 2
            }
        } else {
            ChatLog.d("Send button NOT found, go to waiting state anyway")
            step = 2
        }
    }

    private fun tryReadResponse(root: AccessibilityNodeInfo) {
        val text = DeepSeekAdapter.extractLatestResponse(root)
        if (text != null && text != lastResponse) {
            ChatLog.d("Response updating, len=${text.length}")
            lastResponse = text
            stableCount = 0
        } else {
            stableCount++
            if (stableCount >= 30 && lastResponse.isNotEmpty()) {
                ChatLog.d("Response complete, total len=${lastResponse.length}")
                step = 0
                Dispatcher.onResponseComplete(lastResponse)
            }
        }
    }

    override fun onInterrupt() { ChatLog.d("Service interrupted") }
}
