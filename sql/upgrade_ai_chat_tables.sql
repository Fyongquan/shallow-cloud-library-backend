-- AI 助手增量升级脚本（仅更新，不建表）
-- 用于已存在的 user_ai_chat_session / user_ai_chat_message 表

USE `shallow-cloud-library`;

-- 1) 新增会话置顶字段 isPinned（若不存在）
SET @col_exists := (
    SELECT COUNT(1)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'user_ai_chat_session'
      AND COLUMN_NAME = 'isPinned'
);
SET @sql_add_col := IF(
    @col_exists = 0,
    'ALTER TABLE user_ai_chat_session ADD COLUMN isPinned TINYINT NOT NULL DEFAULT 0 COMMENT ''是否置顶：0-否 1-是'' AFTER title',
    'SELECT ''column isPinned already exists'''
);
PREPARE stmt_add_col FROM @sql_add_col;
EXECUTE stmt_add_col;
DEALLOCATE PREPARE stmt_add_col;

-- 2) 历史数据兜底：把 NULL 回填为 0
UPDATE user_ai_chat_session
SET isPinned = 0
WHERE isPinned IS NULL;

-- 3) 新增置顶排序复合索引（若不存在）
SET @idx_exists := (
    SELECT COUNT(1)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'user_ai_chat_session'
      AND INDEX_NAME = 'idx_userId_chatType_pinned'
);
SET @sql_add_idx := IF(
    @idx_exists = 0,
    'CREATE INDEX idx_userId_chatType_pinned ON user_ai_chat_session (userId, chatType, isPinned)',
    'SELECT ''index idx_userId_chatType_pinned already exists'''
);
PREPARE stmt_add_idx FROM @sql_add_idx;
EXECUTE stmt_add_idx;
DEALLOCATE PREPARE stmt_add_idx;
