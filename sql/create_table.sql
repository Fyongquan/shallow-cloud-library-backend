-- 鍒涘缓搴?
create database if not exists `shallow-cloud-library`;

-- 鍒囨崲搴?
use `shallow-cloud-library`;

-- 濡傛灉琛ㄥ凡瀛樺湪鍒欏垹闄わ紙娉ㄦ剰锛氳繖浼氭竻绌鸿〃鍐呮暟鎹級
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

-- 1. 鐢ㄦ埛琛?
create table if not exists user
(
    id            bigint auto_increment comment 'id' primary key,
    userAccount   varchar(256)                           not null comment '璐﹀彿',
    userPassword  varchar(512)                           not null comment '瀵嗙爜',
    userName      varchar(256)                           null comment '鐢ㄦ埛鏄电О',
    userAvatar    varchar(1024)                          null comment '鐢ㄦ埛澶村儚',
    userProfile   varchar(512)                           null comment '鐢ㄦ埛绠€浠?,
    userRole      varchar(256) default 'user'            not null comment '鐢ㄦ埛瑙掕壊锛歶ser/admin',
    vipExpireTime datetime                               null comment '浼氬憳杩囨湡鏃堕棿',
    vipCode       varchar(128)                           null comment '浼氬憳鍏戞崲鐮?,
    vipNumber     bigint                                 null comment '浼氬憳缂栧彿',
    userScore     bigint       default 0                 not null comment '用户积分余额',
    editTime      datetime     default CURRENT_TIMESTAMP not null comment '缂栬緫鏃堕棿',
    createTime    datetime     default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    updateTime    datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    isDelete      tinyint      default 0                 not null comment '鏄惁鍒犻櫎',
    UNIQUE KEY uk_userAccount (userAccount),
    INDEX idx_userName (userName)
) comment '鐢ㄦ埛' collate = utf8mb4_unicode_ci;

-- 用户积分流水表
create table if not exists user_score_record
(
    id          bigint comment 'id' primary key,
    userId      bigint                             not null comment '用户 id',
    scoreChange int                                not null comment '积分变更值，正数增加，负数扣减',
    scoreBefore bigint                             not null comment '变更前积分',
    scoreAfter  bigint                             not null comment '变更后积分',
    bizType     varchar(64)                        not null comment '业务类型',
    bizKey      varchar(128)                       null comment '业务幂等键',
    description varchar(255)                       null comment '积分变更说明',
    createTime  datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime  datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete    tinyint  default 0                 not null comment '是否删除',
    unique key uk_user_biz_key (userId, bizType, bizKey),
    index idx_userId_createTime (userId, createTime),
    index idx_bizType (bizType)
) comment '用户积分流水' collate = utf8mb4_unicode_ci;

-- 2. 绌洪棿琛?
create table if not exists space
(
    id         bigint comment 'id' primary key,
    spaceName  varchar(128)                       null comment '绌洪棿鍚嶇О',
    spaceLevel int      default 0                 null comment '绌洪棿绾у埆锛?-鏅€氱増 1-涓撲笟鐗?2-鏃楄埌鐗?,
    spaceType  int      default 0                 not null comment '绌洪棿绫诲瀷锛?-绉佹湁 1-鍥㈤槦',
    maxSize    bigint   default 0                 null comment '绌洪棿鍥剧墖鐨勬渶澶ф€诲ぇ灏?,
    maxCount   bigint   default 0                 null comment '绌洪棿鍥剧墖鐨勬渶澶ф暟閲?,
    totalSize  bigint   default 0                 null comment '褰撳墠绌洪棿涓嬪浘鐗囩殑鎬诲ぇ灏?,
    totalCount bigint   default 0                 null comment '褰撳墠绌洪棿涓嬬殑鍥剧墖鏁伴噺',
    userId     bigint                             not null comment '鍒涘缓鐢ㄦ埛 id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    editTime   datetime default CURRENT_TIMESTAMP not null comment '缂栬緫鏃堕棿',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    isDelete   tinyint  default 0                 not null comment '鏄惁鍒犻櫎',
    index idx_userId (userId),
    index idx_spaceName (spaceName),
    index idx_spaceLevel (spaceLevel),
    index idx_spaceType (spaceType)
) comment '绌洪棿' collate = utf8mb4_unicode_ci;

