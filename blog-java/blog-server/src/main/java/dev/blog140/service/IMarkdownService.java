package dev.blog140.service;

import dev.blog140.domain.dto.MarkdownFile;
import dev.blog140.domain.vo.PostVO;

import org.springframework.web.multipart.MultipartFile;

public interface IMarkdownService {
    PostVO upload(MultipartFile file);

    MarkdownFile download(long id);
}
