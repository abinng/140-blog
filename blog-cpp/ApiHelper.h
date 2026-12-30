#pragma once

// The internal controller receives its mapper from main.cpp. Authentication
// belongs to the Java gateway, so these endpoints have no bearer token handler.
#define API_ACCESS_DECLARE(Controller) \
    explicit Controller(const std::shared_ptr<oatpp::data::mapping::ObjectMapper>& mapper) \
        : ApiController(mapper) {}

#define API_M_GET "GET"
#define API_M_POST "POST"
#define API_DEF_ADD_TITLE(title) info->summary = title
#define API_DEF_ADD_TAG(tag) info->addTag(tag)
#define API_DEF_ADD_RSP_JSON(type) info->addResponse<type>(Status::CODE_200, "application/json")
#define API_DEF_ENDPOINT_INFO(title, name, type, tag, ...) \
    ENDPOINT_INFO(name) { \
        API_DEF_ADD_TITLE(title); \
        API_DEF_ADD_TAG(tag); \
        API_DEF_ADD_RSP_JSON(type); \
        __VA_ARGS__ \
    }

// Evaluate the handler once. Invalid JSON must retain HTTP 400 and its VO.
#define API_HANDLER_RESP_VO(expression) \
    do { \
        const auto resultVO = (expression); \
        return createDtoResponse(*resultVO->code == 400 ? Status::CODE_400 : Status::CODE_200, resultVO); \
    } while (false)
#define API_HANDLER_ENDPOINT_NOPARAM(method, path, name, execute) \
    ENDPOINT(method, path, name) { API_HANDLER_RESP_VO(execute); }
#define API_HANDLER_ENDPOINT(method, path, name, parameters, execute) \
    ENDPOINT(method, path, name, parameters) { API_HANDLER_RESP_VO(execute); }

#define API_DTO_FIELD_REQUIRE(type, name, label, mandatory) \
    DTO_FIELD(type, name); \
    DTO_FIELD_INFO(name) { info->description = label; info->required = mandatory; }
#define API_DTO_FIELD(type, name, label, mandatory, initial) \
    DTO_FIELD(type, name) = initial; \
    DTO_FIELD_INFO(name) { info->description = label; info->required = mandatory; }
