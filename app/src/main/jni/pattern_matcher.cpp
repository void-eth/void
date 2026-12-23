#include "pattern_matcher.h"
#include <cstring>

static uint8_t hexNibble(char c) {
    if (c >= '0' && c <= '9') return (uint8_t)(c - '0');
    if (c >= 'A' && c <= 'F') return (uint8_t)(c - 'A' + 10);
    if (c >= 'a' && c <= 'f') return (uint8_t)(c - 'a' + 10);
    return 0;
}

Pattern compilePattern(const char* hexPattern) {
    Pattern pattern;
    size_t len = strlen(hexPattern);
    size_t i = 0;

    while (i < len) {
        while (i < len && (hexPattern[i] == ' ' || hexPattern[i] == '\t')) {
            i++;
        }
        if (i + 1 >= len) break;

        char hi = hexPattern[i];
        char lo = hexPattern[i + 1];
        i += 2;

        PatternByte pb;

        if (hi == '?' && lo == '?') {
            pb.value = 0;
            pb.mask = 0x00;
        } else if (hi == '?') {
            pb.value = hexNibble(lo);
            pb.mask = 0x0F;
        } else if (lo == '?') {
            pb.value = (uint8_t)(hexNibble(hi) << 4);
            pb.mask = 0xF0;
        } else {
            pb.value = (uint8_t)((hexNibble(hi) << 4) | hexNibble(lo));
            pb.mask = 0xFF;
        }

        pattern.bytes.push_back(pb);
    }

    return pattern;
}

bool matchPattern(const uint8_t* data, const Pattern& pattern) {
    for (size_t i = 0; i < pattern.bytes.size(); i++) {
        if ((data[i] & pattern.bytes[i].mask) != (pattern.bytes[i].value & pattern.bytes[i].mask)) {
            return false;
        }
    }
    return true;
}
