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
