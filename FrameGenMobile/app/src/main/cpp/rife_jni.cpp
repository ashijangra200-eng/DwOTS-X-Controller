#include <jni.h>
#include <android/bitmap.h>
#include <android/log.h>
#include <cstdio>
#include <memory>
#include <mutex>
#include <string>

#include "rife.h"
#include "gpu.h"

namespace {
std::mutex g_mutex;
std::unique_ptr<RIFE> g_rife;
bool g_gpu_ready = false;

bool exists(const std::string& path) {
    FILE* fp = std::fopen(path.c_str(), "rb");
    if (!fp) return false;
    std::fclose(fp);
    return true;
}
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_framegen_mobile_RifeEngine_nativeInit(JNIEnv* env, jobject, jstring model_dir) {
    const char* dir_chars = env->GetStringUTFChars(model_dir, nullptr);
    if (!dir_chars) return env->NewStringUTF("Could not read model directory.");
    const std::string dir(dir_chars);
    env->ReleaseStringUTFChars(model_dir, dir_chars);

    std::lock_guard<std::mutex> guard(g_mutex);
    if (!exists(dir + "/flownet.param") || !exists(dir + "/flownet.bin")) {
        return env->NewStringUTF("RIFE model missing. Expected flownet.param and flownet.bin in the model folder.");
    }
    if (!g_gpu_ready) {
        const int rc = ncnn::create_gpu_instance();
        if (rc != 0 || ncnn::get_gpu_count() < 1) {
            return env->NewStringUTF("ncnn Vulkan GPU initialization failed.");
        }
        g_gpu_ready = true;
    }
    g_rife.reset(new RIFE(0, false, false, false, 2, false, true));
    const int rc = g_rife->load(dir);
    if (rc != 0) {
        g_rife.reset();
        return env->NewStringUTF("RIFE model load failed.");
    }
    return env->NewStringUTF("RIFE v4 engine loaded on the Vulkan GPU.");
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_framegen_mobile_RifeEngine_nativeInterpolate(JNIEnv* env, jobject,
        jobject bitmap0, jobject bitmap1, jobject output, jfloat timestep) {
    std::lock_guard<std::mutex> guard(g_mutex);
    if (!g_rife) return env->NewStringUTF("Load a RIFE model before interpolation.");

    AndroidBitmapInfo a{}, b{}, out{};
    if (AndroidBitmap_getInfo(env, bitmap0, &a) != ANDROID_BITMAP_RESULT_SUCCESS ||
        AndroidBitmap_getInfo(env, bitmap1, &b) != ANDROID_BITMAP_RESULT_SUCCESS ||
        AndroidBitmap_getInfo(env, output, &out) != ANDROID_BITMAP_RESULT_SUCCESS) {
        return env->NewStringUTF("Could not read bitmap information.");
    }
    if (a.format != ANDROID_BITMAP_FORMAT_RGBA_8888 ||
        b.format != ANDROID_BITMAP_FORMAT_RGBA_8888 ||
        out.format != ANDROID_BITMAP_FORMAT_RGBA_8888 ||
        a.width != b.width || a.height != b.height ||
        out.width != a.width || out.height != a.height) {
        return env->NewStringUTF("Input and output must be same-size RGBA_8888 bitmaps.");
    }

    void *pa = nullptr, *pb = nullptr, *po = nullptr;
    if (AndroidBitmap_lockPixels(env, bitmap0, &pa) != ANDROID_BITMAP_RESULT_SUCCESS)
        return env->NewStringUTF("Could not lock first input bitmap.");
    if (AndroidBitmap_lockPixels(env, bitmap1, &pb) != ANDROID_BITMAP_RESULT_SUCCESS) {
        AndroidBitmap_unlockPixels(env, bitmap0);
        return env->NewStringUTF("Could not lock second input bitmap.");
    }
    if (AndroidBitmap_lockPixels(env, output, &po) != ANDROID_BITMAP_RESULT_SUCCESS) {
        AndroidBitmap_unlockPixels(env, bitmap1);
        AndroidBitmap_unlockPixels(env, bitmap0);
        return env->NewStringUTF("Could not lock output bitmap.");
    }

    ncnn::Mat in0 = ncnn::Mat::from_pixels((const unsigned char*)pa, ncnn::Mat::PIXEL_RGBA2RGB,
                                            a.width, a.height, a.stride);
    ncnn::Mat in1 = ncnn::Mat::from_pixels((const unsigned char*)pb, ncnn::Mat::PIXEL_RGBA2RGB,
                                            b.width, b.height, b.stride);
    ncnn::Mat result;
    const int rc = g_rife->process(in0, in1, timestep, result);
    if (rc == 0 && !result.empty()) {
        result.to_pixels((unsigned char*)po, ncnn::Mat::PIXEL_RGB2RGBA, out.stride);
    }

    AndroidBitmap_unlockPixels(env, output);
    AndroidBitmap_unlockPixels(env, bitmap1);
    AndroidBitmap_unlockPixels(env, bitmap0);
    return env->NewStringUTF((rc == 0 && !result.empty())
        ? "Interpolated frame generated successfully."
        : "RIFE inference failed; check model compatibility and device memory.");
}

extern "C" JNIEXPORT void JNICALL
Java_com_framegen_mobile_RifeEngine_nativeShutdown(JNIEnv*, jobject) {
    std::lock_guard<std::mutex> guard(g_mutex);
    g_rife.reset();
    if (g_gpu_ready) {
        ncnn::destroy_gpu_instance();
        g_gpu_ready = false;
    }
}
