package dev.blog140.domain.vo;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record PostVO(long id,
        String kind,
        String state,
        String slug,
        String title,
        String category,
        String summary,
        boolean pinned,
        String bodyMd,
        List<String> tags,
        LocalDate entryDate,
        Instant publishedAt,
        Instant createdAt,
        Instant updatedAt,
        List<ImageVO> attachments) {}
