package dev.blog140.controller;

import dev.blog140.apis.MarkdownApis;
import dev.blog140.common.ApiResponse;
import dev.blog140.domain.vo.PostVO;
import dev.blog140.service.IMarkdownService;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/v1/admin/posts")
public class MarkdownController implements MarkdownApis {
    private final IMarkdownService service;

    public MarkdownController(IMarkdownService service) { this.service = service; }

    @PostMapping("/import")
    @ResponseStatus(HttpStatus.CREATED)
    @Override
    public ApiResponse<PostVO> upload(@RequestParam("file") MultipartFile file) {
        return new ApiResponse<>(201,"已导入为草稿",System.currentTimeMillis(),service.upload(file));
    }

    @GetMapping("/{id}/export")
    @Override
    public ResponseEntity<byte[]> download(@PathVariable long id) {
        var file = service.download(id);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/markdown;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,ContentDisposition.attachment()
                        .filename(file.filename(),StandardCharsets.UTF_8).build().toString())
                .body(file.content());
    }
}
