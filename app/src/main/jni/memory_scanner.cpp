#include "memory_scanner.h"
#include <android/log.h>
#include <cstdio>
#include <cstring>
#include <sys/mman.h>
#include <sys/stat.h>
#include <fcntl.h>
#include <unistd.h>
#include <cerrno>
#include <dlfcn.h>
#include <link.h>
#include <vector>
#include <signal.h>
#include <setjmp.h>

#define TAG "FlutterTLSBypass"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)

long scanMemory(const uint8_t* base, size_t size, const Pattern& pattern) {
    if (pattern.bytes.empty() || size < pattern.bytes.size()) {
        return -1;
    }

    size_t limit = size - pattern.bytes.size();
    for (size_t i = 0; i <= limit; i++) {
        if (matchPattern(base + i, pattern)) {
            LOGD("Pattern match at offset 0x%lx", (unsigned long)i);
            return (long)i;
        }
    }
    return -1;
}

long scanFile(const char* filePath, const Pattern& pattern) {
    int fd = open(filePath, O_RDONLY);
    if (fd < 0) {
        LOGE("Cannot open %s: errno=%d", filePath, errno);
        return -1;
    }

    struct stat st;
    if (fstat(fd, &st) < 0) {
        LOGE("Cannot stat %s", filePath);
        close(fd);
        return -1;
    }

    size_t fileSize = (size_t)st.st_size;
    if (fileSize == 0) {
        close(fd);
        return -1;
    }

    void* mapped = mmap(nullptr, fileSize, PROT_READ, MAP_PRIVATE, fd, 0);
    close(fd);

    if (mapped == MAP_FAILED) {
        LOGE("Cannot mmap %s: errno=%d", filePath, errno);
        return -1;
    }

    long result = scanMemory((const uint8_t*)mapped, fileSize, pattern);
    munmap(mapped, fileSize);
    return result;
}

struct ModuleSegment {
    unsigned long base;
    unsigned long size;
    uint32_t flags; // PF_R, PF_W, PF_X
};

struct ModuleInfo {
    unsigned long base;
    std::vector<ModuleSegment> segments;
    bool found;
};

struct PhdrCallbackData {
    const char* moduleName;
    ModuleInfo info;
};

static int phdrCallback(struct dl_phdr_info* info, size_t, void* data) {
    auto* cbd = (PhdrCallbackData*)data;
    const char* name = info->dlpi_name;

    if (name && strstr(name, cbd->moduleName)) {
        cbd->info.base = (unsigned long)info->dlpi_addr;
        cbd->info.found = true;

        for (int i = 0; i < info->dlpi_phnum; i++) {
            if (info->dlpi_phdr[i].p_type == PT_LOAD) {
                ModuleSegment seg;
                seg.base = (unsigned long)info->dlpi_addr + info->dlpi_phdr[i].p_vaddr;
                seg.size = info->dlpi_phdr[i].p_memsz;
                seg.flags = info->dlpi_phdr[i].p_flags;
                cbd->info.segments.push_back(seg);
                LOGD("  LOAD seg: 0x%lx size=0x%lx flags=%c%c%c",
                     seg.base, seg.size,
                     (seg.flags & PF_R) ? 'R' : '-',
                     (seg.flags & PF_W) ? 'W' : '-',
                     (seg.flags & PF_X) ? 'X' : '-');
            }
        }

        LOGI("dl_iterate: %s base=0x%lx segs=%zu", name, cbd->info.base,
             cbd->info.segments.size());
        return 1;
    }
    return 0;
}

// Scan only readable executable segments of a module
long scanModuleSegments(const char* moduleName, const Pattern& pattern) {
    PhdrCallbackData data;
    data.moduleName = moduleName;
    data.info.base = 0;
    data.info.found = false;

    dl_iterate_phdr(phdrCallback, &data);

    if (!data.info.found) {
        return -1;
    }

    // Scan each readable segment (R+X segments contain code)
    for (auto& seg : data.info.segments) {
        if (!(seg.flags & PF_R)) continue; // skip non-readable

        LOGD("Scanning segment 0x%lx size 0x%lx", seg.base, seg.size);
        long result = scanMemory((const uint8_t*)seg.base, seg.size, pattern);
        if (result >= 0) {
            // Return offset from module base
            return (long)(seg.base - data.info.base) + result;
        }
    }

    return -1;
}

long getModuleBase(const char* moduleName) {
    PhdrCallbackData data;
    data.moduleName = moduleName;
    data.info.base = 0;
    data.info.found = false;

    dl_iterate_phdr(phdrCallback, &data);

    if (data.info.found) {
        return (long)data.info.base;
    }

    // Fallback: /proc/self/maps
    FILE* fp = fopen("/proc/self/maps", "r");
    if (!fp) return 0;

    char line[512];
    while (fgets(line, sizeof(line), fp)) {
        if (strstr(line, moduleName) == nullptr) continue;
        if (strstr(line, "r-xp") != nullptr || strstr(line, "r--p") != nullptr) {
            unsigned long start = 0;
            if (sscanf(line, "%lx-", &start) == 1) {
                fclose(fp);
                return (long)start;
            }
        }
    }
    fclose(fp);
    return 0;
}

long getModuleSize(const char* moduleName) {
    PhdrCallbackData data;
    data.moduleName = moduleName;
    data.info.base = 0;
    data.info.found = false;

    dl_iterate_phdr(phdrCallback, &data);

    if (data.info.found && !data.info.segments.empty()) {
        unsigned long maxEnd = 0;
        for (auto& seg : data.info.segments) {
            unsigned long end = (seg.base - data.info.base) + seg.size;
            if (end > maxEnd) maxEnd = end;
        }
        return (long)maxEnd;
    }
    return 0;
}
