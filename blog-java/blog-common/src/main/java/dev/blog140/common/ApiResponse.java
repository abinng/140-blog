package dev.blog140.common;

import com.fasterxml.jackson.annotation.JsonInclude;

public record ApiResponse<T>(int code, String message, long timestamp,
                             @JsonInclude(JsonInclude.Include.NON_NULL) T data) {
    public static <T> ApiResponse<T> ok(T value) {
        return new ApiResponse<>(200, "操作成功", System.currentTimeMillis(), value);
    }

    public static ApiResponse<Void> error(int code, String message) {
        return new ApiResponse<>(code, message, System.currentTimeMillis(), null);
    }
}
