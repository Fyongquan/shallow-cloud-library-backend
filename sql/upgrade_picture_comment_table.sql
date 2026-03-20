-- 增量脚本：图片评论三级结构 + 回复对象
ALTER TABLE picture_comment
    ADD COLUMN parentId BIGINT NOT NULL DEFAULT 0 COMMENT '父评论 id，0 表示一级评论',
    ADD COLUMN rootId BIGINT NOT NULL DEFAULT 0 COMMENT '一级评论 id，0 表示一级评论',
    ADD COLUMN replyUserId BIGINT NULL COMMENT '被回复用户 id';

-- 创建索引
CREATE INDEX idx_parentId ON picture_comment (parentId);
CREATE INDEX idx_rootId ON picture_comment (rootId);