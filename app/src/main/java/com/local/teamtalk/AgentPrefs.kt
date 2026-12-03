package com.local.teamtalk

import android.content.Context

object AgentPrefs {
    private const val PREFS = "teamtalk_agents"
    private const val KEY = "enabled_agents"

    fun save(context: Context, names: Set<String>) {
        context.getSharedPreferences(PREFS, 0).edit().putStringSet(KEY, names).apply()
    }

    fun load(context: Context): Set<String> {
        return context.getSharedPreferences(PREFS, 0)
            .getStringSet(KEY, emptySet()) ?: emptySet()
    }

    /** 返回已启用且已安装的Agent列表，未安装的记日志跳过 */
    fun getAvailable(context: Context): List<AgentRegistry.Agent> {
        val enabled = load(context)
        return AgentRegistry.ALL.filter { it.name in enabled }.mapNotNull { agent ->
            val pkg = AgentRegistry.getActivePackage(context, agent)
            if (pkg == null) {
                ChatLog.d("Agent ${agent.name}: 未安装，跳过")
                null
            } else {
                ChatLog.d("Agent ${agent.name}: active pkg=$pkg")
                agent
            }
        }
    }
}
