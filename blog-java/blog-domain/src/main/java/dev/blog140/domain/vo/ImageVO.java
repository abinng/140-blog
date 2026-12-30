package dev.blog140.domain.vo;

public record ImageVO(long id, long postId, String originalName, String mimeType, long byteSize, String url) {}
