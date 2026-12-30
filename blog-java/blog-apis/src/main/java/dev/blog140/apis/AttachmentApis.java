package dev.blog140.apis;

import dev.blog140.common.ApiResponse;
import dev.blog140.domain.vo.ImageVO;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

public interface AttachmentApis {
    ApiResponse<ImageVO> upload(long id, MultipartFile file);

    ResponseEntity<FileSystemResource> image(long id);

    ResponseEntity<FileSystemResource> preview(long id);

    void delete(long id);
}
