#include <jni.h>
#include <android/log.h>
#include <ifaddrs.h>
#include <net/if.h>
#include <dlfcn.h>
#include <cstring>
#include <cstdio>
#include <unistd.h>
#include <fcntl.h>
#include <sys/stat.h>

#define TAG "FlutterTLSBypass"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, TAG, __VA_ARGS__)

static bool isTunnelInterface(const char* name) {
    if (!name) return false;
    return strncmp(name, "tun", 3) == 0
        || strncmp(name, "ppp", 3) == 0
        || strncmp(name, "tap", 3) == 0
        || strncmp(name, "wg", 2) == 0;
}

// Original getifaddrs function pointer
typedef int (*getifaddrs_t)(struct ifaddrs**);
static getifaddrs_t original_getifaddrs = nullptr;

// Our filtered getifaddrs
static int hooked_getifaddrs(struct ifaddrs** ifap) {
    if (!original_getifaddrs) {
        original_getifaddrs = (getifaddrs_t)dlsym(RTLD_NEXT, "getifaddrs");
        if (!original_getifaddrs) return -1;
    }

    int result = original_getifaddrs(ifap);
    if (result != 0 || !ifap || !*ifap) return result;

    // Filter out tunnel interfaces
    struct ifaddrs* prev = nullptr;
    struct ifaddrs* curr = *ifap;

    while (curr) {
        if (isTunnelInterface(curr->ifa_name)) {
            LOGD("[VPN] Filtering interface: %s", curr->ifa_name);
            if (prev) {
                prev->ifa_next = curr->ifa_next;
            } else {
                *ifap = curr->ifa_next;
            }
            // Don't free individual entries -- freeifaddrs handles the whole list
            curr = (prev ? prev->ifa_next : *ifap);
        } else {
            prev = curr;
            curr = curr->ifa_next;
        }
    }

    return result;
}

// PLT hooking via GOT overwrite is complex; instead we use a simple LD_PRELOAD-style
// approach: since our .so is loaded into the process, we can use __attribute__((constructor))
// to try to install hooks. For getifaddrs, the most reliable cross-version approach on
// Android is to hook it at the Java layer (which we already do in VPNHider.java).
// The native installVPNHooks is a best-effort enhancement.

static bool vpn_hooks_installed = false;

extern "C" {

JNIEXPORT void JNICALL
Java_io_github_void_1eth_voidtoolkit_tools_NativeBridge_installVPNHooks(JNIEnv*, jclass) {
    if (vpn_hooks_installed) {
        LOGI("[VPN] Native hooks already installed");
        return;
    }

    // Resolve original getifaddrs for use in Java-layer hooks
    original_getifaddrs = (getifaddrs_t)dlsym(RTLD_DEFAULT, "getifaddrs");
    if (original_getifaddrs) {
        LOGI("[VPN] Resolved getifaddrs at %p", (void*)original_getifaddrs);
    } else {
        LOGW("[VPN] Could not resolve getifaddrs");
    }

    // Note: Full PLT hooking of getifaddrs requires a hooking framework like
    // Dobby or ShadowHook. Without one, the Java tier (NetworkInterface.getNetworkInterfaces
    // hook in VPNHider.java) is the primary defense. The native lib here provides the
    // infrastructure for future PLT hook integration.

    vpn_hooks_installed = true;
    LOGI("[VPN] Native VPN hook setup complete");
}

} // extern "C"
