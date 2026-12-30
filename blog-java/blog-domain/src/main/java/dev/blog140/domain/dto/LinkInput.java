package dev.blog140.domain.dto;

import java.util.List;

public record LinkInput(long id, List<Long> targets) {}
