-- 创建库
create database if not exists `shallow-cloud-library`;

-- 切换库
use `shallow-cloud-library`;

-- 如果表已存在则删除（注意：这会清空表内数据）
drop table if exists picture_comment;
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
    userName      varchar(256)                           null comment '用户昵称',
    userAvatar    varchar(1024)                          null comment '用户头像',
    userProfile   varchar(512)                           null comment '用户简介',
    userRole      varchar(256) default 'user'            not null comment '用户角色：user/admin',
    vipExpireTime datetime                               null comment '会员过期时间',
    vipCode       varchar(128)                           null comment '会员兑换码',
    vipNumber     bigint                                 null comment '会员编号',
    editTime      datetime     default CURRENT_TIMESTAMP not null comment '编辑时间',
    createTime    datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime    datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete      tinyint      default 0                 not null comment '是否删除',
    UNIQUE KEY uk_userAccount (userAccount),
    INDEX idx_userName (userName)
) comment '用户' collate = utf8mb4_unicode_ci;

-- 2. 空间表
create table if not exists space
(
    id         bigint comment 'id' primary key,
    spaceName  varchar(128)                       null comment '空间名称',
    spaceLevel int      default 0                 null comment '空间级别：0-普通版 1-专业版 2-旗舰版',
    spaceType  int      default 0                 not null comment '空间类型：0-私有 1-团队',
    maxSize    bigint   default 0                 null comment '空间图片的最大总大小',
    maxCount   bigint   default 0                 null comment '空间图片的最大数量',
    totalSize  bigint   default 0                 null comment '当前空间下图片的总大小',
    totalCount bigint   default 0                 null comment '当前空间下的图片数量',
    userId     bigint                             not null comment '创建用户 id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    editTime   datetime default CURRENT_TIMESTAMP not null comment '编辑时间',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete   tinyint  default 0                 not null comment '是否删除',
    index idx_userId (userId),
    index idx_spaceName (spaceName),
    index idx_spaceLevel (spaceLevel),
    index idx_spaceType (spaceType)
) comment '空间' collate = utf8mb4_unicode_ci;

-- 3. 图片表
create table if not exists picture
(
    id              bigint auto_increment comment 'id' primary key,
    url             varchar(512)                       not null comment '图片 url',
    thumbnailUrl    varchar(512)                       null comment '缩略图 url',
    name            varchar(128)                       not null comment '图片名称',
    introduction    varchar(512)                       null comment '简介',
    category        varchar(64)                        null comment '分类',
    tags            varchar(512)                       null comment '标签（JSON 数组）',
    picSize         bigint                             null comment '图片体积',
    picWidth        int                                null comment '图片宽度',
    picHeight       int                                null comment '图片高度',
    picScale        double                             null comment '图片宽高比例',
    picFormat       varchar(32)                        null comment '图片格式',
    picColor        varchar(16)                        null comment '图片主色调',
    picColorPalette text                               null comment '图片代表色调色盘（JSON 数组）',
    reviewStatus    int      default 0                 not null comment '审核状态：0-待审核; 1-通过; 2-拒绝',
    reviewMessage   varchar(512)                       null comment '审核信息',
    reviewerId      bigint                             null comment '审核人 ID',
    reviewTime      datetime                           null comment '审核时间',
    publishToPublic tinyint  default 0                 not null comment '是否同步到公共图库：0-否 1-是',
    spaceId         bigint                             null comment '空间 id（为空表示公共空间）',
    userId          bigint                             not null comment '创建用户 id',
    createTime      datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    editTime        datetime default CURRENT_TIMESTAMP not null comment '编辑时间',
    updateTime      datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete        tinyint  default 0                 not null comment '是否删除',
    INDEX idx_name (name),
    INDEX idx_introduction (introduction),
    INDEX idx_category (category),
    INDEX idx_tags (tags),
    INDEX idx_userId (userId),
    INDEX idx_reviewStatus (reviewStatus),
    INDEX idx_publishToPublic (publishToPublic),
    INDEX idx_spaceId (spaceId)
) comment '图片' collate = utf8mb4_unicode_ci;

-- 4. 空间成员关联表
create table if not exists space_user
(
    id         bigint auto_increment comment 'id' primary key,
    spaceId    bigint                             not null comment '空间 id',
    userId     bigint                             not null comment '用户 id',
    spaceRole  varchar(128) default 'viewer'      null comment '空间角色：viewer/editor/admin',
    createTime datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    UNIQUE KEY uk_spaceId_userId (spaceId, userId),
    INDEX idx_spaceId (spaceId),
    INDEX idx_userId (userId)
) comment '空间用户关联' collate = utf8mb4_unicode_ci;

-- 5. 图片点赞表
create table if not exists thumb
(
    id         bigint comment 'id' primary key,
    userId     bigint                             not null comment '用户 id',
    pictureId  bigint                             not null comment '图片 id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete   tinyint  default 0                 not null comment '是否删除',
    unique key uk_userId_pictureId (userId, pictureId),
    index idx_pictureId (pictureId),
    index idx_userId (userId)
) comment '图片点赞' collate = utf8mb4_unicode_ci;

-- 6. 图片收藏表
create table if not exists picture_favor
(
    id         bigint comment 'id' primary key,
    userId     bigint                             not null comment '用户 id',
    pictureId  bigint                             not null comment '图片 id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete   tinyint  default 0                 not null comment '是否删除',
    unique key uk_userId_pictureId (userId, pictureId),
    index idx_pictureId (pictureId),
    index idx_userId (userId)
) comment '图片收藏' collate = utf8mb4_unicode_ci;

-- 7. 图片评论表
create table if not exists picture_comment
(
    id         bigint comment 'id' primary key,
    userId     bigint                             not null comment '用户 id',
    pictureId  bigint                             not null comment '图片 id',
    content    varchar(1024)                      not null comment '评论内容',
    createTime datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete   tinyint  default 0                 not null comment '是否删除',
    index idx_pictureId (pictureId),
    index idx_userId (userId)
) comment '图片评论' collate = utf8mb4_unicode_ci;