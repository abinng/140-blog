package dev.blog140.service.impl;

import dev.blog140.component.Markdown;
import dev.blog140.domain.dto.DraftDTO;
import dev.blog140.domain.vo.*;
import dev.blog140.mapper.AttachmentMapper;
import dev.blog140.mapper.PostMapper;
import dev.blog140.service.IPostService;

import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class PostServiceImpl implements IPostService {
    private final PostMapper mapper;
    private final AttachmentMapper images;
    private final Markdown markdown;

    public PostServiceImpl(PostMapper mapper, AttachmentMapper images, Markdown markdown) {
        this.mapper = mapper;
        this.images = images;
        this.markdown = markdown;
    }

    private long offset(int page, int size) {
        DraftDTO.check(page >= 1 && size >= 1 && size <= 50);
        return (page - 1L) * size;
    }

    @Override
    public PageVO<PostSummaryVO> list(int page, int size, String kind, String state) {
        long start = offset(page, size);
        DraftDTO.check(kind == null || List.of("NOTE", "MEMO").contains(kind));
        DraftDTO.check(state == null || List.of("DRAFT", "PUBLISHED").contains(state));
        return mapper.list(page, size, kind, state, start);
    }

    @Override
    public PostVO get(long id) {
        return mapper.get(id);
    }

    // Keep the state check and the subsequent write inside one transaction.
    private String lock(long id, String required) {
        var row = mapper.lock(id);
        if (!required.equals(row.state())) throw conflict("当前状态不允许此操作，请刷新后重试");
        return row.kind();
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    @Transactional
    @Override
    public PostVO create(JsonNode body) {
        var draft = DraftDTO.parse(body, null);
        long id = mapper.insert(draft);
        mapper.setTags(id, draft.tags());
        return get(id);
    }

    @Transactional
    @Override
    public PostVO save(long id, JsonNode body) {
        var draft = DraftDTO.parse(body, lock(id, "DRAFT"));
        mapper.update(id, draft);
        mapper.setTags(id, draft.tags());
        return get(id);
    }

    @Transactional
    @Override
    public PostVO publish(long id) {
        lock(id, "DRAFT");
        DraftDTO.check(!mapper.body(id).isBlank());
        mapper.publish(id, LocalDate.now(ZoneId.of("Asia/Shanghai")));
        return get(id);
    }

    @Transactional
    @Override
    public PostVO withdraw(long id) {
        lock(id, "PUBLISHED");
        mapper.withdraw(id);
        return get(id);
    }

    @Transactional
    @Override
    public void delete(long id) {
        lock(id, "DRAFT");
        if (mapper.hasAttachments(id)) throw conflict("请先移除附件");
        mapper.delete(id);
    }

    @Override
    public PageVO<MemoVO> memos(int page, int size, String tag) {
        long start = offset(page, size);
        DraftDTO.check(tag == null || (!tag.isBlank() && tag.length() <= 48));
        var rows = mapper.memos(page, size, tag, start);
        var items = rows.items().stream().map(row -> {
            var allowed = images.list(row.id()).stream().map(ImageVO::id).toList();
            var html = markdown.render(row.bodyMd(), allowed).html();
            return new MemoVO(row.id(), html, row.entryDate(), mapper.tags(row.id()));
        }).toList();
        return new PageVO<>(items, rows.total(), page, size);
    }

    @Override
    public List<MonthVO> archive() { return mapper.archive(); }

    @Override
    public List<FacetVO> tags(String kind) {
        DraftDTO.check(kind == null || List.of("NOTE", "MEMO").contains(kind));
        return mapper.tags(kind);
    }

    @Override
    public List<FacetVO> categories() { return mapper.categories(); }
}
