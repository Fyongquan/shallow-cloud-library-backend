-- day22: 空间主键切换为雪花 id
-- 说明：
-- 1. 新代码会使用 MyBatis-Plus ASSIGN_ID 为 space 表生成长整型雪花 id
-- 2. 该脚本用于把旧库中的 space.id 从自增列改为普通 bigint 主键
-- 3. 该脚本不会自动修改历史空间 id；执行后仅影响后续新增空间

ALTER TABLE space
    MODIFY COLUMN id BIGINT NOT NULL COMMENT 'id';
