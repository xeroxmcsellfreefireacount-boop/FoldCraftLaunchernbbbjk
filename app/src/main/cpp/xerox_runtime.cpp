#include <jni.h>
#include <android/log.h>
#include <EGL/egl.h>
#include <GLES2/gl2.h>
#include <vulkan/vulkan.h>
#include <vector>
#include <sys/types.h>
#include <sys/wait.h>
#include <sys/stat.h>
#include <unistd.h>
#include <fcntl.h>
#include <errno.h>
#include <string>
#include <sstream>
#include <cstring>
#include <cstdlib>
#include <cstdio>

#define LOG_TAG "XEROX-Runtime"

static std::string jstr(JNIEnv *env, jstring value) {
    if (!value) return {};
    const char *chars = env->GetStringUTFChars(value, nullptr);
    std::string result = chars ? chars : "";
    if (chars) env->ReleaseStringUTFChars(value, chars);
    return result;
}

static bool executable(const std::string &path) {
    return !path.empty() && access(path.c_str(), X_OK) == 0;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_xerox_os_XeroxRuntime_nativeInspectDevice(JNIEnv *env, jobject) {
    const char *vendor = "unknown", *renderer = "unknown", *version = "unknown";
    EGLDisplay display = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    EGLint major = 0, minor = 0;
    EGLContext context = EGL_NO_CONTEXT;
    EGLSurface surface = EGL_NO_SURFACE;
    if (display != EGL_NO_DISPLAY && eglInitialize(display, &major, &minor)) {
        const EGLint configAttrs[] = { EGL_SURFACE_TYPE, EGL_PBUFFER_BIT, EGL_RENDERABLE_TYPE, EGL_OPENGL_ES2_BIT, EGL_NONE };
        EGLConfig config; EGLint count = 0;
        if (eglChooseConfig(display, configAttrs, &config, 1, &count) && count > 0) {
            const EGLint pbufferAttrs[] = { EGL_WIDTH, 1, EGL_HEIGHT, 1, EGL_NONE };
            surface = eglCreatePbufferSurface(display, config, pbufferAttrs);
            const EGLint contextAttrs[] = { EGL_CONTEXT_CLIENT_VERSION, 2, EGL_NONE };
            context = eglCreateContext(display, config, EGL_NO_CONTEXT, contextAttrs);
            if (surface != EGL_NO_SURFACE && context != EGL_NO_CONTEXT && eglMakeCurrent(display, surface, surface, context)) {
                const GLubyte *v = glGetString(GL_VENDOR);
                const GLubyte *r = glGetString(GL_RENDERER);
                const GLubyte *ver = glGetString(GL_VERSION);
                if (v) vendor = reinterpret_cast<const char *>(v);
                if (r) renderer = reinterpret_cast<const char *>(r);
                if (ver) version = reinterpret_cast<const char *>(ver);
            }
        }
    }
    // Probe the Android system Vulkan ICD. This reports capability only; it does not
    // install a replacement driver or claim that a Windows game renderer is working.
    bool vkAvailable = false;
    uint32_t vkApi = 0, vendorId = 0, deviceId = 0;
    std::string vkDevice = "unavailable", vkError = "";
    VkInstance instance = VK_NULL_HANDLE;
    VkApplicationInfo appInfo{}; appInfo.sType = VK_STRUCTURE_TYPE_APPLICATION_INFO;
    appInfo.pApplicationName = "XEROX Gaming Hub"; appInfo.apiVersion = VK_API_VERSION_1_0;
    VkInstanceCreateInfo createInfo{}; createInfo.sType = VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO;
    createInfo.pApplicationInfo = &appInfo;
    VkResult vr = vkCreateInstance(&createInfo, nullptr, &instance);
    if (vr == VK_SUCCESS) {
        uint32_t count = 0;
        if (vkEnumeratePhysicalDevices(instance, &count, nullptr) == VK_SUCCESS && count > 0) {
            std::vector<VkPhysicalDevice> devices(count);
            if (vkEnumeratePhysicalDevices(instance, &count, devices.data()) == VK_SUCCESS) {
                VkPhysicalDeviceProperties props{}; vkGetPhysicalDeviceProperties(devices[0], &props);
                vkAvailable = true; vkApi = props.apiVersion; vendorId = props.vendorID; deviceId = props.deviceID;
                vkDevice = props.deviceName ? props.deviceName : "unknown";
            }
        } else vkError = "No Vulkan physical device enumerated";
        vkDestroyInstance(instance, nullptr);
    } else vkError = "vkCreateInstance failed: " + std::to_string((int)vr);

    std::ostringstream out;
    out << "{\"abi\":\"" << (sizeof(void*) == 8 ? "64-bit" : "32-bit")
        << "\",\"egl\":\"" << major << "." << minor
        << "\",\"glVendor\":\"" << vendor << "\",\"glRenderer\":\"" << renderer
        << "\",\"glVersion\":\"" << version
        << "\",\"vulkanAvailable\":" << (vkAvailable ? "true" : "false")
        << ",\"vulkanApiVersion\":" << vkApi
        << ",\"vulkanVendorId\":" << vendorId
        << ",\"vulkanDeviceId\":" << deviceId
        << ",\"vulkanDeviceName\":\"" << vkDevice
        << "\",\"vulkanError\":\"" << vkError << "\"}";
    if (display != EGL_NO_DISPLAY) {
        if (context != EGL_NO_CONTEXT) eglDestroyContext(display, context);
        if (surface != EGL_NO_SURFACE) eglDestroySurface(display, surface);
        eglTerminate(display);
    }
    return env->NewStringUTF(out.str().c_str());
}

extern "C" JNIEXPORT jint JNICALL
Java_com_xerox_os_XeroxRuntime_nativeLaunch(JNIEnv *env, jobject,
        jstring box64J, jstring wineJ, jstring exeJ, jstring prefixJ,
        jstring homeJ, jstring libsJ, jstring logJ) {
    const std::string box64 = jstr(env, box64J), wine = jstr(env, wineJ), exe = jstr(env, exeJ);
    const std::string prefix = jstr(env, prefixJ), home = jstr(env, homeJ);
    const std::string libs = jstr(env, libsJ), log = jstr(env, logJ);
    if (!executable(box64)) return -21;
    if (!executable(wine)) return -22;
    if (access(exe.c_str(), R_OK) != 0) return -23;
    pid_t pid = fork();
    if (pid < 0) return -errno;
    if (pid == 0) {
        int logFd = open(log.c_str(), O_WRONLY | O_CREAT | O_APPEND, 0600);
        if (logFd >= 0) { dup2(logFd, STDOUT_FILENO); dup2(logFd, STDERR_FILENO); close(logFd); }
        setenv("WINEPREFIX", prefix.c_str(), 1);
        setenv("HOME", home.c_str(), 1);
        setenv("TMPDIR", home.c_str(), 1);
        setenv("BOX64_NOBANNER", "1", 1);
        setenv("BOX64_DYNAREC", "1", 1);
        setenv("BOX64_NOBANNER", "1", 1);
        setenv("WINEDEBUG", "-all", 1);
        setenv("WINEARCH", "win64", 1);
        setenv("WINELOADER", wine.c_str(), 1);
        setenv("LD_LIBRARY_PATH", libs.c_str(), 1);
        setenv("BOX64_LD_LIBRARY_PATH", libs.c_str(), 1);
        setenv("PATH", (libs + ":/system/bin").c_str(), 1);
        const size_t slash = exe.find_last_of('/');
        if (slash != std::string::npos) chdir(exe.substr(0, slash).c_str());
        // Box64 is the native ARM64 translator; Wine and the Windows game are x86_64.
        // This only starts the process chain. It does not prove that the selected game works.
        char *const argv[] = { const_cast<char*>(box64.c_str()), const_cast<char*>(wine.c_str()), const_cast<char*>(exe.c_str()), nullptr };
        execv(box64.c_str(), argv);
        const char *msg = strerror(errno);
        dprintf(STDERR_FILENO, "XEROX exec failed: %s\n", msg);
        _exit(127);
    }
    __android_log_print(ANDROID_LOG_INFO, LOG_TAG, "Started compatibility process pid=%d", pid);
    return static_cast<jint>(pid);
}
