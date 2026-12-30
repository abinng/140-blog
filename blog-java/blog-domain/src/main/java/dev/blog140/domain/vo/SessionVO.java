package dev.blog140.domain.vo;

public record SessionVO(boolean owner, boolean loginEnabled, String csrfToken) {}
