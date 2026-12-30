#include "service/ReadingService.hpp"
#include <iostream>
#include <string>

#define CHECK(condition) do { if (!(condition)) { \
    std::cerr << "Failed at line " << __LINE__ << ": " #condition << '\n'; return 1; \
} } while (false)

int main() {
    CHECK(blog::analyze("").readingMinutes == 0);
    CHECK(blog::analyze(u8"你好 Vue 3").wordCount == 4);
    CHECK(blog::analyze(u8"图谱 🌿 C++17，café").wordCount == 5);
    CHECK(blog::analyze(u8"𠀀").wordCount == 1);
    std::string text;
    for (int i = 0; i < 300; ++i) text += u8"字";
    CHECK(blog::analyze(text).readingMinutes == 1);
    CHECK(blog::analyze(text + " ok").readingMinutes == 2);
    auto graph = blog::buildGraph({{43, {}}, {42, {43,43,42,999}}, {1, {43}}});
    CHECK(graph.edges.size() == 2);
    CHECK(graph.edges.begin()->first == 1);
    CHECK(graph.backlinks.at(43) == std::vector<blog::Id>({1, 42}));
    CHECK(graph.backlinks.at(42).empty());
    CHECK(blog::buildGraph({}).backlinks.empty());
}
