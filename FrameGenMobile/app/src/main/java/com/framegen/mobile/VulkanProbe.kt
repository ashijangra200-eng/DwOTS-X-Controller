package com.framegen.mobile

/** Loads a small JNI probe that queries the device's actual Vulkan implementation. */
object VulkanProbe {
    fun run(): String = try {
        System.loadLibrary("vulkan_probe")
        nativeProbe()
    } catch (t: Throwable) {
        "Native Vulkan probe unavailable: ${t.javaClass.simpleName}: ${t.message ?: "unknown error"}"
    }

    private external fun nativeProbe(): String
}
