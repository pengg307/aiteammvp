package com.local.teamtalk

import android.content.Context
import android.content.Intent

object Dispatcher {
    private var waiting = false

    /**
     * 读取用户选中的Agent列表，取第一个已安装的发送。
     * 多Agent轮询后续版本再做，当前先保证单Agent链路稳定。
     */
    fun askDeepSeek(context: Context, question: String) {
        val svc = TalkAccessibilityService.instance
        if (svc == null) {
            ChatLog.d("ERROR: accessibility service not enabled")
            return
        }

        // 从AgentPrefs取选中的Agent；如果用户还没选过，默认用DeepSeek
        val enabled = AgentPrefs.load(context)
        val agent = if (enabled.isEmpty()) {
            AgentRegistry.ALL.first()  // 默认DeepSeek
        } else {
            AgentRegistry.ALL.firstOrNull { it.name in enabled } ?: AgentRegistry.ALL.first()
        }

        val pkg = AgentRegistry.getActivePackage(context, agent)
        if (pkg == null) {
            ChatLog.d("ERROR: ${agent.name} not installed (tried ${agent.packageName} + fallbacks)")
            return
        }
        ChatLog.d("Target agent: ${agent.name}, pkg=$pkg")

        ChatLog.d("Ask: ${question.take(30)}...")
        TalkAccessibilityService.targetText = question
        TalkAccessibilityService.targetPackage = pkg
        TalkAccessibilityService.step = 1
        waiting = true

        val launch = context.packageManager.getLaunchIntentForPackage(pkg)
        if (launch == null) {
            ChatLog.d("ERROR: cannot launch $pkg")
            waiting = false
            return
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        launch.addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        context.startActivity(launch)
        ChatLog.d("${agent.name} launched")
    }

    fun onResponseComplete(response: String) {
        android.os.Handler(android.os.Looper.getMainLooper()).post {
            MainActivity.onAiResponse(response)
        }
        waiting = false
    }
}
