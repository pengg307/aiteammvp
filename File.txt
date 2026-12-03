package com.local.teamtalk

object AdapterFactory {
    // 按包名分发Adapter；当前所有App暂用DeepSeek的适配逻辑
    fun get(pkg: String): DeepSeekAdapter {
        ChatLog.d("AdapterFactory: adapter for $pkg")
        return DeepSeekAdapter
    }
}
