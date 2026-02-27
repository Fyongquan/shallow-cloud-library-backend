-- 增量升级脚本
-- 用途：在旧版 shallow_cloud_library 数据库基础上，补齐 day5 ~ day11 对应的表结构和字段
-- 建议：执行前先备份数据库，再按顺序执行本脚本

use shallow_cloud_library;

-- 1. 图片表扩展：审核能力
alter table picture
    add column if not exists reviewStatus int default 0 not null comment '审核状态：0-待审核; 1-通过; 2-拒绝',
    add column if not exists reviewMessage varchar(512) null comment '审核信息',
    add column if not exists reviewerId bigint null comment '审核人 ID',
    add column if not exists reviewTime datetime null comment '审核时间';

create index if not exists idx_reviewStatus on picture (reviewStatus);

-- 2. 图片表扩展：缩略图、空间与颜色能力
alter table picture
    add column if not exists thumbnailUrl varchar(512) null comment '缩略图 url',
    add column if not exists spaceId bigint null comment '空间 id（为空表示公共空间）',
    add column if not exists picColor varchar(16) null comment '图片主色调';

create index if not exists idx_spaceId on picture (spaceId);

-- 3. 空间表：支持私有空间 / 团队空间 / 配额统计
create table if not exists space
(
    id         bigint auto_increment comment 'id' primary key,
    spaceName  varchar(128)                       null comment '空间名称',
    spaceLevel int      default 0                 null comment '空间级别：0-普通版 1-专业版 2-旗舰版',
    maxSize    bigint   default 0                 null comment '空间图片的最大总大小',
    maxCount   bigint   default 0                 null comment '空间图片的最大数量',
    totalSize  bigint   default 0                 null comment '当前空间下图片的总大小',
    totalCount bigint   default 0                 null comment '当前空间下的图片数量',
    userId     bigint                             not null comment '创建用户 id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    editTime   datetime default CURRENT_TIMESTAMP not null comment '编辑时间',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete   tinyint  default 0                 not null comment '是否删除',
    spaceType  int      default 0                 not null comment '空间类型：0-私有 1-团队',
    index idx_userId (userId),
    index idx_spaceName (spaceName),
    index idx_spaceLevel (spaceLevel),
    index idx_spaceType (spaceType)
) comment '空间' collate = utf8mb4_unicode_ci;

alter table space
    add column if not exists spaceType int default 0 not null comment '空间类型：0-私有 1-团队';

create index if not exists idx_spaceType on space (spaceType);

-- 4. 空间成员表：团队空间成员管理
create table if not exists space_user
(
    id         bigint auto_increment comment 'id' primary key,
    spaceId    bigint                                 not null comment '空间 id',
    userId     bigint                                 not null comment '用户 id',
    spaceRole  varchar(128) default 'viewer'          null comment '空间角色：viewer/editor/admin',
    createTime datetime     default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    unique key uk_spaceId_userId (spaceId, userId),
    index idx_spaceId (spaceId),
    index idx_userId (userId)
) comment '空间用户关联' collate = utf8mb4_unicode_ci;

-- 5. 用户表扩展：会员字段
alter table user
    add column if not exists vipExpireTime datetime null comment '会员过期时间',
    add column if not exists vipCode varchar(128) null comment '会员兑换码',
    add column if not exists vipNumber bigint null comment '会员编号';
