package dev.blog140.domain.vo;

import java.time.LocalDate;
import java.util.List;

public record NoteVO(long id,
        String slug,
        String title,
        String summary,
        String category,
        List<String> tags,
        boolean pinned,
        LocalDate entryDate) {}
