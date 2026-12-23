#ifndef PATTERN_MATCHER_H
#define PATTERN_MATCHER_H

#include <cstdint>
#include <vector>

struct PatternByte {
    uint8_t value;
    uint8_t mask; // 0xFF = exact, 0xF0 = high nibble, 0x0F = low nibble, 0x00 = wildcard
};

struct Pattern {
    std::vector<PatternByte> bytes;
};

Pattern compilePattern(const char* hexPattern);
bool matchPattern(const uint8_t* data, const Pattern& pattern);

#endif
