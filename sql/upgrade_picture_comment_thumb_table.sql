-- ?? picture_comment_thumb??????????? MySQL 5.7 / 8.0?
-- ???????????????????

SET @db = DATABASE();
SET @table_exists = (
    SELECT COUNT(1)
    FROM information_schema.tables
    WHERE table_schema = @db
      AND table_name = 'picture_comment_thumb'
);

SET @sql_table_notice = IF(
    @table_exists = 1,
    'SELECT ''table picture_comment_thumb exists''',
    'SELECT ''skip: table picture_comment_thumb not exists, run create_table.sql first'''
);
PREPARE stmt FROM @sql_table_notice;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 1) ??????????????
SET @sql_add_userId = IF(
    @table_exists = 0 OR EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'userId'
    ),
    'SELECT ''skip column userId''',
    'ALTER TABLE picture_comment_thumb ADD COLUMN userId BIGINT NOT NULL COMMENT ''??id'''
);
PREPARE stmt FROM @sql_add_userId;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_add_commentId = IF(
    @table_exists = 0 OR EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'commentId'
    ),
    'SELECT ''skip column commentId''',
    'ALTER TABLE picture_comment_thumb ADD COLUMN commentId BIGINT NOT NULL COMMENT ''??id'''
);
PREPARE stmt FROM @sql_add_commentId;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_add_createTime = IF(
    @table_exists = 0 OR EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'createTime'
    ),
    'SELECT ''skip column createTime''',
    'ALTER TABLE picture_comment_thumb ADD COLUMN createTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT ''????'''
);
PREPARE stmt FROM @sql_add_createTime;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_add_updateTime = IF(
    @table_exists = 0 OR EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'updateTime'
    ),
    'SELECT ''skip column updateTime''',
    'ALTER TABLE picture_comment_thumb ADD COLUMN updateTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT ''????'''
);
PREPARE stmt FROM @sql_add_updateTime;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_add_isDelete = IF(
    @table_exists = 0 OR EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'isDelete'
    ),
    'SELECT ''skip column isDelete''',
    'ALTER TABLE picture_comment_thumb ADD COLUMN isDelete TINYINT DEFAULT 0 NOT NULL COMMENT ''????'''
);
PREPARE stmt FROM @sql_add_isDelete;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 2) ???????????????????
SET @sql_modify_id = IF(
    @table_exists = 1 AND EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'id'
    ),
    'ALTER TABLE picture_comment_thumb MODIFY COLUMN id BIGINT COMMENT ''id''',
    'SELECT ''skip modify id'''
);
PREPARE stmt FROM @sql_modify_id;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_modify_userId = IF(
    @table_exists = 1 AND EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'userId'
    ),
    'ALTER TABLE picture_comment_thumb MODIFY COLUMN userId BIGINT NOT NULL COMMENT ''??id''',
    'SELECT ''skip modify userId'''
);
PREPARE stmt FROM @sql_modify_userId;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_modify_commentId = IF(
    @table_exists = 1 AND EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'commentId'
    ),
    'ALTER TABLE picture_comment_thumb MODIFY COLUMN commentId BIGINT NOT NULL COMMENT ''??id''',
    'SELECT ''skip modify commentId'''
);
PREPARE stmt FROM @sql_modify_commentId;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_modify_createTime = IF(
    @table_exists = 1 AND EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'createTime'
    ),
    'ALTER TABLE picture_comment_thumb MODIFY COLUMN createTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT ''????''',
    'SELECT ''skip modify createTime'''
);
PREPARE stmt FROM @sql_modify_createTime;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_modify_updateTime = IF(
    @table_exists = 1 AND EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'updateTime'
    ),
    'ALTER TABLE picture_comment_thumb MODIFY COLUMN updateTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT ''????''',
    'SELECT ''skip modify updateTime'''
);
PREPARE stmt FROM @sql_modify_updateTime;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_modify_isDelete = IF(
    @table_exists = 1 AND EXISTS (
        SELECT 1
        FROM information_schema.columns
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND column_name = 'isDelete'
    ),
    'ALTER TABLE picture_comment_thumb MODIFY COLUMN isDelete TINYINT DEFAULT 0 NOT NULL COMMENT ''????''',
    'SELECT ''skip modify isDelete'''
);
PREPARE stmt FROM @sql_modify_isDelete;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 3) ??????????????
SET @sql_add_uk = IF(
    @table_exists = 0 OR EXISTS (
        SELECT 1
        FROM information_schema.statistics
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND index_name = 'uk_userId_commentId'
    ),
    'SELECT ''skip uk_userId_commentId''',
    'ALTER TABLE picture_comment_thumb ADD UNIQUE KEY uk_userId_commentId (userId, commentId)'
);
PREPARE stmt FROM @sql_add_uk;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_add_idx_comment = IF(
    @table_exists = 0 OR EXISTS (
        SELECT 1
        FROM information_schema.statistics
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND index_name = 'idx_commentId'
    ),
    'SELECT ''skip idx_commentId''',
    'ALTER TABLE picture_comment_thumb ADD INDEX idx_commentId (commentId)'
);
PREPARE stmt FROM @sql_add_idx_comment;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql_add_idx_user = IF(
    @table_exists = 0 OR EXISTS (
        SELECT 1
        FROM information_schema.statistics
        WHERE table_schema = @db
          AND table_name = 'picture_comment_thumb'
          AND index_name = 'idx_userId'
    ),
    'SELECT ''skip idx_userId''',
    'ALTER TABLE picture_comment_thumb ADD INDEX idx_userId (userId)'
);
PREPARE stmt FROM @sql_add_idx_user;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
