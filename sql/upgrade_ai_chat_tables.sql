-- AI 助手增量表结构（day30）

create table if not exists user_ai_chat_session
(
    id             bigint comment 'id' primary key,
    userId         bigint                             not null comment '用户 id',
    conversationId varchar(64)                        not null comment '会话 id',
    chatType       varchar(32)                        not null comment '会话类型：CS / DRAW',
    title          varchar(128)                       null comment '会话标题',
    createTime     datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete       tinyint  default 0                 not null comment '是否删除',
    unique key uk_conversationId (conversationId),
    index idx_userId_chatType (userId, chatType),
    index idx_updateTime (updateTime)
) comment 'AI 助手会话' collate = utf8mb4_unicode_ci;

create table if not exists user_ai_chat_message
(
    id             bigint comment 'id' primary key,
    userId         bigint                             not null comment '用户 id',
    conversationId varchar(64)                        not null comment '会话 id',
    roleType       varchar(16)                        not null comment '消息角色：USER / ASSISTANT / SYSTEM',
    content        varchar(2048)                      not null comment '消息内容',
    createTime     datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete       tinyint  default 0                 not null comment '是否删除',
    index idx_userId_conversationId (userId, conversationId),
    index idx_conversationId_createTime (conversationId, createTime)
) comment 'AI 助手消息' collate = utf8mb4_unicode_ci;
