package dev.blog140.service.impl;

import dev.blog140.domain.dto.DraftDTO;
import dev.blog140.domain.dto.ImageFile;
import dev.blog140.domain.vo.ImageVO;
import dev.blog140.mapper.AttachmentMapper;
import dev.blog140.service.IAttachmentService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

import static dev.blog140.mapper.AttachmentMapper.PREFIX;

@Service
public class AttachmentServiceImpl implements IAttachmentService {
    private final AttachmentMapper mapper;
    private final Path directory = Path.of(".local","uploads").toAbsolutePath().normalize();

    public AttachmentServiceImpl(AttachmentMapper mapper) {
        this.mapper = mapper;
    }

    private String lockDraft(long id) {
        var row = mapper.lockPost(id);
        if (!"DRAFT".equals(row.state())) throw new ResponseStatusException(HttpStatus.CONFLICT,"请先撤回为草稿");
        return row.bodyMd();
    }

    private String detect(MultipartFile file) {
        try (var input = file.getInputStream(); var stream = new MemoryCacheImageInputStream(input)) {
            var readers = ImageIO.getImageReaders(stream);
            if (readers.hasNext()) {
                var reader = readers.next();
                try {
                    reader.setInput(stream);
                    String type = reader.getFormatName().toLowerCase(Locale.ROOT);
                    if (Set.of("png","jpeg","webp").contains(type) && reader.getWidth(0)>0 && reader.getHeight(0)>0)
                        return "image/" + type;
                } finally { reader.dispose(); }
            }
        } catch (IOException | IllegalArgumentException ignored) { }
        throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,"请选择有效的 PNG、JPEG 或 WebP 图片");
    }

    private void cleanAfter(Path file, int outcome) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCompletion(int status) {
                if (status == outcome) {
                    try { Files.deleteIfExists(file); }
                    catch (IOException ex) { System.getLogger("attachments").log(System.Logger.Level.WARNING,"附件清理失败",ex); }
                }
            }
        });
    }

    @Transactional
    @Override
    public ImageVO upload(long id, MultipartFile file) {
        DraftDTO.check(!file.isEmpty());
        String name = Objects.requireNonNullElse(file.getOriginalFilename(),"image").replace('\\','/');
        name = name.substring(name.lastIndexOf('/')+1);
        DraftDTO.check(!name.isBlank() && name.length()<=255);
        String mime = detect(file);
        lockDraft(id);
        String key = UUID.randomUUID().toString();
        Path target = directory.resolve(key);
        try {
            Files.createDirectories(directory);
            Files.createFile(target);
            cleanAfter(target,TransactionSynchronization.STATUS_ROLLED_BACK);
            file.transferTo(target);
        } catch (IOException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"无法保存图片");
        }
        long imageId = mapper.insert(id, key, name, mime, file.getSize());
        return new ImageVO(imageId,id,name,mime,file.getSize(),PREFIX+imageId);
    }

    private Path resolve(String key) {
        var path = directory.resolve(key).normalize();
        if (!directory.equals(path.getParent()) || Files.isSymbolicLink(path)) throw new NoSuchElementException();
        return path;
    }

    @Override
    public ImageFile read(long id, boolean preview) {
        DraftDTO.check(id > 0);
        var row = mapper.find(id, preview);
        var file = resolve(row.storageKey());
        if (!Files.isRegularFile(file) || !Files.isReadable(file)) throw new NoSuchElementException();
        return new ImageFile(file, row.mimeType());
    }

    @Transactional
    @Override
    public void delete(long id) {
        long parent = mapper.parent(id);
        String body = lockDraft(parent);
        if (java.util.regex.Pattern.compile(PREFIX+id+"(?![0-9])").matcher(body).find())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"请先移除正文引用并保存草稿");
        String key = mapper.lockKey(id);
        mapper.delete(id);
        cleanAfter(resolve(key), TransactionSynchronization.STATUS_COMMITTED);
    }
}
