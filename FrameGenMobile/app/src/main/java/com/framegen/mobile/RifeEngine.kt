package com.framegen.mobile

import android.graphics.Bitmap

/**
 * JNI bridge for the RIFE ncnn Vulkan v4 engine.
 * The model directory must contain flownet.param and flownet.bin.
 */
class RifeEngine {
    external fun nativeInit(modelDirectory: String): String
    external fun nativeInterpolate(
        first: Bitmap,
        second: Bitmap,
        output: Bitmap,
        timestep: Float = 0.5f
    ): String
    external fun nativeShutdown()

    companion object {
        init {
            System.loadLibrary("rife_engine")
        }
    }
}
