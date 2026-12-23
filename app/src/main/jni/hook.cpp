#include "hook.h"
#include <android/log.h>
#include <cstdint>
#include <cstring>
#include <sys/mman.h>
#include <unistd.h>
#include <cerrno>
#include <map>
#include <mutex>

#define TAG "FlutterTLSBypass"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

#define MAX_HOOK_SIZE 16

struct HookEntry {
    uint8_t originalBytes[MAX_HOOK_SIZE];
    size_t hookSize;
};

static std::mutex hookMutex;
static std::map<uintptr_t, HookEntry> hooks;

static void flushCache(void* addr, size_t size) {
#if defined(__aarch64__) || defined(__arm__)
    __builtin___clear_cache((char*)addr, (char*)addr + size);
#endif
}

static bool setMemoryRWX(void* addr, size_t size) {
    long pageSize = sysconf(_SC_PAGESIZE);
    uintptr_t pageStart = (uintptr_t)addr & ~(uintptr_t)(pageSize - 1);
    uintptr_t pageEnd = ((uintptr_t)addr + size + pageSize - 1) & ~(uintptr_t)(pageSize - 1);

    if (mprotect((void*)pageStart, pageEnd - pageStart, PROT_READ | PROT_WRITE | PROT_EXEC) == 0) {
        return true;
    }
    LOGE("mprotect RWX failed (errno=%d), trying RW", errno);
    return mprotect((void*)pageStart, pageEnd - pageStart, PROT_READ | PROT_WRITE) == 0;
}

static void setMemoryRX(void* addr, size_t size) {
    long pageSize = sysconf(_SC_PAGESIZE);
    uintptr_t pageStart = (uintptr_t)addr & ~(uintptr_t)(pageSize - 1);
    uintptr_t pageEnd = ((uintptr_t)addr + size + pageSize - 1) & ~(uintptr_t)(pageSize - 1);
    mprotect((void*)pageStart, pageEnd - pageStart, PROT_READ | PROT_EXEC);
}

int installHook(void* targetAddr, int retval) {
    std::lock_guard<std::mutex> lock(hookMutex);

    uintptr_t addr = (uintptr_t)targetAddr;
    if (hooks.count(addr)) {
        LOGI("Already hooked at 0x%lx", (unsigned long)addr);
        return 0;
    }

    uint8_t trampoline[MAX_HOOK_SIZE];
    size_t trampolineSize = 0;

#if defined(__aarch64__)
    // MOVZ W0, #retval
    uint32_t movz = 0x52800000u | (((uint32_t)retval & 0xFFFF) << 5);
    // RET
    uint32_t ret = 0xD65F03C0u;
    memcpy(trampoline, &movz, 4);
    memcpy(trampoline + 4, &ret, 4);
    trampolineSize = 8;

#elif defined(__arm__)
    // Thumb-2: MOVS R0, #retval (16-bit)
    uint16_t movs = (uint16_t)(0x2000 | (retval & 0xFF));
    // Thumb: BX LR (16-bit)
    uint16_t bxlr = 0x4770;
    memcpy(trampoline, &movs, 2);
    memcpy(trampoline + 2, &bxlr, 2);
    trampolineSize = 4;

#elif defined(__x86_64__)
    if (retval == 0) {
        trampoline[0] = 0x31; // XOR EAX, EAX
        trampoline[1] = 0xC0;
        trampoline[2] = 0xC3; // RET
        trampolineSize = 3;
    } else {
        trampoline[0] = 0xB8; // MOV EAX, imm32
        memcpy(trampoline + 1, &retval, 4);
        trampoline[5] = 0xC3; // RET
        trampolineSize = 6;
    }

#elif defined(__i386__)
    if (retval == 0) {
        trampoline[0] = 0x31;
        trampoline[1] = 0xC0;
        trampoline[2] = 0xC3;
        trampolineSize = 3;
    } else {
        trampoline[0] = 0xB8;
        memcpy(trampoline + 1, &retval, 4);
        trampoline[5] = 0xC3;
        trampolineSize = 6;
    }

#else
    LOGE("Unsupported architecture");
    return -1;
#endif

    if (!setMemoryRWX(targetAddr, trampolineSize)) {
        LOGE("Cannot make 0x%lx writable", (unsigned long)addr);
        return -2;
    }

    HookEntry entry;
    entry.hookSize = trampolineSize;
    memcpy(entry.originalBytes, targetAddr, trampolineSize);

    memcpy(targetAddr, trampoline, trampolineSize);
    flushCache(targetAddr, trampolineSize);
    setMemoryRX(targetAddr, trampolineSize);

    hooks[addr] = entry;
    LOGI("Hook installed at 0x%lx (%zu bytes, retval=%d)", (unsigned long)addr, trampolineSize, retval);
    return 0;
}

int removeHook(void* targetAddr) {
    std::lock_guard<std::mutex> lock(hookMutex);

    uintptr_t addr = (uintptr_t)targetAddr;
    auto it = hooks.find(addr);
    if (it == hooks.end()) return -1;

    HookEntry& entry = it->second;

    if (!setMemoryRWX(targetAddr, entry.hookSize)) {
        LOGE("Cannot make 0x%lx writable for unhook", (unsigned long)addr);
        return -2;
    }

    memcpy(targetAddr, entry.originalBytes, entry.hookSize);
    flushCache(targetAddr, entry.hookSize);
    setMemoryRX(targetAddr, entry.hookSize);

    hooks.erase(it);
    LOGI("Hook removed at 0x%lx", (unsigned long)addr);
    return 0;
}
