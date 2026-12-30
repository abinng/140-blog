package dev.blog140.client;

import dev.blog140.common.ApiResponse;
import dev.blog140.domain.dto.*;
import dev.blog140.exception.ApiErrors.EngineUnavailable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Component
public class ReadingClient {
    private static final Logger log = LoggerFactory.getLogger(ReadingClient.class);
    private final RestClient client;

    public ReadingClient(RestClient.Builder builder, @Value("${blog.engine-url}") String url) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(500);
        factory.setReadTimeout(1500);
        client = builder.baseUrl(url).requestFactory(factory).build();
    }

    public Analysis analyze(String text) {
        try {
            return post("/analyze", Map.of("plainText", text), new ParameterizedTypeReference<>() {});
        } catch (EngineUnavailable ignored) {
            return null; // Reading must not depend on statistics.
        }
    }

    public Relations graph(List<LinkInput> notes) {
        return post("/graph", Map.of("notes", notes), new ParameterizedTypeReference<>() {});
    }

    private <T> T post(String path, Object payload, ParameterizedTypeReference<ApiResponse<T>> type) {
        try {
            var result = client.post().uri(path).contentType(MediaType.APPLICATION_JSON)
                    .body(payload).retrieve().body(type);
            if (result != null && result.code() == 200 && result.data() != null) return result.data();
        } catch (RestClientException ex) {
            log.warn("Reading service {} unavailable ({})", path, ex.getClass().getSimpleName());
        }
        throw new EngineUnavailable();
    }
}
