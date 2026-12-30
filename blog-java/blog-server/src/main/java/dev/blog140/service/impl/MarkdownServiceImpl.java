package dev.blog140.service.impl;

import dev.blog140.domain.dto.DraftDTO;
import dev.blog140.domain.dto.MarkdownFile;
import dev.blog140.domain.vo.PostVO;
import dev.blog140.service.IMarkdownService;
import dev.blog140.service.IPostService;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.time.ZoneOffset;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class MarkdownServiceImpl implements IMarkdownService {
    private static final Pattern HEADER = Pattern.compile("(?ms)\\A---[ \\t]*\\r?\\n(.*?)^---[ \\t]*(?:\\r?\\n|\\z)");
    private final IPostService posts;
    private final ObjectMapper json;

    public MarkdownServiceImpl(IPostService posts, ObjectMapper json) {
        this.posts = posts;
        this.json = json;
    }

    @Override
    public PostVO upload(MultipartFile file) {
        if (file.getSize() > 1024 * 1024) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE,"Markdown 文件上限为 1 MiB");
        String name = Objects.toString(file.getOriginalFilename(),"").replace('\\','/');
        if (!name.toLowerCase(Locale.ROOT).endsWith(".md"))
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"请选择 .md 文件");
        var draft = json.createObjectNode().put("kind","NOTE").put("title",name.substring(name.lastIndexOf('/')+1,name.length()-3));
        try {
            String source = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(file.getBytes())).toString().replaceFirst("^\\uFEFF","");
            var header = HEADER.matcher(source);
            if (header.find()) {
                var options = new LoaderOptions();
                options.setAllowDuplicateKeys(false);
                options.setMaxAliasesForCollections(0);
                Object fields = new Yaml(new SafeConstructor(options)).load(header.group(1));
                DraftDTO.check(fields == null || fields instanceof Map<?,?>);
                if (fields instanceof Map<?,?> meta) {
                    if (meta.get("date") instanceof Date date)
                        draft.put("entryDate",date.toInstant().atZone(ZoneOffset.UTC).toLocalDate().toString());
                    else if (meta.get("date") != null) draft.put("entryDate",meta.get("date").toString());
                    if (meta.get("tags") instanceof List<?> tags) {
                        var array = draft.putArray("tags");
                        for (var tag : tags) { DraftDTO.check(tag instanceof String); array.add((String)tag); }
                    } else DraftDTO.check(meta.get("tags")==null);
                    if (meta.get("pinned") != null) {
                        DraftDTO.check(meta.get("pinned") instanceof Boolean);
                        draft.put("pinned",(Boolean)meta.get("pinned"));
                    }
                    if (meta.get("summary") instanceof String summary) draft.put("summary",summary);
                    if (meta.get("category") instanceof String category) draft.put("category",category);
                }
                source = source.substring(header.end());
            }
            draft.put("bodyMd",source);
        } catch (YAMLException | IOException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"请检查 UTF-8 编码和 YAML 元数据");
        }
        return posts.create(draft);
    }

    @Override
    public MarkdownFile download(long id) {
        var post = posts.get(id);
        if (!"NOTE".equals(post.kind())) throw new ResponseStatusException(HttpStatus.CONFLICT,"只能导出笔记");
        var fields = new LinkedHashMap<String,Object>();
        if (post.entryDate()!=null) fields.put("date",post.entryDate().toString());
        fields.put("tags",post.tags());
        fields.put("summary",post.summary());
        fields.put("category",post.category());
        fields.put("pinned",post.pinned());
        fields.put("draft","DRAFT".equals(post.state()));
        String text = "---\n" + new Yaml().dumpAsMap(fields) + "---\n" + post.bodyMd();
        String filename = post.title().replaceAll("[\\p{Cntrl}\\\\/:*?\"<>|]","_") + ".md";
        return new MarkdownFile(filename, text.getBytes(StandardCharsets.UTF_8));
    }
}
