package dev.blog140.controller;

import dev.blog140.apis.PostApis;
import dev.blog140.common.ApiResponse;
import dev.blog140.domain.vo.*;
import dev.blog140.service.IPostService;

import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class PostController implements PostApis {
    private final IPostService service;

    public PostController(IPostService service) {
        this.service = service;
    }

    @GetMapping("/memos")
    @Override
    public ApiResponse<PageVO<MemoVO>> memos(@RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="10") int size, @RequestParam(required=false) String tag) {
        return ApiResponse.ok(service.memos(page,size,tag));
    }

    @GetMapping("/archive")
    @Override
    public ApiResponse<List<MonthVO>> archive() { return ApiResponse.ok(service.archive()); }

    @GetMapping("/tags")
    @Override
    public ApiResponse<List<FacetVO>> tags(@RequestParam(required=false) String kind) {
        return ApiResponse.ok(service.tags(kind));
    }

    @GetMapping("/categories")
    @Override
    public ApiResponse<List<FacetVO>> categories() { return ApiResponse.ok(service.categories()); }

    @GetMapping("/admin/posts")
    @Override
    public ApiResponse<PageVO<PostSummaryVO>> posts(@RequestParam(defaultValue="1") int page,
            @RequestParam(defaultValue="10") int size, @RequestParam(required=false) String kind,
            @RequestParam(required=false) String state) {
        return ApiResponse.ok(service.list(page,size,kind,state));
    }

    @PostMapping("/admin/posts")
    @ResponseStatus(HttpStatus.CREATED)
    @Override
    public ApiResponse<PostVO> create(@RequestBody JsonNode body) {
        return new ApiResponse<>(201,"草稿已保存",System.currentTimeMillis(),service.create(body));
    }

    @GetMapping("/admin/posts/{id}")
    @Override
    public ApiResponse<PostVO> get(@PathVariable long id) { return ApiResponse.ok(service.get(id)); }

    @PutMapping("/admin/posts/{id}")
    @Override
    public ApiResponse<PostVO> save(@PathVariable long id,@RequestBody JsonNode body) {
        return ApiResponse.ok(service.save(id,body));
    }

    @PostMapping("/admin/posts/{id}/publish")
    @Override
    public ApiResponse<PostVO> publish(@PathVariable long id) { return ApiResponse.ok(service.publish(id)); }

    @PostMapping("/admin/posts/{id}/withdraw")
    @Override
    public ApiResponse<PostVO> withdraw(@PathVariable long id) { return ApiResponse.ok(service.withdraw(id)); }

    @DeleteMapping("/admin/posts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Override
    public void delete(@PathVariable long id) { service.delete(id); }
}
