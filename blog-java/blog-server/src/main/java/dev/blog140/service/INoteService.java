package dev.blog140.service;

import dev.blog140.domain.query.NoteQuery;
import dev.blog140.domain.vo.*;

public interface INoteService {
    PageVO<NoteVO> list(NoteQuery filter, int page, int size);

    NoteDetailVO detail(String slug);

    GraphVO graph();
}
