#include "ReadingController.hpp"

namespace blog {
ReadingController::Reply ReadingController::execAnalyze(const oatpp::String& body) {
    return handle<dto::Text>(body, [](const auto& req) {
        if (!req->plainText) throw std::invalid_argument("plainText");
        const auto stats = analyze(*req->plainText);
        auto result = dto::Analysis::createShared();
        result->wordCount = stats.wordCount;
        result->readingMinutes = stats.readingMinutes;
        return result;
    });
}

ReadingController::Reply ReadingController::execGraph(const oatpp::String& body) {
    return handle<dto::GraphInput>(body, [](const auto& req) {
        if (!req->notes) throw std::invalid_argument("notes");
        References notes;
        for (const auto& note : *req->notes) {
            if (!note || !note->targets) throw std::invalid_argument("note");
            auto [it, inserted] = notes.try_emplace(requireId(note->id));
            if (!inserted) throw std::invalid_argument("duplicate id");
            for (const auto& target : *note->targets) it->second.push_back(requireId(target));
        }
        const auto graph = buildGraph(notes);
        auto result = dto::Relations::createShared();
        for (const auto& [from, to] : graph.edges) {
            auto edge = dto::Edge::createShared();
            edge->from = from;
            edge->to = to;
            result->edges->push_back(edge);
        }
        for (const auto& [id, sources] : graph.backlinks) {
            auto link = dto::Backlink::createShared();
            link->id = id;
            for (const auto source : sources) link->sources->push_back(source);
            result->backlinks->push_back(link);
        }
        return result;
    });
}

}
