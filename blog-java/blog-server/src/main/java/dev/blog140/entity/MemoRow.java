package dev.blog140.entity;

import java.time.LocalDate;

public record MemoRow(long id, String bodyMd, LocalDate entryDate) {}
