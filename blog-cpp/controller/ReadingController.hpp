#pragma once
#include "domain/Models.hpp"
#include "service/ReadingService.hpp"
#include <oatpp/web/server/api/ApiController.hpp>
#include <chrono>
#include <limits>
#include <stdexcept>

#include OATPP_CODEGEN_BEGIN(ApiController)
namespace blog {
class ReadingController final : public oatpp::web::server::api::ApiController {
    using Reply = oatpp::Object<dto::Response>;

    Reply respond(const Status& status, const oatpp::String& message, const oatpp::Any& data = nullptr) {
        auto body = dto::Response::createShared();
        body->code = status.code;
        body->message = message;
        body->timestamp = std::chrono::duration_cast<std::chrono::milliseconds>(
            std::chrono::system_clock::now().time_since_epoch()).count();
        body->data = data;
        return body;
    }

    template<typename Input, typename Fn>
    Reply handle(const oatpp::String& raw, Fn compute) {
        oatpp::Object<Input> value;
        try {
            value = getDefaultObjectMapper()->readFromString<oatpp::Object<Input>>(raw);
        } catch (const std::exception&) {
            return respond(Status::CODE_400, "请求格式错误");
        }
        if (!value) return respond(Status::CODE_400, "缺少请求体");
        try {
            return respond(Status::CODE_200, "操作成功", compute(value));
        } catch (const std::invalid_argument&) {
            return respond(Status::CODE_400, "请求参数不合法");
        }
    }

    static Id requireId(const oatpp::Int64& id) {
        if (!id || *id < 1 || *id > std::numeric_limits<Id>::max()) {
            throw std::invalid_argument("id");
        }
        return static_cast<Id>(*id);
    }

    Reply execHealth() {
        return respond(Status::CODE_200, "操作成功", dto::Health::createShared());
    }

    Reply execAnalyze(const oatpp::String& body);
    Reply execGraph(const oatpp::String& body);

public:
    API_ACCESS_DECLARE(ReadingController);

    API_DEF_ENDPOINT_INFO("查询服务状态", health, Reply, "阅读服务", )
    API_HANDLER_ENDPOINT_NOPARAM(API_M_GET, "/internal/v1/health", health, execHealth());

    API_DEF_ENDPOINT_INFO("统计字数与阅读时间", analyzeText, Reply, "阅读服务",
        info->addConsumes<oatpp::Object<dto::Text>>("application/json");
        info->addResponse<Reply>(Status::CODE_400, "application/json");)
    API_HANDLER_ENDPOINT(API_M_POST, "/internal/v1/analyze", analyzeText,
        BODY_STRING(oatpp::String, body), execAnalyze(body));

    API_DEF_ENDPOINT_INFO("计算引用与反向链接", graph, Reply, "阅读服务",
        info->addConsumes<oatpp::Object<dto::GraphInput>>("application/json");
        info->addResponse<Reply>(Status::CODE_400, "application/json");)
    API_HANDLER_ENDPOINT(API_M_POST, "/internal/v1/graph", graph,
        BODY_STRING(oatpp::String, body), execGraph(body));
};
}
#include OATPP_CODEGEN_END(ApiController)
