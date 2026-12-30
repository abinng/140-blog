-- 140-blog | MySQL 8.0.20 | First installation in an empty database.
-- Run once. Existing tables are never dropped or replaced.
SET NAMES utf8mb4;
SET SESSION time_zone = '+00:00';
CREATE DATABASE IF NOT EXISTS blog_140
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
