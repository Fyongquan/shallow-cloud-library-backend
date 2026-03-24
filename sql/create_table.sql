-- 创建数据库
create database if not exists `shallow-cloud-library`;

-- 使用数据库
use `shallow-cloud-library`;

-- 重建表（清空旧数据）
drop table if exists picture_comment_thumb;
drop table if exists picture_comment;
drop table if exists user_ai_chat_message;
drop table if exists user_ai_chat_session;
drop table if exists message;
drop table if exists user_score_record;
drop table if exists picture_favor;
drop table if exists thumb;
drop table if exists space_user;
drop table if exists picture;
drop table if exists space;
drop table if exists user;

-- 1. 用户表
create table if not exists user
(
    id            bigint auto_increment comment 'id' primary key,
    userAccount   varchar(256)                           not null comment '账号',
    userPassword  varchar(512)                           not null comment '密码',
    userName      varchar(256)                           null comment '昵称',
    userAvatar    varchar(1024)                          null comment '头像',
    userProfile   varchar(512)                           null comment '简介',
    userRole      varchar(256) default 'user'            not null comment '角色',
    vipExpireTime datetime                               null comment '会员过期时间',
    vipCode       varchar(128)                           null comment '会员兑换码',
    vipNumber     bigint                                 null comment '会员编号',
    userScore     bigint       default 0                 not null comment '积分余额',
    editTime      datetime     default CURRENT_TIMESTAMP not null comment '编辑时间',
    createTime    datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime    datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete      tinyint      default 0                 not null comment '是否删除',
    unique key uk_userAccount (userAccount),
    index idx_userName (userName)
) comment '用户表' collate = utf8mb4_unicode_ci;

-- 2. 用户积分流水
create table if not exists user_score_record
(
    id          bigint comment 'id' primary key,
    userId      bigint                             not null comment '用户id',
    scoreChange int                                not null comment '积分变更值',
    scoreBefore bigint                             not null comment '变更前积分',
    scoreAfter  bigint                             not null comment '变更后积分',
    bizType     varchar(64)                        not null comment '业务类型',
    bizKey      varchar(128)                       null comment '业务键',
    description varchar(255)                       null comment '说明',
    createTime  datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime  datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete    tinyint  default 0                 not null comment '是否删除',
    unique key uk_user_biz_key (userId, bizType, bizKey),
    index idx_userId_createTime (userId, createTime),
    index idx_bizType (bizType)
) comment '积分流水表' collate = utf8mb4_unicode_ci;

-- 3. 空间表
create table if not exists space
(
    id         bigint comment 'id' primary key,
    spaceName  varchar(128)                       null comment '空间名称',
    spaceLevel int      default 0                 null comment '空间级别',
    spaceType  int      default 0                 not null comment '空间类型',
    maxSize    bigint   default 0                 null comment '最大容量',
    maxCount   bigint   default 0                 null comment '最大数量',
    totalSize  bigint   default 0                 null comment '已用容量',
    totalCount bigint   default 0                 null comment '已用数量',
    userId     bigint                             not null comment '创建人id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    editTime   datetime default CURRENT_TIMESTAMP not null comment '编辑时间',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete   tinyint  default 0                 not null comment '是否删除',
    index idx_userId (userId),
    index idx_spaceName (spaceName),
    index idx_spaceLevel (spaceLevel),
    index idx_spaceType (spaceType)
) comment '空间表' collate = utf8mb4_unicode_ci;

-- 4. 图片表
create table if not exists picture
(
    id              bigint auto_increment comment 'id' primary key,
    url             varchar(512)                       not null comment '图片url',
    thumbnailUrl    varchar(512)                       null comment '缩略图url',
    name            varchar(128)                       not null comment '名称',
    introduction    varchar(512)                       null comment '简介',
    category        varchar(64)                        null comment '分类',
    tags            varchar(512)                       null comment '标签JSON',
    picSize         bigint                             null comment '大小',
    picWidth        int                                null comment '宽度',
    picHeight       int                                null comment '高度',
    picScale        double                             null comment '宽高比',
    picFormat       varchar(32)                        null comment '格式',
    picColor        varchar(16)                        null comment '主色调',
    picColorPalette text                               null comment '代表色JSON',
    reviewStatus    int      default 0                 not null comment '审核状态',
    reviewMessage   varchar(512)                       null comment '审核信息',
    reviewerId      bigint                             null comment '审核人id',
    reviewTime      datetime                           null comment '审核时间',
    publishToPublic tinyint  default 0                 not null comment '是否公开',
    spaceId         bigint                             null comment '空间id',
    userId          bigint                             not null comment '创建人id',
    createTime      datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    editTime        datetime default CURRENT_TIMESTAMP not null comment '编辑时间',
    updateTime      datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete        tinyint  default 0                 not null comment '是否删除',
    index idx_name (name),
    index idx_introduction (introduction),
    index idx_category (category),
    index idx_tags (tags),
    index idx_userId (userId),
    index idx_reviewStatus (reviewStatus),
    index idx_publishToPublic (publishToPublic),
    index idx_spaceId (spaceId)
) comment '图片表' collate = utf8mb4_unicode_ci;

