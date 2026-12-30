package dev.blog140.service;

import dev.blog140.domain.vo.*;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.List;

public interface IPostService {
    PageVO<PostSummaryVO> list(int page, int size, String kind, String state);

    PostVO get(long id);

    PostVO create(JsonNode body);

    PostVO save(long id, JsonNode body);

    PostVO publish(long id);

    PostVO withdraw(long id);

    void delete(long id);

    PageVO<MemoVO> memos(int page, int size, String tag);

    List<MonthVO> archive();

    List<FacetVO> tags(String kind);

    List<FacetVO> categories();
}
