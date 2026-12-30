#pragma once
#include "ApiHelper.h"
#include <oatpp/core/Types.hpp>
#include <oatpp/core/macro/codegen.hpp>

#include OATPP_CODEGEN_BEGIN(DTO)
namespace blog::dto {
class Response final : public oatpp::DTO {
    DTO_INIT(Response, DTO)
    API_DTO_FIELD_REQUIRE(Int32, code, "HTTP 状态码", true);
    API_DTO_FIELD_REQUIRE(String, message, "结果说明", true);
    API_DTO_FIELD_REQUIRE(Int64, timestamp, "时间戳", true);
    API_DTO_FIELD_REQUIRE(Any, data, "成功时的业务数据", false);
};
class Health final : public oatpp::DTO {
    DTO_INIT(Health, DTO)
    API_DTO_FIELD(String, status, "计算服务状态", true, "UP");
};
class Text final : public oatpp::DTO {
    DTO_INIT(Text, DTO)
    API_DTO_FIELD_REQUIRE(String, plainText, "待统计的纯文本", true);
};
class Analysis final : public oatpp::DTO {
    DTO_INIT(Analysis, DTO)
    API_DTO_FIELD_REQUIRE(Int32, wordCount, "计数单位总数", true);
    API_DTO_FIELD_REQUIRE(Int32, readingMinutes, "预计阅读分钟数", true);
};
class LinkInput final : public oatpp::DTO {
    DTO_INIT(LinkInput, DTO)
    API_DTO_FIELD_REQUIRE(Int64, id, "来源笔记编号", true);
    API_DTO_FIELD_REQUIRE(Vector<Int64>, targets, "目标笔记编号集合", true);
};
class GraphInput final : public oatpp::DTO {
    DTO_INIT(GraphInput, DTO)
    API_DTO_FIELD_REQUIRE(Vector<Object<LinkInput>>, notes, "公开笔记集合", true);
};
class Edge final : public oatpp::DTO {
    DTO_INIT(Edge, DTO)
    API_DTO_FIELD_REQUIRE(Int64, from, "来源编号", true);
    API_DTO_FIELD_REQUIRE(Int64, to, "目标编号", true);
};
class Backlink final : public oatpp::DTO {
    DTO_INIT(Backlink, DTO)
    API_DTO_FIELD_REQUIRE(Int64, id, "被引用笔记编号", true);
    API_DTO_FIELD(Vector<Int64>, sources, "引用来源集合", true, {});
};
class Relations final : public oatpp::DTO {
    DTO_INIT(Relations, DTO)
    API_DTO_FIELD(Vector<Object<Edge>>, edges, "去重后的有向边", true, {});
    API_DTO_FIELD(Vector<Object<Backlink>>, backlinks, "反向引用索引", true, {});
};
}
#include OATPP_CODEGEN_END(DTO)
