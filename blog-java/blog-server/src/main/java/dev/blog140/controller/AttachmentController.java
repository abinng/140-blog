package dev.blog140.controller;

import dev.blog140.apis.AttachmentApis;
import dev.blog140.common.ApiResponse;
import dev.blog140.domain.vo.ImageVO;
import dev.blog140.service.IAttachmentService;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
public class AttachmentController implements AttachmentApis {
    private final IAttachmentService service;

    public AttachmentController(IAttachmentService service) {
        this.service = service;
    }

    @PostMapping("/admin/posts/{id}/attachments")
    @ResponseStatus(HttpStatus.CREATED)
    @Override
    public ApiResponse<ImageVO> upload(@PathVariable long id, @RequestParam("file") MultipartFile file) {
        return new ApiResponse<>(201,"图片已保存",System.currentTimeMillis(),service.upload(id,file));
    }

    private ResponseEntity<FileSystemResource> read(long id, boolean preview) {
        var image = service.read(id, preview);
        return ResponseEntity.ok().header("Cache-Control","private, no-store")
                .contentType(MediaType.parseMediaType(image.mimeType())).body(new FileSystemResource(image.path()));
    }

    @GetMapping("/attachments/{id}")
    @Override
    public ResponseEntity<FileSystemResource> image(@PathVariable long id) { return read(id,false); }

    @GetMapping("/admin/attachments/{id}")
    @Override
    public ResponseEntity<FileSystemResource> preview(@PathVariable long id) { return read(id,true); }

    @DeleteMapping("/admin/attachments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Override
    public void delete(@PathVariable long id) { service.delete(id); }
}
