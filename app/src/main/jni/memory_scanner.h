#ifndef MEMORY_SCANNER_H
#define MEMORY_SCANNER_H

#include "pattern_matcher.h"
#include <cstddef>

long scanMemory(const uint8_t* base, size_t size, const Pattern& pattern);
long scanFile(const char* filePath, const Pattern& pattern);
long scanModuleSegments(const char* moduleName, const Pattern& pattern);
long getModuleBase(const char* moduleName);
long getModuleSize(const char* moduleName);

#endif
