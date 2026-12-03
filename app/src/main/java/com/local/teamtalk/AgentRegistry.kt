package com.local.teamtalk

import android.content.Context
import android.content.pm.PackageManager

object AgentRegistry {

    data class Agent(
        val name: String,                    // 显示名称
        val packageName: String,             // 主包名
        val fallbackPackages: List<String> = emptyList(), // 备用包名列表（按优先级）
        val enabled: Boolean = false
    )

    // 所有支持的Agent及其包名配置
    val ALL = listOf(
        Agent(
            name = "DeepSeek",
            packageName = "com.deepseek.chat",
            fallbackPackages = listOf("com.deepseek.chat.lite")
        ),
        Agent(
            name = "豆包",
            packageName = "com.larus.nova",
            fallbackPackages = listOf("com.larus.nova.lite")
        ),
        Agent(
            name = "Kimi",
            packageName = "com.moonshot.kimi",
            fallbackPackages = listOf("com.moonshot.kimivv", "com.moonshot.app")
        ),
        Agent(
            name = "腾讯元宝",
            packageName = "com.tencent.hunyuan.app.chat",
            fallbackPackages = listOf("com.tencent.hunyuan")
        ),
        Agent(
            name = "通义千问",
            packageName = "com.ali.tongwanxiao",  // 需实测验证
            fallbackPackages = listOf("com.alibaba.wireless", "com.ali.wireless")
        ),
        Agent(
            name = "智谱清言",
            packageName = "com.zhipu.ai.chat",    // 需实测验证
            fallbackPackages = listOf("com.zhipu.chat", "com.zhipu.ai")
        )
    )

    private const val PREFS_NAME = "teamtalk_agents"
    private const val KEY_ENABLED = "enabled_agents"
    private const val KEY_ACTIVE_PACKAGE = "active_package_"

    /**
     * 获取指定Agent当前实际激活的包名
     * 优先返回主包名，如果未安装则尝试备用包名
     */
    fun getActivePackage(context: Context, agent: Agent): String? {
        val pm = context.packageManager
        
        // 1. 先尝试主包名
        if (isPackageInstalled(pm, agent.packageName)) {
            return agent.packageName
        }
        
        // 2. 依次尝试备用包名
        for (fallback in agent.fallbackPackages) {
            if (isPackageInstalled(pm, fallback)) {
                return fallback
            }
        }
        
        // 3. 所有包名都未安装
        return null
    }

    /**
     * 检查包是否已安装
     */
    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return try {
            pm.getPackageInfo(packageName, PackageManager.GET_ACTIVITIES)
            true
        } catch (e: PackageManager.NameNotFoundException) {
            false
        }
    }

    /**
     * 获取所有已启用的Agent及其激活包名
     * 返回: List<Pair<Agent, String?>> 其中String是实际激活的包名
     */
    fun getEnabledWithActivePackages(context: Context): List<Pair<Agent, String?>> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val enabledNames = prefs.getStringSet(KEY_ENABLED, emptySet()) ?: emptySet()
        
        return ALL.filter { it.name in enabledNames }.map { agent ->
            agent to getActivePackage(context, agent)
        }
    }

    /**
     * 检测包名异常（主包名失效但备用包名可用）
     * 返回需要预警的Agent列表
     */
    fun detectPackageIssues(context: Context): List<Pair<Agent, String>> {
        val pm = context.packageManager
        val issues = mutableListOf<Pair<Agent, String>>()
        
        for (agent in ALL) {
            val active = getActivePackage(context, agent)
            if (active == null) {
                issues.add(agent to "所有包名均未安装")
            } else if (active != agent.packageName) {
                // 主包名失效，正在使用备用包名
                issues.add(agent to "主包名失效，正在使用备用包名: $active")
            }
        }
        return issues
    }

    /**
     * 保存启用的Agent列表
     */
    fun setEnabledAgents(context: Context, enabledNames: Set<String>) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putStringSet(KEY_ENABLED, enabledNames)
            .apply()
    }

    /**
     * 获取启用的Agent列表
     */
    fun getEnabledAgents(context: Context): Set<String> {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_ENABLED, emptySet()) ?: emptySet()
    }
}
