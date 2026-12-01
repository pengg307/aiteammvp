package com.local.teamtalk

import android.content.Context
import android.content.Intent

object Dispatcher {
    private var waiting = false

    fun askDeepSeek(context: Context, question: String) {
        val svc = TalkAccessibilityService.instance
        if (svc == null) {
            ChatLog.d("ERROR: accessibility service not enabled")
            return
        }
        ChatLog.d("Ask: ${question.take(30)}...")
        TalkAccessibilityService.targetText = question
        TalkAccessibilityService.step = 1
        waiting = true

        val launch = context.packageManager.getLaunchIntentForPackage(DeepSeekAdapter.PACKAGE)
        if (launch == null) {
            ChatLog.d("ERROR: DeepSeek not installed or wrong package name (${DeepSeekAdapter.PACKAGE})")
            waiting = false
            return
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(launch)
        ChatLog.d("DeepSeek launched")
    }

    fun onResponseComplete(response: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            MainActivity.onAiResponse(response)
        }
        waiting = false
    }
}
