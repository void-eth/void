#include <jni.h>
#include <android/log.h>
#include "pattern_matcher.h"
#include "memory_scanner.h"
#include "hook.h"

#define TAG "FlutterTLSBypass"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)

extern "C" {

JNIEXPORT jlong JNICALL
Java_io_github_void_1eth_voidtoolkit_tools_NativeBridge_findPatternInFile(
        JNIEnv *env, jobject, jstring filePath, jstring pattern) {
    const char *path = env->GetStringUTFChars(filePath, nullptr);
    const char *pat = env->GetStringUTFChars(pattern, nullptr);

    LOGD("Scanning file %s", path);

    Pattern compiled = compilePattern(pat);
    long result = scanFile(path, compiled);

    env->ReleaseStringUTFChars(filePath, path);
    env->ReleaseStringUTFChars(pattern, pat);
    return result;
}

JNIEXPORT jlong JNICALL
Java_io_github_void_1eth_voidtoolkit_tools_NativeBridge_findPatternInMemory(
        JNIEnv *env, jobject, jlong baseAddr, jlong size, jstring pattern) {
    const char *pat = env->GetStringUTFChars(pattern, nullptr);

    LOGD("Scanning memory 0x%lx size 0x%lx", (unsigned long)baseAddr, (unsigned long)size);

    Pattern compiled = compilePattern(pat);
    long result = scanMemory((const uint8_t*)baseAddr, (size_t)size, compiled);

    env->ReleaseStringUTFChars(pattern, pat);
    return result;
}

JNIEXPORT jlong JNICALL
Java_io_github_void_1eth_voidtoolkit_tools_NativeBridge_scanModuleForPattern(
        JNIEnv *env, jobject, jstring moduleName, jstring pattern) {
    const char *mod = env->GetStringUTFChars(moduleName, nullptr);
    const char *pat = env->GetStringUTFChars(pattern, nullptr);

    LOGI("Scanning module %s segments for pattern", mod);

    Pattern compiled = compilePattern(pat);
    long result = scanModuleSegments(mod, compiled);

    env->ReleaseStringUTFChars(moduleName, mod);
    env->ReleaseStringUTFChars(pattern, pat);
    return result;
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
