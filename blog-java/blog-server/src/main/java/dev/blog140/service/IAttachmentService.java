package dev.blog140.service;

import dev.blog140.domain.dto.ImageFile;
import dev.blog140.domain.vo.ImageVO;

import org.springframework.web.multipart.MultipartFile;

public interface IAttachmentService {
    ImageVO upload(long id, MultipartFile file);

    ImageFile read(long id, boolean preview);

    void delete(long id);
}
