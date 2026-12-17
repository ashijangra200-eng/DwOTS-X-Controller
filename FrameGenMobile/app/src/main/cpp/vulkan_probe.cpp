#include <jni.h>
#include <vulkan/vulkan.h>
#include <sstream>
#include <vector>
#include <string>
#include <algorithm>

static std::string versionString(uint32_t v) {
    std::ostringstream s;
    s << VK_VERSION_MAJOR(v) << "." << VK_VERSION_MINOR(v) << "." << VK_VERSION_PATCH(v);
    return s.str();
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_framegen_mobile_VulkanProbe_nativeProbe(JNIEnv* env, jobject /* thiz */) {
    VkApplicationInfo app{VK_STRUCTURE_TYPE_APPLICATION_INFO};
    app.pApplicationName = "FrameGen Mobile";
    app.applicationVersion = 1;
    app.pEngineName = "FrameGen Vulkan Diagnostic";
    app.engineVersion = 1;
    app.apiVersion = VK_API_VERSION_1_0;

    VkInstanceCreateInfo ici{VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO};
    ici.pApplicationInfo = &app;
    VkInstance instance = VK_NULL_HANDLE;
    VkResult result = vkCreateInstance(&ici, nullptr, &instance);
    if (result != VK_SUCCESS) {
        std::string msg = "vkCreateInstance failed (VkResult " + std::to_string(result) + ")";
        return env->NewStringUTF(msg.c_str());
    }

    uint32_t count = 0;
    result = vkEnumeratePhysicalDevices(instance, &count, nullptr);
    if (result != VK_SUCCESS || count == 0) {
        vkDestroyInstance(instance, nullptr);
        return env->NewStringUTF("Vulkan loader found no physical GPU device.");
    }
    std::vector<VkPhysicalDevice> devices(count);
    vkEnumeratePhysicalDevices(instance, &count, devices.data());

    std::ostringstream out;
    out << "Vulkan physical devices: " << count << "\\n";
    for (uint32_t i = 0; i < count; ++i) {
        VkPhysicalDeviceProperties props{};
        vkGetPhysicalDeviceProperties(devices[i], &props);

        uint32_t qCount = 0;
        vkGetPhysicalDeviceQueueFamilyProperties(devices[i], &qCount, nullptr);
        std::vector<VkQueueFamilyProperties> queues(qCount);
        vkGetPhysicalDeviceQueueFamilyProperties(devices[i], &qCount, queues.data());
        bool compute = false;
        bool graphics = false;
        for (const auto& q : queues) {
            compute |= (q.queueFlags & VK_QUEUE_COMPUTE_BIT) != 0;
            graphics |= (q.queueFlags & VK_QUEUE_GRAPHICS_BIT) != 0;
        }

        uint32_t extCount = 0;
        vkEnumerateDeviceExtensionProperties(devices[i], nullptr, &extCount, nullptr);
        std::vector<VkExtensionProperties> exts(extCount);
        vkEnumerateDeviceExtensionProperties(devices[i], nullptr, &extCount, exts.data());
        auto hasExt = [&](const char* name) {
            return std::any_of(exts.begin(), exts.end(), [&](const VkExtensionProperties& e) {
                return std::string(e.extensionName) == name;
            });
        };

        bool float16 = false;
        if (props.apiVersion >= VK_API_VERSION_1_1 || hasExt(VK_KHR_GET_PHYSICAL_DEVICE_PROPERTIES_2_EXTENSION_NAME)) {
            auto getFeatures2 = reinterpret_cast<PFN_vkGetPhysicalDeviceFeatures2>(
                vkGetInstanceProcAddr(instance, "vkGetPhysicalDeviceFeatures2"));
            if (!getFeatures2) {
                getFeatures2 = reinterpret_cast<PFN_vkGetPhysicalDeviceFeatures2>(
                    vkGetInstanceProcAddr(instance, "vkGetPhysicalDeviceFeatures2KHR"));
            }
            if (getFeatures2 && hasExt(VK_KHR_SHADER_FLOAT16_INT8_EXTENSION_NAME)) {
                VkPhysicalDeviceShaderFloat16Int8Features f16{
                    VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_SHADER_FLOAT16_INT8_FEATURES};
                VkPhysicalDeviceFeatures2 f2{VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_FEATURES_2};
                f2.pNext = &f16;
                getFeatures2(devices[i], &f2);
                float16 = f16.shaderFloat16 == VK_TRUE;
            }
        }

        if (i) out << "\\n";
        out << "GPU " << (i + 1) << ": " << props.deviceName
            << "\\nVulkan API: " << versionString(props.apiVersion)
            << "\\nDriver version: " << props.driverVersion
            << "\\nGraphics queue: " << (graphics ? "YES" : "NO")
            << "\\nCompute queue: " << (compute ? "YES" : "NO")
            << "\\nFP16 shader feature: " << (float16 ? "YES" : "NO / not exposed")
            << "\\nKHR 16-bit storage: " << (hasExt(VK_KHR_16BIT_STORAGE_EXTENSION_NAME) ? "YES" : "NO")
            << "\\nDevice extensions: " << extCount;
    }
    vkDestroyInstance(instance, nullptr);
    std::string text = out.str();
    return env->NewStringUTF(text.c_str());
}
