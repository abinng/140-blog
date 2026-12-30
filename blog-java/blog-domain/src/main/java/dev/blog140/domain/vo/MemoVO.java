package dev.blog140.domain.vo;

import java.time.LocalDate;
import java.util.List;

public record MemoVO(long id, String bodyHtml, LocalDate entryDate, List<String> tags) {}
