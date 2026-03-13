-- 切换数据库
USE `shallow-cloud-library`;

-- 1. 图片表扩展：审核能力
-- 如果报错“Duplicate column name”，说明你之前已经加过这些字段了，可以直接跳过这一段
ALTER TABLE picture
    ADD COLUMN reviewStatus INT DEFAULT 0 NOT NULL COMMENT '审核状态：0-待审核; 1-通过; 2-拒绝',
    ADD COLUMN reviewMessage VARCHAR(512) NULL COMMENT '审核信息',
    ADD COLUMN reviewerId BIGINT NULL COMMENT '审核人 ID',
    ADD COLUMN reviewTime DATETIME NULL COMMENT '审核时间';

CREATE INDEX idx_reviewStatus ON picture (reviewStatus);

-- 2. 图片表扩展：缩略图、空间与颜色能力
ALTER TABLE picture
    ADD COLUMN thumbnailUrl VARCHAR(512) NULL COMMENT '缩略图 url',
    ADD COLUMN spaceId BIGINT NULL COMMENT '空间 id（为空表示公共空间）',
    ADD COLUMN publishToPublic TINYINT DEFAULT 0 NOT NULL COMMENT '是否同步到公共图库：0-否 1-是',
    ADD COLUMN picColor VARCHAR(16) NULL COMMENT '图片主色调';

CREATE INDEX idx_spaceId ON picture (spaceId);
CREATE INDEX idx_publishToPublic ON picture (publishToPublic);

-- 3. 空间表
CREATE TABLE IF NOT EXISTS space
(
    id         BIGINT AUTO_INCREMENT COMMENT 'id' PRIMARY KEY,
    spaceName  VARCHAR(128)                       NULL COMMENT '空间名称',
    spaceLevel INT      DEFAULT 0                  NULL COMMENT '空间级别：0-普通版 1-专业版 2-旗舰版',
    maxSize    BIGINT   DEFAULT 0                  NULL COMMENT '空间图片的最大总大小',
    maxCount   BIGINT   DEFAULT 0                  NULL COMMENT '空间图片的最大数量',
    totalSize  BIGINT   DEFAULT 0                  NULL COMMENT '当前空间下图片的总大小',
    totalCount BIGINT   DEFAULT 0                  NULL COMMENT '当前空间下的图片数量',
    userId     BIGINT                              NOT NULL COMMENT '创建用户 id',
    createTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
    editTime   DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '编辑时间',
    updateTime DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    isDelete   TINYINT  DEFAULT 0                  NOT NULL COMMENT '是否删除',
    spaceType  INT      DEFAULT 0                  NOT NULL COMMENT '空间类型：0-私有 1-团队',
    INDEX idx_userId (userId),
    INDEX idx_spaceName (spaceName),
    INDEX idx_spaceLevel (spaceLevel),
    INDEX idx_spaceType (spaceType)
) COMMENT '空间' COLLATE = utf8mb4_unicode_ci;

-- 4. 空间成员表
CREATE TABLE IF NOT EXISTS space_user
(
    id         BIGINT AUTO_INCREMENT COMMENT 'id' PRIMARY KEY,
    spaceId    BIGINT                                  NOT NULL COMMENT '空间 id',
    userId     BIGINT                                  NOT NULL COMMENT '用户 id',
    spaceRole  VARCHAR(128) DEFAULT 'viewer'           NULL COMMENT '空间角色：viewer/editor/admin',
    createTime DATETIME     DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
    updateTime DATETIME     DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_spaceId_userId (spaceId, userId),
    INDEX idx_spaceId (spaceId),
    INDEX idx_userId (userId)
) COMMENT '空间用户关联' COLLATE = utf8mb4_unicode_ci;

-- 5. 用户表扩展
ALTER TABLE user
    ADD COLUMN vipExpireTime DATETIME NULL COMMENT '会员过期时间',
    ADD COLUMN vipCode VARCHAR(128) NULL COMMENT '会员兑换码',
    ADD COLUMN vipNumber BIGINT NULL COMMENT '会员编号';