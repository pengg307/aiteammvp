package com.local.teamtalk

import android.util.Log
import java.text.SimpleDateFormat
import java.util.*

object ChatLog {
    private const val TAG = "TeamTalk"
    val lines = mutableListOf<String>()
    val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    @Synchronized
    fun d(msg: String) {
        val line = "[${fmt.format(Date())}] $msg"
        Log.d(TAG, msg)
        if (lines.size > 500) lines.removeAt(0)
        lines.add(line)
    }

    @Synchronized
    fun dump(): String = lines.joinToString("\n")
}
