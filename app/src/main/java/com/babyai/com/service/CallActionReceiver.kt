package com.babyai.com.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.babyai.com.voice.VoiceAssistantEngine

/** Only immutable, app-owned PiP actions can reach this private receiver. */
class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (com.babyai.com.core.JarvisPolicy.asleep(context)) return
        if (!McpState.isInLiveCall.value) return
        val engine = VoiceAssistantEngine.getShared(context.applicationContext).second
        when (intent.action) {
            "com.babyai.com.MUTE" -> engine.toggleCallMute()
            "com.babyai.com.END" -> engine.endLiveCall()
        }
    }
}
