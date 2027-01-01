#include <jni.h>
#include <android/log.h>
#include <vulkan/vulkan.h>
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <string>
#include <sstream>
#include <vector>
#include <algorithm>

#define LOG_TAG "PES2021PortV08"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

static std::string vulkanReport() {
    VkApplicationInfo app{};
    app.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    app.pApplicationName = "PES2021 PORT V0.11.0";
    app.applicationVersion = VK_MAKE_VERSION(0, 7, 0);
    app.pEngineName = "PESPortDeviceProbe";
    app.engineVersion = VK_MAKE_VERSION(0, 2, 0);
    app.apiVersion = VK_API_VERSION_1_0;

    VkInstanceCreateInfo ci{};
    ci.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    ci.pApplicationInfo = &app;

    VkInstance instance = VK_NULL_HANDLE;
    VkResult vr = vkCreateInstance(&ci, nullptr, &instance);
    if (vr != VK_SUCCESS) {
        std::ostringstream e;
        e << "Vulkan instance creation failed (VkResult " << vr << ").";
        return e.str();
    }

    uint32_t count = 0;
    vr = vkEnumeratePhysicalDevices(instance, &count, nullptr);
    if (vr != VK_SUCCESS || count == 0) {
        vkDestroyInstance(instance, nullptr);
        return "Vulkan instance created, but no physical GPU was enumerated.";
    }

    std::vector<VkPhysicalDevice> devices(count);
    vr = vkEnumeratePhysicalDevices(instance, &count, devices.data());
    if (vr != VK_SUCCESS) {
        vkDestroyInstance(instance, nullptr);
        return "Could not enumerate Vulkan physical devices.";
    }

    std::ostringstream out;
    out << "Vulkan is available. Physical devices: " << count << "\n";

    for (uint32_t i = 0; i < count; ++i) {
        VkPhysicalDeviceProperties p{};
        vkGetPhysicalDeviceProperties(devices[i], &p);

        VkPhysicalDeviceFeatures f{};
        vkGetPhysicalDeviceFeatures(devices[i], &f);

        uint32_t extCount = 0;
        vkEnumerateDeviceExtensionProperties(devices[i], nullptr, &extCount, nullptr);
        std::vector<VkExtensionProperties> exts(extCount);
        if (extCount > 0) {
            vkEnumerateDeviceExtensionProperties(devices[i], nullptr, &extCount, exts.data());
        }
        auto hasExtension = [&exts](const char* name) {
            return std::any_of(exts.begin(), exts.end(), [name](const VkExtensionProperties& e) {
                return std::string(e.extensionName) == name;
            });
        };
        const bool hasSwapchain = hasExtension(VK_KHR_SWAPCHAIN_EXTENSION_NAME);

        VkPhysicalDeviceMemoryProperties mem{};
        vkGetPhysicalDeviceMemoryProperties(devices[i], &mem);
        VkDeviceSize deviceLocalBytes = 0;
        for (uint32_t h = 0; h < mem.memoryHeapCount; ++h) {
            if ((mem.memoryHeaps[h].flags & VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) != 0) {
                deviceLocalBytes += mem.memoryHeaps[h].size;
            }
        }

        out << "\nGPU " << (i + 1) << ": " << p.deviceName;
        out << "\nVendor ID: 0x" << std::hex << p.vendorID
            << " | Device ID: 0x" << p.deviceID << std::dec;
        out << "\nVulkan API: " << VK_VERSION_MAJOR(p.apiVersion)
            << "." << VK_VERSION_MINOR(p.apiVersion)
            << "." << VK_VERSION_PATCH(p.apiVersion);
        out << "\nDriver version: " << p.driverVersion;
        out << "\nDevice type: " << p.deviceType;
        out << "\nDevice-local heap: " << (deviceLocalBytes / (1024 * 1024)) << " MiB";
        out << "\nKHR_swapchain advertised: " << (hasSwapchain ? "yes" : "no");
        out << "\nModern DXVK-related extension inventory (not a compatibility verdict):";
        const char* checkedExtensions[] = {
            "VK_EXT_depth_clip_enable",
            "VK_KHR_maintenance5",
            "VK_KHR_maintenance6",
            "VK_KHR_load_store_op_none",
            "VK_EXT_robustness2",
            "VK_EXT_transform_feedback",
            "VK_EXT_descriptor_indexing",
            "VK_EXT_memory_budget",
            "VK_KHR_timeline_semaphore"
        };
        for (const char* extensionName : checkedExtensions) {
            out << "\n  " << extensionName << ": "
                << (hasExtension(extensionName) ? "yes" : "no");
        }
        out << "\nGeometry shader: " << (f.geometryShader ? "yes" : "no");
        out << "\nTessellation shader: " << (f.tessellationShader ? "yes" : "no");
        out << "\nBC compression feature: " << (f.textureCompressionBC ? "yes" : "no");
        out << "\nDevice extensions: " << extCount;
    }

    vkDestroyInstance(instance, nullptr);
    return out.str();
}


