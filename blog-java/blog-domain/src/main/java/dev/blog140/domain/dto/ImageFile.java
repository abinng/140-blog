package dev.blog140.domain.dto;

import java.nio.file.Path;

public record ImageFile(Path path, String mimeType) {}
