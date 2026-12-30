package dev.blog140.apis;

import dev.blog140.common.ApiResponse;
import dev.blog140.domain.vo.*;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface PostApis {
    ApiResponse<PageVO<MemoVO>> memos(int page, int size, String tag);

    ApiResponse<List<MonthVO>> archive();

    ApiResponse<List<FacetVO>> tags(String kind);

    ApiResponse<List<FacetVO>> categories();

    ApiResponse<PageVO<PostSummaryVO>> posts(int page, int size, String kind, String state);

    ApiResponse<PostVO> create(JsonNode body);

    ApiResponse<PostVO> get(long id);

    ApiResponse<PostVO> save(long id, JsonNode body);

    ApiResponse<PostVO> publish(long id);

    ApiResponse<PostVO> withdraw(long id);

    void delete(long id);
}
