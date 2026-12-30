package dev.blog140.domain.dto;

import java.util.List;

public record Relations(List<Edge> edges, List<Backlink> backlinks) {}
