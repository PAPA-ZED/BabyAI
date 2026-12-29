package com.babyai.com.brain

/**
 * VoiceLite flavor loads the verified read-only Google Maven liblitertlm_jni.so extract when enabled.
 */
internal object NativeRuntimeLoader {
    fun loadDownloaded(path: String) {
        System.load(path)
    }
}