-- 3. 鍥剧墖琛?
create table if not exists picture
(
    id              bigint auto_increment comment 'id' primary key,
    url             varchar(512)                       not null comment '鍥剧墖 url',
    thumbnailUrl    varchar(512)                       null comment '缂╃暐鍥?url',
    name            varchar(128)                       not null comment '鍥剧墖鍚嶇О',
    introduction    varchar(512)                       null comment '绠€浠?,
    category        varchar(64)                        null comment '鍒嗙被',
    tags            varchar(512)                       null comment '鏍囩锛圝SON 鏁扮粍锛?,
    picSize         bigint                             null comment '鍥剧墖浣撶Н',
    picWidth        int                                null comment '鍥剧墖瀹藉害',
    picHeight       int                                null comment '鍥剧墖楂樺害',
    picScale        double                             null comment '鍥剧墖瀹介珮姣斾緥',
    picFormat       varchar(32)                        null comment '鍥剧墖鏍煎紡',
    picColor        varchar(16)                        null comment '鍥剧墖涓昏壊璋?,
    picColorPalette text                               null comment '鍥剧墖浠ｈ〃鑹茶皟鑹茬洏锛圝SON 鏁扮粍锛?,
    reviewStatus    int      default 0                 not null comment '瀹℃牳鐘舵€侊細0-寰呭鏍? 1-閫氳繃; 2-鎷掔粷',
    reviewMessage   varchar(512)                       null comment '瀹℃牳淇℃伅',
    reviewerId      bigint                             null comment '瀹℃牳浜?ID',
    reviewTime      datetime                           null comment '瀹℃牳鏃堕棿',
    publishToPublic tinyint  default 0                 not null comment '鏄惁鍚屾鍒板叕鍏卞浘搴擄細0-鍚?1-鏄?,
    spaceId         bigint                             null comment '绌洪棿 id锛堜负绌鸿〃绀哄叕鍏辩┖闂达級',
    userId          bigint                             not null comment '鍒涘缓鐢ㄦ埛 id',
    createTime      datetime default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    editTime        datetime default CURRENT_TIMESTAMP not null comment '缂栬緫鏃堕棿',
    updateTime      datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    isDelete        tinyint  default 0                 not null comment '鏄惁鍒犻櫎',
    INDEX idx_name (name),
    INDEX idx_introduction (introduction),
    INDEX idx_category (category),
    INDEX idx_tags (tags),
    INDEX idx_userId (userId),
    INDEX idx_reviewStatus (reviewStatus),
    INDEX idx_publishToPublic (publishToPublic),
    INDEX idx_spaceId (spaceId)
) comment '鍥剧墖' collate = utf8mb4_unicode_ci;

-- 4. 绌洪棿鎴愬憳鍏宠仈琛?
create table if not exists space_user
(
    id         bigint auto_increment comment 'id' primary key,
    spaceId    bigint                             not null comment '绌洪棿 id',
    userId     bigint                             not null comment '鐢ㄦ埛 id',
    spaceRole  varchar(128) default 'viewer'      null comment '绌洪棿瑙掕壊锛歷iewer/editor/admin',
    createTime datetime     default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    updateTime datetime     default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    UNIQUE KEY uk_spaceId_userId (spaceId, userId),
    INDEX idx_spaceId (spaceId),
    INDEX idx_userId (userId)
) comment '绌洪棿鐢ㄦ埛鍏宠仈' collate = utf8mb4_unicode_ci;

-- 5. 鍥剧墖鐐硅禐琛?
create table if not exists thumb
(
    id         bigint comment 'id' primary key,
    userId     bigint                             not null comment '鐢ㄦ埛 id',
    pictureId  bigint                             not null comment '鍥剧墖 id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    isDelete   tinyint  default 0                 not null comment '鏄惁鍒犻櫎',
    unique key uk_userId_pictureId (userId, pictureId),
    index idx_pictureId (pictureId),
    index idx_userId (userId)
) comment '鍥剧墖鐐硅禐' collate = utf8mb4_unicode_ci;

