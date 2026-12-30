#include "ReadingService.hpp"
#include <stdexcept>

#ifdef _WIN32
#include <icu.h>
#else
#include <unicode/uchar.h>
#include <unicode/uscript.h>
#include <unicode/utf8.h>
#endif

namespace blog {
Analysis analyze(std::string_view plainText) {
    constexpr int unitsPerMinute = 300;
    int words = 0;
    bool inWord = false;
    const auto* bytes = reinterpret_cast<const std::uint8_t*>(plainText.data());
    const auto length = static_cast<int32_t>(plainText.size());
    for (int32_t pos = 0; pos < length;) {
        UChar32 c;
        U8_NEXT(bytes, pos, length, c);
        if (c < 0) throw std::invalid_argument("Invalid UTF-8");
        const bool word = u_isdigit(c) ||
            (u_isalpha(c) && u_getIntPropertyValue(c, UCHAR_SCRIPT) == USCRIPT_LATIN);
        if (u_hasBinaryProperty(c, UCHAR_UNIFIED_IDEOGRAPH) || (word && !inWord)) ++words;
        inWord = word;
    }
    return {words, (words + unitsPerMinute - 1) / unitsPerMinute};
}

Relations buildGraph(const References& notes) {
    Relations result;
    // Only IDs in the published snapshot can become graph nodes.
    for (const auto& [source, targets] : notes) {
        result.backlinks.try_emplace(source);
        for (Id target : targets) {
            if (target == source || !notes.count(target)) continue;
            if (result.edges.emplace(source, target).second) {
                result.backlinks[target].push_back(source);
            }
        }
    }
    return result;
}
}
