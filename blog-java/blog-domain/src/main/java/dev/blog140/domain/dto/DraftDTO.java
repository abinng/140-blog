package dev.blog140.domain.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

public record DraftDTO(String kind, String slug, String title, String category, String summary,
             boolean pinned, String bodyMd, List<String> tags, LocalDate entryDate) {
    public static DraftDTO parse(JsonNode json, String existingKind) {
        boolean create = existingKind == null;
        String kind = create ? text(json.get("kind"), 4, false) : existingKind;
        boolean note = "NOTE".equals(kind);
        check(json.isObject() && (note || "MEMO".equals(kind)));
        var allowed = new HashSet<>(List.of("bodyMd", "tags", "entryDate"));
        if (note) allowed.addAll(List.of("title", "category", "summary", "pinned"));
        if (create) {
            allowed.add("kind");
            if (note) allowed.add("slug");
        } else allowed.forEach(name -> check(json.has(name)));
        json.fieldNames().forEachRemaining(name -> check(allowed.contains(name)));
        String slug = null;
        if (create && note) {
            slug = json.has("slug") ? text(json.get("slug"), 96, false) : UUID.randomUUID().toString();
            check(slug.matches("[a-z0-9]+(-[a-z0-9]+)*"));
        }
        check(json.path("bodyMd").isTextual());
        String body = json.get("bodyMd").textValue();
        check(body.getBytes(StandardCharsets.UTF_8).length <= 1024 * 1024);
        check(!json.has("pinned") || json.get("pinned").isBoolean());
        var tags = new ArrayList<String>();
        if (json.has("tags")) {
            check(json.get("tags").isArray());
            var distinct = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
            for (var tag : json.get("tags")) {
                String name = text(tag, 48, false);
                check(distinct.add(name));
                tags.add(name);
            }
        }
        LocalDate date = null;
        if (json.hasNonNull("entryDate")) {
            try { date = LocalDate.parse(json.get("entryDate").asText()); }
            catch (DateTimeParseException badDate) { throw new IllegalArgumentException(); }
            check(date.getYear() >= 1000 && date.getYear() <= 9999);
        }
        return new DraftDTO(kind, slug, note ? text(json.get("title"), 160, false) : null,
                text(json.get("category"), 48, true), text(json.get("summary"), 360, true),
                json.path("pinned").asBoolean(false), body, tags, date);
    }

    private static String text(JsonNode node, int max, boolean nullable) {
        if (nullable && (node == null || node.isNull())) return null;
        check(node != null && node.isTextual());
        String value = node.textValue().strip();
        check((!value.isEmpty() || max == 360) && value.codePointCount(0, value.length()) <= max);
        return value;
    }

    public static void check(boolean valid) {
        if (!valid) throw new IllegalArgumentException();
    }
}
