ALTER TABLE `user`
    ADD COLUMN userScore BIGINT NOT NULL DEFAULT 0 COMMENT '用户积分余额';

CREATE TABLE IF NOT EXISTS user_score_record
(
    id          BIGINT COMMENT 'id' PRIMARY KEY,
    userId      BIGINT                             NOT NULL COMMENT '用户 id',
    scoreChange INT                                NOT NULL COMMENT '积分变更值，正数增加，负数扣减',
    scoreBefore BIGINT                             NOT NULL COMMENT '变更前积分',
    scoreAfter  BIGINT                             NOT NULL COMMENT '变更后积分',
    bizType     VARCHAR(64)                        NOT NULL COMMENT '业务类型',
    bizKey      VARCHAR(128)                       NULL COMMENT '业务幂等键',
    description VARCHAR(255)                       NULL COMMENT '积分变更说明',
    createTime  DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL COMMENT '创建时间',
    updateTime  DATETIME DEFAULT CURRENT_TIMESTAMP NOT NULL ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    isDelete    TINYINT  DEFAULT 0                 NOT NULL COMMENT '是否删除',
    UNIQUE KEY uk_user_biz_key (userId, bizType, bizKey),
    INDEX idx_userId_createTime (userId, createTime),
    INDEX idx_bizType (bizType)
) COMMENT '用户积分流水' COLLATE = utf8mb4_unicode_ci;