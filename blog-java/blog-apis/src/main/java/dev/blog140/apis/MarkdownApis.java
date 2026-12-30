package dev.blog140.apis;

import dev.blog140.common.ApiResponse;
import dev.blog140.domain.vo.PostVO;

import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MultipartFile;

public interface MarkdownApis {
    ResponseEntity<byte[]> download(long id);

    ApiResponse<PostVO> upload(MultipartFile file);
}
