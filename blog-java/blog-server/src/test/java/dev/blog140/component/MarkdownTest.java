package dev.blog140.component;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MarkdownTest {
    private final Markdown md = new Markdown();

    @Test void extractsOnlyLocalLinksOutsideCode() {
        var links = md.targets("[a](/notes/here#intro) [x](https://example.org/notes/no)\n\n" +
                "`[ignore](/notes/ignore)`\n\n```\n[code](/notes/code)\n```");
        assertEquals(List.of("here"), links);
    }

    @Test void keepsNavigationWithoutAllowingActiveHtml() {
        var body = md.render("[中文](/notes/hello)\n\n<script>alert(1)</script>\n\n```\ncode-test\n```");
        assertTrue(body.html().contains("href=\"/notes/hello\""));
        assertFalse(body.html().contains("<script>"));
        assertTrue(body.html().contains("code-test"));
        assertFalse(body.text().contains("code-test"));
    }
}