-- 5. 空间成员表
create table if not exists space_user
(
    id         bigint auto_increment comment 'id' primary key,
    spaceId    bigint                                 not null comment '空间id',
    userId     bigint                                 not null comment '用户id',
    spaceRole  varchar(128) default 'viewer'          null comment '空间角色',
    createTime datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    unique key uk_spaceId_userId (spaceId, userId),
    index idx_spaceId (spaceId),
    index idx_userId (userId)
) comment '空间成员表' collate = utf8mb4_unicode_ci;

-- 6. 图片点赞表
create table if not exists thumb
(
    id         bigint comment 'id' primary key,
    userId     bigint                             not null comment '用户id',
    pictureId  bigint                             not null comment '图片id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete   tinyint  default 0                 not null comment '是否删除',
    unique key uk_userId_pictureId (userId, pictureId),
    index idx_pictureId (pictureId),
    index idx_userId (userId)
) comment '图片点赞表' collate = utf8mb4_unicode_ci;

-- 7. 图片收藏表
create table if not exists picture_favor
(
    id         bigint comment 'id' primary key,
    userId     bigint                             not null comment '用户id',
    pictureId  bigint                             not null comment '图片id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete   tinyint  default 0                 not null comment '是否删除',
    unique key uk_userId_pictureId (userId, pictureId),
    index idx_pictureId (pictureId),
    index idx_userId (userId)
) comment '图片收藏表' collate = utf8mb4_unicode_ci;

-- 8. 图片评论表
create table if not exists picture_comment
(
    id          bigint comment 'id' primary key,
    userId      bigint                             not null comment '用户id',
    pictureId   bigint                             not null comment '图片id',
    parentId    bigint   default 0                 not null comment '父评论id',
    rootId      bigint   default 0                 not null comment '根评论id',
    replyUserId bigint                             null comment '被回复用户id',
    content     varchar(1024)                      not null comment '评论内容',
    createTime  datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime  datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete    tinyint  default 0                 not null comment '是否删除',
    index idx_pictureId (pictureId),
    index idx_userId (userId),
    index idx_parentId (parentId),
    index idx_rootId (rootId)
) comment '图片评论表' collate = utf8mb4_unicode_ci;

-- 9. 评论点赞表
create table if not exists picture_comment_thumb
(
    id         bigint comment 'id' primary key,
    userId     bigint                             not null comment '用户id',
    commentId  bigint                             not null comment '评论id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete   tinyint  default 0                 not null comment '是否删除',
    unique key uk_userId_commentId (userId, commentId),
    index idx_commentId (commentId),
    index idx_userId (userId)
) comment '评论点赞表' collate = utf8mb4_unicode_ci;

-- 10. 消息表
create table if not exists message
(
    id           bigint comment 'id' primary key,
    userId       bigint                             not null comment '接收用户id',
    content      varchar(512)                       not null comment '消息内容',
    messageType  varchar(32)                        not null comment '消息类型',
    messageState tinyint  default 0                 not null comment '消息状态',
    senderId     bigint                             null comment '发送者id',
    pictureId    bigint                             null comment '图片id',
    commentId    bigint                             null comment '评论id',
    createTime   datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime   datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete     tinyint  default 0                 not null comment '是否删除',
    index idx_userId (userId),
    index idx_messageState (messageState),
    index idx_messageType (messageType),
    index idx_createTime (createTime)
) comment '消息表' collate = utf8mb4_unicode_ci;

-- 11. AI会话表
create table if not exists user_ai_chat_session
(
    id             bigint comment 'id' primary key,
    userId         bigint                             not null comment '用户id',
    conversationId varchar(64)                        not null comment '会话id',
    chatType       varchar(32)                        not null comment '会话类型',
    title          varchar(128)                       null comment '会话标题',
    isPinned       tinyint  default 0                 not null comment '是否置顶',
    createTime     datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete       tinyint  default 0                 not null comment '是否删除',
    unique key uk_conversationId (conversationId),
    index idx_userId_chatType_pinned (userId, chatType, isPinned),
    index idx_userId_chatType (userId, chatType),
    index idx_updateTime (updateTime)
) comment 'AI会话表' collate = utf8mb4_unicode_ci;

-- 12. AI消息表
create table if not exists user_ai_chat_message
(
    id             bigint comment 'id' primary key,
    userId         bigint                             not null comment '用户id',
    conversationId varchar(64)                        not null comment '会话id',
    roleType       varchar(16)                        not null comment '消息角色',
    content        varchar(2048)                      not null comment '消息内容',
    createTime     datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete       tinyint  default 0                 not null comment '是否删除',
    index idx_userId_conversationId (userId, conversationId),
    index idx_conversationId_createTime (conversationId, createTime)
) comment 'AI消息表' collate = utf8mb4_unicode_ci;
