package dev.blog140.domain.dto;

import java.util.List;

public record Backlink(long id, List<Long> sources) {}
