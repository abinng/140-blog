package dev.blog140.mapper;

import dev.blog140.domain.dto.DraftDTO;
import dev.blog140.domain.vo.*;
import dev.blog140.entity.*;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Repository
public class PostMapper {
    private final JdbcClient db;
    private final AttachmentMapper images;

    public PostMapper(JdbcClient db, AttachmentMapper images) {
        this.db = db;
        this.images = images;
    }

    public List<String> tags(long id) {
        return db.sql("SELECT name FROM blog_tag t JOIN blog_post_tag pt ON t.id=pt.tag_id WHERE pt.post_id=? ORDER BY name")
                .param(id).query(String.class).list();
    }

    private static Instant time(ResultSet row, String column) throws SQLException {
        var timestamp = row.getTimestamp(column);
        return timestamp == null ? null : timestamp.toInstant();
    }

    public PageVO<PostSummaryVO> list(int page, int size, String kind, String state, long start) {
        String where = " FROM blog_post WHERE kind=COALESCE(?,kind) AND state=COALESCE(?,state)";
        var total = db.sql("SELECT COUNT(*)" + where).params(kind, state).query(Long.class).single();
        var items = db.sql("SELECT id,kind,state,title,entry_date,updated_at" + where +
                " ORDER BY updated_at DESC,id DESC LIMIT ? OFFSET ?").params(kind, state, size, start)
                .query((r, i) -> new PostSummaryVO(r.getLong(1), r.getString(2), r.getString(3), r.getString(4),
                        r.getObject(5, LocalDate.class), time(r,"updated_at"))).list();
        return new PageVO<>(items, total, page, size);
    }

    public PostVO get(long id) {
        return db.sql("""
                SELECT p.*, c.name AS category FROM blog_post p LEFT JOIN blog_category c ON p.category_id=c.id
                WHERE p.id=?
                """).param(id).query((r,i) -> new PostVO(id, r.getString("kind"), r.getString("state"),
                r.getString("slug"), r.getString("title"), r.getString("category"), r.getString("summary"),
                r.getBoolean("pinned"), r.getString("body_md"), tags(id), r.getObject("entry_date",LocalDate.class),
                time(r,"published_at"), time(r,"created_at"), time(r,"updated_at"), images.list(id)))
                .optional().orElseThrow();
    }

    public PostState lock(long id) {
        return db.sql("SELECT kind,state FROM blog_post WHERE id=? FOR UPDATE")
                .param(id).query((r,i) -> new PostState(r.getString(1),r.getString(2)))
                .optional().orElseThrow();
    }

    private Long category(String name) {
        if (name == null) return null;
        db.sql("INSERT INTO blog_category(name) VALUES (?) ON DUPLICATE KEY UPDATE id=id").param(name).update();
        return db.sql("SELECT id FROM blog_category WHERE name=?").param(name).query(Long.class).single();
    }

    public void setTags(long id, List<String> names) {
        db.sql("DELETE FROM blog_post_tag WHERE post_id=?").param(id).update();
        for (var name : names) {
            db.sql("INSERT INTO blog_tag(name) VALUES (?) ON DUPLICATE KEY UPDATE id=id").param(name).update();
            db.sql("INSERT INTO blog_post_tag(post_id,tag_id) SELECT ?,id FROM blog_tag WHERE name=?")
                    .params(id,name).update();
        }
    }

    public long insert(DraftDTO d) {
        db.sql("""
                INSERT INTO blog_post(kind,slug,title,category_id,summary,pinned,body_md,entry_date)
                VALUES (?,?,?,?,?,?,?,?)
                """).params(d.kind(),d.slug(),d.title(),category(d.category()),d.summary(),d.pinned(),d.bodyMd(),d.entryDate()).update();
        long id = db.sql("SELECT LAST_INSERT_ID()").query(Long.class).single();
        return id;
    }

    public void update(long id, DraftDTO d) {
        db.sql("""
                UPDATE blog_post SET title=?,category_id=?,summary=?,pinned=?,body_md=?,entry_date=?,updated_at=UTC_TIMESTAMP(3)
                WHERE id=?
                """).params(d.title(),category(d.category()),d.summary(),d.pinned(),d.bodyMd(),d.entryDate(),id).update();
    }

    public String body(long id) {
        return db.sql("SELECT body_md FROM blog_post WHERE id=?").param(id).query(String.class).single();
    }

    public void publish(long id, LocalDate today) {
        db.sql("UPDATE blog_post SET state='PUBLISHED',published_at=UTC_TIMESTAMP(3),entry_date=COALESCE(entry_date,?) WHERE id=?")
                .params(today,id).update();
    }

    public void withdraw(long id) {
        db.sql("UPDATE blog_post SET state='DRAFT',published_at=NULL WHERE id=?").param(id).update();
    }

    public boolean hasAttachments(long id) {
        return db.sql("SELECT COUNT(*) FROM blog_attachment WHERE post_id=?").param(id).query(Long.class).single() > 0;
    }

    public void delete(long id) {
        db.sql("DELETE FROM blog_post WHERE id=?").param(id).update();
    }

    public PageVO<MemoRow> memos(int page, int size, String tag, long start) {
        String where = """
                 FROM blog_post p WHERE kind='MEMO' AND state='PUBLISHED'
                 AND (? IS NULL OR EXISTS (SELECT 1 FROM blog_post_tag pt JOIN blog_tag t ON t.id=pt.tag_id
                      WHERE pt.post_id=p.id AND t.name=?))
                """;
        long total = db.sql("SELECT COUNT(*) " + where).params(tag,tag).query(Long.class).single();
        var items = db.sql("SELECT id,body_md,entry_date " + where + " ORDER BY entry_date DESC,id DESC LIMIT ? OFFSET ?")
                .params(tag,tag,size,start).query((r,i) -> new MemoRow(r.getLong(1), r.getString(2),
                        r.getObject(3,LocalDate.class))).list();
        return new PageVO<>(items,total,page,size);
    }

    public List<MonthVO> archive() {
        return db.sql("""
                SELECT DATE_FORMAT(entry_date,'%Y-%m') AS ym,COUNT(*) FROM blog_post
                WHERE kind='NOTE' AND state='PUBLISHED' GROUP BY ym ORDER BY ym DESC
                """).query((r,i) -> new MonthVO(r.getString(1),r.getLong(2))).list();
    }

    public List<FacetVO> tags(String kind) {
        return db.sql("""
                SELECT t.name,COUNT(*) FROM blog_tag t JOIN blog_post_tag pt ON t.id=pt.tag_id
                JOIN blog_post p ON p.id=pt.post_id WHERE p.state='PUBLISHED' AND p.kind=COALESCE(?,p.kind)
                GROUP BY t.name ORDER BY t.name
                """).param(kind).query((r,i) -> new FacetVO(r.getString(1),r.getLong(2))).list();
    }

    public List<FacetVO> categories() {
        return db.sql("""
                SELECT c.name,COUNT(*) FROM blog_category c JOIN blog_post p ON p.category_id=c.id
                WHERE p.kind='NOTE' AND p.state='PUBLISHED' GROUP BY c.name ORDER BY c.name
                """).query((r,i) -> new FacetVO(r.getString(1),r.getLong(2))).list();
    }
}