static std::string openGlesReport() {
    std::ostringstream out;
    EGLDisplay display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (display == EGL_NO_DISPLAY) {
        out << "OpenGL ES: eglGetDisplay failed (0x" << std::hex << eglGetError() << ").";
        return out.str();
    }
    EGLint major = 0, minor = 0;
    if (eglInitialize(display, &major, &minor) != EGL_TRUE) {
        out << "OpenGL ES: eglInitialize failed (0x" << std::hex << eglGetError() << ").";
        return out.str();
    }
    const EGLint configAttrs[] = {
        EGL_SURFACE_TYPE, EGL_PBUFFER_BIT,
        EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT_KHR,
        EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8,
        EGL_NONE
    };
    EGLConfig config = nullptr;
    EGLint configCount = 0;
    if (eglChooseConfig(display, configAttrs, &config, 1, &configCount) != EGL_TRUE || configCount < 1) {
        out << "OpenGL ES: no EGL config for ES3/pbuffer (0x" << std::hex << eglGetError() << ").";
        eglTerminate(display);
        return out.str();
    }
    const EGLint surfaceAttrs[] = { EGL_WIDTH, 1, EGL_HEIGHT, 1, EGL_NONE };
    EGLSurface surface = eglCreatePbufferSurface(display, config, surfaceAttrs);
    if (surface == EGL_NO_SURFACE) {
        out << "OpenGL ES: pbuffer creation failed (0x" << std::hex << eglGetError() << ").";
        eglTerminate(display);
        return out.str();
    }
    const EGLint contextAttrs[] = { EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE };
    EGLContext context = eglCreateContext(display, config, EGL_NO_CONTEXT, contextAttrs);
    if (context == EGL_NO_CONTEXT) {
        out << "OpenGL ES: ES3 context creation failed (0x" << std::hex << eglGetError() << ").";
        eglDestroySurface(display, surface);
        eglTerminate(display);
        return out.str();
    }
    if (eglMakeCurrent(display, surface, surface, context) != EGL_TRUE) {
        out << "OpenGL ES: eglMakeCurrent failed (0x" << std::hex << eglGetError() << ").";
    } else {
        const auto safeString = [](GLenum name) -> const char* {
            const GLubyte* value = glGetString(name);
            return value ? reinterpret_cast<const char*>(value) : "unavailable";
        };
        out << "OpenGL ES context created. EGL " << major << "." << minor;
        out << "\nGL_VENDOR: " << safeString(GL_VENDOR);
        out << "\nGL_RENDERER: " << safeString(GL_RENDERER);
        out << "\nGL_VERSION: " << safeString(GL_VERSION);
        out << "\nGLSL_VERSION: " << safeString(GL_SHADING_LANGUAGE_VERSION);
        GLint maxTexture = 0;
        glGetIntegerv(GL_MAX_TEXTURE_SIZE, &maxTexture);
        out << "\nMax texture size: " << maxTexture;
    }
    eglMakeCurrent(display, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    eglDestroyContext(display, context);
    eglDestroySurface(display, surface);
    eglTerminate(display);
    return out.str();
}

extern "C"
JNIEXPORT jstring JNICALL
Java_com_pes2021_port_MainActivity_nativeVulkanReport(JNIEnv* env, jobject) {
    const std::string report = vulkanReport() + "\n\n[OPENGL ES / EGL]\n" + openGlesReport();
    return env->NewStringUTF(report.c_str());
}
