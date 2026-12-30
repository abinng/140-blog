package dev.blog140.service.impl;

import dev.blog140.client.ReadingClient;
import dev.blog140.component.Markdown;
import dev.blog140.domain.dto.LinkInput;
import dev.blog140.entity.GraphRow;
import dev.blog140.mapper.NoteMapper;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NoteServiceTest {
    @Test void onlyForwardsPublicNodeIds() {
        var db = mock(NoteMapper.class);
        var cpp = mock(ReadingClient.class);
        when(db.graphNotes()).thenReturn(List.of(
                new GraphRow(1, "first", "A", "[b](/notes/b) [draft](/notes/private)"),
                new GraphRow(2, "b", "B", "")));
        var service = new NoteServiceImpl(db, cpp, new Markdown());
        assertEquals(2, service.graph().nodes().size());
        verify(cpp).graph(List.of(new LinkInput(1, List.of(2L)),
                new LinkInput(2, List.of())));
    }
}
