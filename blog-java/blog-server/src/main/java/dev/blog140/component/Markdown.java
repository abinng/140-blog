package dev.blog140.component;

import org.commonmark.node.*;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class Markdown {
    private static final Pattern NOTE = Pattern.compile("^/notes/([a-z0-9]+(?:-[a-z0-9]+)*)/?(?:[?#].*)?$");
    private final Parser parser = Parser.builder().build();
    private final HtmlRenderer renderer = HtmlRenderer.builder().escapeHtml(true).sanitizeUrls(true).build();
    private final Safelist safe = Safelist.relaxed().preserveRelativeLinks(true)
            // CommonMark generates language-* on fenced code. Raw HTML stays escaped.
            .addAttributes("code", "class")
            .removeProtocols("a", "href", "ftp");

    public record Body(String html, String text) {}

    public Body render(String source) {
        return render(source,List.of());
    }

    public Body render(String source, List<Long> images) {
        String html = Jsoup.clean(renderer.render(parser.parse(source)), "http://localhost/", safe);
        var document = Jsoup.parseBodyFragment(html);
        if (!document.select("img").isEmpty()) {
            var allowed = images.stream().map(id -> "/api/v1/attachments/" + id).toList();
            for (var img : document.select("img")) {
                if (!allowed.contains(img.attr("src"))) img.remove();
                else img.attr("loading","lazy");
            }
            document.outputSettings().prettyPrint(false);
            html = document.body().html();
        }
        document.select("pre").remove();
        return new Body(html, document.body().text());
    }

    // Visit actual Markdown links only. Code examples must never add graph edges.
    public List<String> targets(String source) {
        var targets = new ArrayList<String>();
        parser.parse(source).accept(new AbstractVisitor() {
            @Override public void visit(Link link) {
                var path = NOTE.matcher(link.getDestination());
                if (path.matches()) targets.add(path.group(1));
            }
        });
        return targets;
    }
}
