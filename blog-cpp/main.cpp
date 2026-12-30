#include "controller/ReadingController.hpp"
#include <oatpp/network/Server.hpp>
#include <oatpp/network/tcp/server/ConnectionProvider.hpp>
#include <oatpp/parser/json/mapping/ObjectMapper.hpp>
#include <oatpp/web/server/HttpConnectionHandler.hpp>
#include <iostream>

static void run() {
    auto mapper = oatpp::parser::json::mapping::ObjectMapper::createShared();
    mapper->getSerializer()->getConfig()->includeNullFields = false;
    mapper->getDeserializer()->getConfig()->allowUnknownFields = false;
    auto router = oatpp::web::server::HttpRouter::createShared();
    router->addController(std::make_shared<blog::ReadingController>(mapper));
    auto handler = oatpp::web::server::HttpConnectionHandler::createShared(router);
    auto provider = oatpp::network::tcp::server::ConnectionProvider::createShared(
        {"127.0.0.1", 8090, oatpp::network::Address::IP_4});
    oatpp::network::Server server(provider, handler);
    std::cout << "140-blog engine listening on 127.0.0.1:8090" << std::endl;
    server.run();
}

int main() {
    oatpp::base::Environment::init();
    int result = 0;
    try { run(); }
    catch (const std::exception& e) {
        std::cerr << e.what() << std::endl;
        result = 1;
    }
    oatpp::base::Environment::destroy();
    return result;
}
