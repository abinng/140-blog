package dev.blog140.controller;

import dev.blog140.apis.NoteApis;
import dev.blog140.common.ApiResponse;
import dev.blog140.domain.query.NoteQuery;
import dev.blog140.domain.vo.*;
import dev.blog140.service.INoteService;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@RestController
@RequestMapping("/api/v1")
public class NoteController implements NoteApis {
    private final INoteService service;

    public NoteController(INoteService service) {
        this.service = service;
    }

    @GetMapping("/notes")
    @Override
    public ApiResponse<PageVO<NoteVO>> notes(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size, @RequestParam(required = false) String q,
            @RequestParam(required = false) String tag, @RequestParam(required = false) String category,
            @RequestParam(required = false) String month) {
        if (page < 1 || size < 1 || size > 50) throw new IllegalArgumentException();
        LocalDate start = null;
        if (month != null) {
            if (!month.matches("[0-9]{4}-[0-9]{2}")) throw new IllegalArgumentException();
            try { start = YearMonth.parse(month).atDay(1); }
            catch (DateTimeParseException invalid) { throw new IllegalArgumentException(invalid); }
        }
        var filter = new NoteQuery(clean(q, 100, true), clean(tag, 48, false), clean(category, 48, false),
                start, start == null ? null : start.plusMonths(1));
        return ApiResponse.ok(service.list(filter, page, size));
    }

    private static String clean(String input, int max, boolean allowBlank) {
        if (input == null) return null;
        if (input.codePointCount(0, input.length()) > max || (!allowBlank && input.isBlank())) {
            throw new IllegalArgumentException();
        }
        return input.isBlank() ? null : input.strip();
    }

    @GetMapping("/notes/{slug}")
    @Override
    public ApiResponse<NoteDetailVO> detail(@PathVariable String slug) {
        if (slug.length() > 96 || !slug.matches("[a-z0-9]+(?:-[a-z0-9]+)*")) throw new IllegalArgumentException();
        return ApiResponse.ok(service.detail(slug));
    }

    @GetMapping("/graph")
    @Override
    public ApiResponse<GraphVO> graph() {
        return ApiResponse.ok(service.graph());
    }
}
