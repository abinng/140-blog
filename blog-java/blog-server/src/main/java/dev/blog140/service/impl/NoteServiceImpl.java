package dev.blog140.service.impl;

import dev.blog140.client.ReadingClient;
import dev.blog140.component.Markdown;
import dev.blog140.domain.dto.LinkInput;
import dev.blog140.domain.query.NoteQuery;
import dev.blog140.domain.vo.*;
import dev.blog140.entity.*;
import dev.blog140.mapper.NoteMapper;
import dev.blog140.service.INoteService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class NoteServiceImpl implements INoteService {
    private final NoteMapper mapper;
    private final ReadingClient engine;
    private final Markdown markdown;

    public NoteServiceImpl(NoteMapper mapper, ReadingClient engine, Markdown markdown) {
        this.mapper = mapper;
        this.engine = engine;
        this.markdown = markdown;
    }

    @Transactional(readOnly = true)
    @Override
    public PageVO<NoteVO> list(NoteQuery filter, int page, int size) {
        long total = mapper.count(filter);
        var rows = mapper.list(filter, size, (page - 1L) * size);
        return new PageVO<>(withTags(rows), total, page, size);
    }

    private List<NoteVO> withTags(List<NoteRow> rows) {
        if (rows.isEmpty()) return List.of();
        var ids = rows.stream().map(NoteRow::id).toList();
        var tags = mapper.tags(ids).stream().collect(Collectors.groupingBy(
                TagRow::postId, Collectors.mapping(TagRow::name, Collectors.toList())));
        return rows.stream().map(row -> new NoteVO(row.id(), row.slug(), row.title(), row.summary(),
                row.category(), tags.getOrDefault(row.id(), List.of()), row.pinned(), row.entryDate())).toList();
    }

    @Override
    public NoteDetailVO detail(String slug) {
        var row = Optional.ofNullable(mapper.find(slug)).orElseThrow();
        var note = withTags(List.of(row)).get(0);
        var body = markdown.render(row.bodyMd(), mapper.images(row.id()));
        return new NoteDetailVO(note, body.html(), engine.analyze(body.text()));
    }

    @Override
    public GraphVO graph() {
        var rows = mapper.graphNotes();
        var ids = rows.stream().collect(Collectors.toMap(GraphRow::slug, GraphRow::id));
        var nodes = rows.stream().map(row -> new NodeVO(row.id(), row.slug(), row.title())).toList();
        var input = rows.stream().map(row -> new LinkInput(row.id(),
                markdown.targets(row.bodyMd()).stream().map(ids::get).filter(Objects::nonNull).toList())).toList();
        return new GraphVO(nodes, engine.graph(input));
    }
}
