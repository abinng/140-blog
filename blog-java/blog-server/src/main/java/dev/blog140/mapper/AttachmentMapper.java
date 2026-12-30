package dev.blog140.mapper;

import dev.blog140.domain.vo.ImageVO;
import dev.blog140.entity.AttachmentRow;
import dev.blog140.entity.DraftRow;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class AttachmentMapper {
    private final JdbcClient db;
    public static final String PREFIX = "/api/v1/attachments/";

    public AttachmentMapper(JdbcClient db) { this.db = db; }

    public List<ImageVO> list(long id) {
        return db.sql("SELECT id,original_name,mime_type,byte_size FROM blog_attachment WHERE post_id=? ORDER BY id")
                .param(id).query((r,i) -> new ImageVO(r.getLong(1),id,r.getString(2),r.getString(3),
                        r.getLong(4),PREFIX+r.getLong(1))).list();
    }

    public DraftRow lockPost(long id) {
        return db.sql("SELECT state,body_md FROM blog_post WHERE id=? FOR UPDATE").param(id)
                .query((r,i) -> new DraftRow(r.getString(1),r.getString(2))).optional().orElseThrow();
    }

    public long insert(long id, String key, String name, String mime, long size) {
        db.sql("INSERT INTO blog_attachment(post_id,storage_key,original_name,mime_type,byte_size) VALUES (?,?,?,?,?)")
                .params(id,key,name,mime,size).update();
        return db.sql("SELECT LAST_INSERT_ID()").query(Long.class).single();
    }

    public AttachmentRow find(long id, boolean preview) {
        String sql = "SELECT a.storage_key,a.mime_type FROM blog_attachment a JOIN blog_post p ON p.id=a.post_id WHERE a.id=?";
        return db.sql(sql + (preview ? "" : " AND p.state='PUBLISHED'")).param(id)
                .query((r,i) -> new AttachmentRow(r.getString(1),r.getString(2))).optional().orElseThrow();
    }

    public long parent(long id) {
        return db.sql("SELECT post_id FROM blog_attachment WHERE id=?").param(id).query(Long.class).optional().orElseThrow();
    }

    public String lockKey(long id) {
        return db.sql("SELECT storage_key FROM blog_attachment WHERE id=? FOR UPDATE")
                .param(id).query(String.class).optional().orElseThrow();
    }

    public void delete(long id) {
        db.sql("DELETE FROM blog_attachment WHERE id=?").param(id).update();
    }
}
