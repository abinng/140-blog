#pragma once

#include <cstdint>
#include <map>
#include <set>
#include <string_view>
#include <utility>
#include <vector>

namespace blog {
using Id = std::uint32_t;
using References = std::map<Id, std::vector<Id>>;

struct Analysis {
    int wordCount;
    int readingMinutes;
};

struct Relations {
    std::set<std::pair<Id, Id>> edges;
    std::map<Id, std::vector<Id>> backlinks;
};

Analysis analyze(std::string_view plainText);
Relations buildGraph(const References& notes);
}
