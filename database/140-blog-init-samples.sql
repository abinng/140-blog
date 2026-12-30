-- 140-blog / MySQL 8.0.20+ / NEW DATABASE ONLY. Use mysql in batch mode WITHOUT --force.
-- Stop on any error. For a seeded project with missing memos run database/demo.sql instead.
-- 140-blog | MySQL 8.0.20 | First installation in an empty database.
-- Run once. Existing tables are never dropped or replaced.
SET NAMES utf8mb4;
SET SESSION time_zone = '+00:00';
CREATE DATABASE blog_140
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE blog_140;

CREATE TABLE blog_category (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '分类 ID',
    name VARCHAR(48) NOT NULL COMMENT '分类名称，保存前去除首尾空白',
    PRIMARY KEY (id),
    UNIQUE KEY uk_category_name (name),
    CONSTRAINT ck_category_name CHECK (CHAR_LENGTH(TRIM(name)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='笔记分类';

CREATE TABLE blog_tag (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '标签 ID',
    name VARCHAR(48) NOT NULL COMMENT '笔记和随记共用的标签名称',
    PRIMARY KEY (id),
    UNIQUE KEY uk_tag_name (name),
    CONSTRAINT ck_tag_name CHECK (CHAR_LENGTH(TRIM(name)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内容标签';

CREATE TABLE blog_post (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '稳定内容 ID，也是评论映射依据',
    kind VARCHAR(4) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT 'NOTE 笔记或 MEMO 随记，创建后不变',
    slug VARCHAR(96) CHARACTER SET ascii COLLATE ascii_bin NULL COMMENT '笔记固定路径段，随记留空',
    title VARCHAR(160) NULL COMMENT '笔记标题，随记留空',
    summary VARCHAR(360) NULL COMMENT '笔记摘要，随记留空',
    body_md MEDIUMTEXT NOT NULL COMMENT 'Markdown 原文，空草稿传空字符串',
    category_id INT UNSIGNED NULL COMMENT '可选分类，仅笔记使用',
    state VARCHAR(9) CHARACTER SET ascii COLLATE ascii_bin NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT 草稿或 PUBLISHED 已发布',
    pinned TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '笔记置顶 1 或普通 0',
    entry_date DATE NULL COMMENT '展示与归档日期，导入保留，首次发布时补齐',
    published_at DATETIME(3) NULL COMMENT '本次实际发布时间，UTC，撤回后清空',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间，UTC',
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '最后修改时间，UTC',
    PRIMARY KEY (id),
    UNIQUE KEY uk_post_slug (slug),
    KEY ix_post_timeline (kind, state, entry_date DESC, id DESC),
    KEY ix_post_category (category_id),
    CONSTRAINT fk_post_category FOREIGN KEY (category_id) REFERENCES blog_category (id),
    CONSTRAINT ck_post_shape CHECK (
        (kind = 'NOTE' AND slug IS NOT NULL AND CHAR_LENGTH(TRIM(slug)) > 0
            AND title IS NOT NULL AND CHAR_LENGTH(TRIM(title)) > 0)
        OR (kind = 'MEMO' AND slug IS NULL AND title IS NULL AND summary IS NULL
            AND category_id IS NULL AND pinned = 0)
    ),
    CONSTRAINT ck_post_pinned CHECK (pinned IN (0, 1)),
    CONSTRAINT ck_post_publication CHECK (
        (state = 'DRAFT' AND published_at IS NULL)
        OR (state = 'PUBLISHED' AND published_at IS NOT NULL
            AND entry_date IS NOT NULL AND CHAR_LENGTH(TRIM(body_md)) > 0)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='笔记和随记';

CREATE TABLE blog_post_tag (
    post_id INT UNSIGNED NOT NULL COMMENT '所属笔记或随记',
    tag_id INT UNSIGNED NOT NULL COMMENT '关联标签',
    PRIMARY KEY (post_id, tag_id),
    KEY ix_post_tag_reverse (tag_id, post_id),
    CONSTRAINT fk_post_tag_post FOREIGN KEY (post_id) REFERENCES blog_post (id) ON DELETE CASCADE,
    CONSTRAINT fk_post_tag_tag FOREIGN KEY (tag_id) REFERENCES blog_tag (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内容与标签的多对多关联';

CREATE TABLE blog_attachment (
    id INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '附件 ID，公开 URL 仅使用此编号',
    post_id INT UNSIGNED NOT NULL COMMENT '归属内容，读取时检查其发布状态',
    storage_key VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '服务端生成的文件标识，不对外返回',
    original_name VARCHAR(255) NOT NULL COMMENT '原始文件名，仅展示',
    mime_type VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NOT NULL COMMENT '检测得到的 PNG、JPEG 或 WebP 类型',
    byte_size INT UNSIGNED NOT NULL COMMENT '文件字节数，1 至 10485760',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '上传时间，UTC',
    PRIMARY KEY (id),
    UNIQUE KEY uk_attachment_storage (storage_key),
    KEY ix_attachment_post (post_id),
    CONSTRAINT fk_attachment_post FOREIGN KEY (post_id) REFERENCES blog_post (id) ON DELETE RESTRICT,
    CONSTRAINT ck_attachment_key CHECK (CHAR_LENGTH(TRIM(storage_key)) > 0),
    CONSTRAINT ck_attachment_mime CHECK (mime_type IN ('image/png', 'image/jpeg', 'image/webp')),
    CONSTRAINT ck_attachment_size CHECK (byte_size BETWEEN 1 AND 10485760)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='内容私有目录中的图片元数据';

-- Optional sample data for a new, isolated development database.
USE blog_140;
SET NAMES utf8mb4;
SET SESSION time_zone = '+00:00';
START TRANSACTION;

INSERT INTO blog_category (id, name) VALUES (1, '技术'), (2, '生活'), (3, '阅读');
INSERT INTO blog_tag (id, name) VALUES (1, '写作'), (2, 'Markdown'), (3, '散步'), (4, '编程'), (5, '阅读');

INSERT INTO blog_post (id,kind,slug,title,summary,body_md,category_id,state,entry_date,published_at) VALUES
(1,'NOTE','a-small-place','给文字留一块安静的地方','关于搭建这本在线笔记的初衷，以及我想留下的东西。',
'有些东西放在收藏夹里，就再也没打开过。比如一篇讲解编译器的长文，一张通往旧码头的地图，还有几句读到一半的诗。

我想给这些零散的东西留一个位置。每次记下一点，过一阵再回来看看。

## 为什么是博客

写给自己看的笔记，可以省掉很多细节。写给别人看时，我就得把中间漏掉的几步补齐。经常是写到一半，才发现自己并没有弄懂。

## 让笔记彼此相连

这本笔记用 Markdown 写作。我会在文中留下一条通往[另一篇笔记](/notes/links)的路。也许下次回来，正好能沿着它找回当时的想法。',2,'PUBLISHED','2026-12-28','2026-12-28 01:00:00'),
(2,'NOTE','links','用 Markdown 把笔记连起来','一个普通的站内链接，也可以成为知识图谱里的一条边。',
'整理笔记时，我常常先问自己，这件事上一次在哪里见过？

## 一个小例子

写下一个指向[读书笔记](/notes/margins)的链接。渲染时它是正文里的一小段文字，切到图谱时，它变成两篇笔记之间的连线。

```markdown
[读书笔记](/notes/margins)
```

代码块是示例，不会额外产生连线。即使在正文中多次提起[同一篇文章](/notes/margins)，图谱里也只留一条边。',1,'PUBLISHED','2026-12-21','2026-12-21 01:00:00'),
(3,'NOTE','winter-walk','冬日散步，沿河走到天黑','天色暗得很快，桥下第一盏灯亮起来的时候，水面还是蓝的。',
'下午四点出门，沿着河边一直往西走。平日骑车五分钟就经过的地方，今天慢慢走了二十分钟。

堤岸边有一排树，树下落了许多小小的果子。一个孩子蹲在那里，把它们排成一条弯弯曲曲的线。

回家后把这段路写在[自己的小站](/notes/a-small-place)里。下次下雪的时候，想再走一遍。',2,'PUBLISHED','2026-12-14','2026-12-14 01:00:00'),
(4,'NOTE','margins','读书时，我在页边写什么','重读一本旧书，遇见几年前在页边留下的问题。',
'翻开旧书，最先读到的是铅笔留下的一个问号。当时为什么没看懂这一段，已经记不起来了。

最近我给自己定了一个小习惯，每次只记三样东西。

- 一句想读给朋友听的话
- 一个还没有想明白的问题
- 一件可以马上试一试的小事

第三项尤其有用。比如今天，读完就出门[走了一段路](/notes/winter-walk)。',3,'PUBLISHED','2026-11-30','2026-11-30 01:00:00'),
(5,'NOTE','loopback','一次请求的往返','从浏览器到 Java，再到 C++，看看一张图谱是怎样画出来的。',
'打开图谱页，浏览器只发出一次图谱查询。

## 先拿到公开笔记

Java 从 MySQL 里读出已发布的笔记，再从 Markdown 中提取[站内链接](/notes/links)。只把编号和引用目标交给 C++。

## 再把关系交还给页面

C++ 去掉重复边，算好每篇笔记被谁引用。Java 把这些关系和标题组合起来，返回给浏览器。哪怕计算服务暂时停下，普通文章也依然能读。',1,'PUBLISHED','2026-11-12','2026-11-12 01:00:00');

INSERT INTO blog_post_tag (post_id,tag_id) VALUES (1,1),(2,2),(2,4),(3,3),(4,5),(4,1),(5,4);
INSERT INTO blog_post (kind,slug,title,body_md) VALUES ('NOTE','private-draft','未发布的草稿','仅用于本地可见性测试。');
COMMIT;

-- Optional, re-runnable memo samples for the local course demo.
USE blog_140;
SET NAMES utf8mb4;
SET SESSION time_zone = '+00:00';
START TRANSACTION;
SET @memo2 = '今天给笔记画了张图。两篇文章都指向同一个问题，入度就是 $2$。';
SET @memo1 = '把同一条小路走了三遍，今天才注意到石阶旁的野薄荷。';
INSERT INTO blog_post (kind,body_md,state,entry_date,published_at)
SELECT 'MEMO',@memo1,'PUBLISHED','2026-12-27','2026-12-27 07:00:00'
FROM (SELECT 1 AS n) AS sample LEFT JOIN blog_post p ON p.kind='MEMO' AND p.body_md=@memo1
WHERE p.id IS NULL;
INSERT INTO blog_post (kind,body_md,state,entry_date,published_at)
SELECT 'MEMO',@memo2,'PUBLISHED','2026-12-21','2026-12-21 08:00:00'
FROM (SELECT 1 AS n) AS sample LEFT JOIN blog_post p ON p.kind='MEMO' AND p.body_md=@memo2
WHERE p.id IS NULL;
INSERT INTO blog_post_tag (post_id,tag_id)
SELECT p.id,t.id FROM blog_post p JOIN blog_tag t ON
 (p.body_md=@memo1 AND t.name='散步') OR
 (p.body_md=@memo2 AND t.name='编程')
LEFT JOIN blog_post_tag pt ON pt.post_id=p.id AND pt.tag_id=t.id
WHERE p.kind='MEMO' AND p.state='PUBLISHED' AND pt.post_id IS NULL;
COMMIT;

SELECT kind, state, COUNT(*) AS total FROM blog_post GROUP BY kind, state;
