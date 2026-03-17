-- 增量脚本：消息中心（可直接在现有库执行）
create table if not exists message
(
    id           bigint comment 'id' primary key,
    userId       bigint                             not null comment '接收消息的用户 id',
    content      varchar(512)                       not null comment '消息内容',
    messageType  varchar(32)                        not null comment '消息类型：like/favor/comment/system',
    messageState tinyint  default 0                 not null comment '消息状态：0-未读 1-已读',
    senderId     bigint                             null comment '发送者用户 id',
    pictureId    bigint                             null comment '关联图片 id',
    commentId    bigint                             null comment '关联评论 id',
    createTime   datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime   datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete     tinyint  default 0                 not null comment '是否删除',
    index idx_userId (userId),
    index idx_messageState (messageState),
    index idx_messageType (messageType),
    index idx_createTime (createTime)
) comment '用户消息' collate = utf8mb4_unicode_ci;
