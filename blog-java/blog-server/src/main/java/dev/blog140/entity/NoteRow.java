package dev.blog140.entity;

import java.time.LocalDate;

public record NoteRow(long id,
        String slug,
        String title,
        String summary,
        String category,
        boolean pinned,
        LocalDate entryDate,
        String bodyMd) {}
