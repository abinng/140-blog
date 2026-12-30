package dev.blog140.domain.query;

import java.time.LocalDate;

public record NoteQuery(String q, String tag, String category, LocalDate start, LocalDate end) {}
