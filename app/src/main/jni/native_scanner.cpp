#include <jni.h>
#include <android/log.h>
#include "pattern_matcher.h"
#include "memory_scanner.h"
#include "hook.h"

#define TAG "Void"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)

extern "C" {

JNIEXPORT jint JNICALL
Java_io_github_void_1eth_voidtoolkit_tools_NativeBridge_hookFlutterCert(
        JNIEnv *, jobject) {
    return findAndHookX509Verify("libflutter.so");
}

JNIEXPORT jint JNICALL
Java_io_github_void_1eth_voidtoolkit_tools_NativeBridge_hookFunction(
        JNIEnv *, jobject, jlong targetAddr, jint retval) {
    return installHook((void*)targetAddr, retval);
}

JNIEXPORT jint JNICALL
Java_io_github_void_1eth_voidtoolkit_tools_NativeBridge_unhookFunction(
        JNIEnv *, jobject, jlong targetAddr) {
    return removeHook((void*)targetAddr);
}

JNIEXPORT jlong JNICALL
Java_io_github_void_1eth_voidtoolkit_tools_NativeBridge_getModuleBase(
        JNIEnv *env, jobject, jstring moduleName) {
    const char *name = env->GetStringUTFChars(moduleName, nullptr);
    long base = getModuleBase(name);
    env->ReleaseStringUTFChars(moduleName, name);
    return base;
}

JNIEXPORT jlong JNICALL
Java_io_github_void_1eth_voidtoolkit_tools_NativeBridge_getModuleSize(
        JNIEnv *env, jobject, jstring moduleName) {
    const char *name = env->GetStringUTFChars(moduleName, nullptr);
    long size = getModuleSize(name);
    env->ReleaseStringUTFChars(moduleName, name);
    return size;
}

} // extern "C"
