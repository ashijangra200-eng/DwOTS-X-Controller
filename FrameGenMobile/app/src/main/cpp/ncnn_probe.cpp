#include <jni.h>
#include <string>
#include <ncnn/gpu.h>

extern "C" JNIEXPORT jstring JNICALL
Java_com_framegen_mobile_NcnnProbe_nativeProbe(JNIEnv* env, jobject /* thiz */) {
#if NCNN_VULKAN
    const int init_result = ncnn::create_gpu_instance();
    if (init_result != 0) {
        const std::string msg = "ncnn Vulkan initialization failed (code " + std::to_string(init_result) + ")";
        return env->NewStringUTF(msg.c_str());
    }

    const int count = ncnn::get_gpu_count();
    std::string msg;
    if (count > 0) {
        const ncnn::GpuInfo& info = ncnn::get_gpu_info(0);
        msg = std::string("ncnn Vulkan ready: ") + info.device_name() +
              " | GPUs: " + std::to_string(count) +
              " | compute queues: " + std::to_string(info.compute_queue_count());
    } else {
        msg = "ncnn loaded, but no Vulkan compute GPU was enumerated.";
    }
    ncnn::destroy_gpu_instance();
    return env->NewStringUTF(msg.c_str());
#else
    return env->NewStringUTF("ncnn was built without Vulkan support.");
#endif
}
