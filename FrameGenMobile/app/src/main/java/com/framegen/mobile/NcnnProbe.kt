package com.framegen.mobile

/** Verifies that the bundled ncnn Vulkan runtime can initialize on this device. */
object NcnnProbe {
    fun run(): String = try {
        System.loadLibrary("ncnn_probe")
        nativeProbe()
    } catch (t: Throwable) {
        "ncnn Vulkan probe unavailable: ${t.javaClass.simpleName}: ${t.message ?: "unknown error"}"
    }

    private external fun nativeProbe(): String
}
