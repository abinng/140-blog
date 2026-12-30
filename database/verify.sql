-- 140-blog | Read-only checks after schema.sql
USE blog_140;
SELECT TABLE_NAME, COUNT(*) AS columns_found
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('blog_post','blog_category','blog_tag','blog_post_tag','blog_attachment')
GROUP BY TABLE_NAME ORDER BY TABLE_NAME;

SELECT CONSTRAINT_TYPE, COUNT(*) AS constraints_found
FROM information_schema.TABLE_CONSTRAINTS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN ('blog_post','blog_category','blog_tag','blog_post_tag','blog_attachment')
GROUP BY CONSTRAINT_TYPE ORDER BY CONSTRAINT_TYPE;

SELECT TABLE_NAME, COLUMN_NAME, REFERENCED_TABLE_NAME, REFERENCED_COLUMN_NAME
FROM information_schema.KEY_COLUMN_USAGE
WHERE TABLE_SCHEMA = DATABASE() AND REFERENCED_TABLE_NAME IS NOT NULL
  AND TABLE_NAME IN ('blog_post','blog_post_tag','blog_attachment')
ORDER BY TABLE_NAME, COLUMN_NAME;
