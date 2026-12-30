package dev.blog140.domain.vo;

import dev.blog140.domain.dto.Relations;

import java.util.List;

public record GraphVO(List<NodeVO> nodes, Relations relations) {}
