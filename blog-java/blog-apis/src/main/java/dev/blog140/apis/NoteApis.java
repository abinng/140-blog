package dev.blog140.apis;

import dev.blog140.common.ApiResponse;
import dev.blog140.domain.vo.*;

public interface NoteApis {
    ApiResponse<PageVO<NoteVO>> notes(int page, int size, String q, String tag, String category, String month);

    ApiResponse<NoteDetailVO> detail(String slug);

    ApiResponse<GraphVO> graph();
}
