package dev.blog140.domain.vo;

import java.time.Instant;
import java.time.LocalDate;

public record PostSummaryVO(long id, String kind, String state, String title, LocalDate entryDate, Instant updatedAt) {}
