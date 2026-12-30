package dev.blog140.domain.vo;

import dev.blog140.domain.dto.Analysis;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonUnwrapped;

public record NoteDetailVO(@JsonUnwrapped NoteVO note,
        String bodyHtml,
        @JsonInclude(JsonInclude.Include.NON_NULL) Analysis analysis) {}
