package dev.blog140.mapper;

import dev.blog140.domain.query.NoteQuery;
import dev.blog140.entity.*;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NoteMapper {
    long count(@Param("f") NoteQuery filter);

    List<NoteRow> list(@Param("f") NoteQuery filter, @Param("size") int size, @Param("offset") long offset);

    NoteRow find(@Param("slug") String slug);

    List<Long> images(@Param("id") long id);

    List<TagRow> tags(@Param("ids") List<Long> ids);

    List<GraphRow> graphNotes();
}