-- 6. 鍥剧墖鏀惰棌琛?
create table if not exists picture_favor
(
    id         bigint comment 'id' primary key,
    userId     bigint                             not null comment '鐢ㄦ埛 id',
    pictureId  bigint                             not null comment '鍥剧墖 id',
    createTime datetime default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    isDelete   tinyint  default 0                 not null comment '鏄惁鍒犻櫎',
    unique key uk_userId_pictureId (userId, pictureId),
    index idx_pictureId (pictureId),
    index idx_userId (userId)
) comment '鍥剧墖鏀惰棌' collate = utf8mb4_unicode_ci;

-- 7. 鍥剧墖璇勮琛?
create table if not exists picture_comment
(
    id         bigint comment 'id' primary key,
    userId     bigint                             not null comment '鐢ㄦ埛 id',
    pictureId  bigint                             not null comment '鍥剧墖 id',
    parentId   bigint   default 0                 not null comment 'parent comment id, 0 means top-level',
    rootId     bigint   default 0                 not null comment 'root comment id, 0 means top-level',
    replyUserId bigint                            null comment 'replied user id',
    content    varchar(1024)                      not null comment '璇勮鍐呭',
    createTime datetime default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    updateTime datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    isDelete   tinyint  default 0                 not null comment '鏄惁鍒犻櫎',
    index idx_pictureId (pictureId),
    index idx_userId (userId),
    index idx_parentId (parentId),
    index idx_rootId (rootId)
) comment '鍥剧墖璇勮' collate = utf8mb4_unicode_ci;
-- 8. 用户消息表
create table if not exists message
(
    id           bigint comment 'id' primary key,
    userId       bigint                             not null comment '鎺ユ敹娑堟伅鐨勭敤鎴?id',
    content      varchar(512)                       not null comment '娑堟伅鍐呭',
    messageType  varchar(32)                        not null comment '娑堟伅绫诲瀷锛歭ike/favor/comment/system',
    messageState tinyint  default 0                 not null comment '娑堟伅鐘舵€侊細0-鏈 1-宸茶',
    senderId     bigint                             null comment '鍙戦€佽€呯敤鎴?id',
    pictureId    bigint                             null comment '鍏宠仈鍥剧墖 id',
    commentId    bigint                             null comment '鍏宠仈璇勮 id',
    createTime   datetime default CURRENT_TIMESTAMP not null comment '鍒涘缓鏃堕棿',
    updateTime   datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '鏇存柊鏃堕棿',
    isDelete     tinyint  default 0                 not null comment '鏄惁鍒犻櫎',
    index idx_userId (userId),
    index idx_messageState (messageState),
    index idx_messageType (messageType),
    index idx_createTime (createTime)
) comment '鐢ㄦ埛娑堟伅' collate = utf8mb4_unicode_ci;





-- 9. AI 助手会话表
create table if not exists user_ai_chat_session
(
    id             bigint comment 'id' primary key,
    userId         bigint                             not null comment '用户 id',
    conversationId varchar(64)                        not null comment '会话 id',
    chatType       varchar(32)                        not null comment '会话类型：CS / DRAW',
    title          varchar(128)                       null comment '会话标题',
    isPinned       tinyint  default 0                 not null comment '是否置顶：0-否 1-是',
    createTime     datetime default CURRENT_TIMESTAMP not null comment '创建时间',
    updateTime     datetime default CURRENT_TIMESTAMP not null on update CURRENT_TIMESTAMP comment '更新时间',
    isDelete       tinyint  default 0                 not null comment '是否删除',
    unique key uk_conversationId (conversationId),
    index idx_userId_chatType_pinned (userId, chatType, isPinned),
    index idx_userId_chatType (userId, chatType),
    index idx_updateTime (updateTime)
) comment 'AI 助手会话' collate = utf8mb4_unicode_ci;

-- 10. AI 助手消息表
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
