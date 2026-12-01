-- =====================================================================
-- 预约表软删除字段
-- 需求：一方删除预约后，另一方仍能看到并同样可以删除；
--       双方都删除时才物理删除记录。
-- 说明：为 appoint 表新增两个「已删除」标记字段，默认 0。
--       - deleted_by_user   ：预约人(user_id)是否已删除，1=已删
--       - deleted_by_expert ：专家(expert_id)是否已删除，1=已删
-- 注意：与项目其他 ALTER 脚本一致，重复执行会报 1060 重复列，可忽略。
-- =====================================================================

USE rxt_db;

ALTER TABLE `appoint`
    ADD COLUMN `deleted_by_user`   TINYINT NOT NULL DEFAULT 0 COMMENT '预约人是否删除：0未删/1已删',
    ADD COLUMN `deleted_by_expert` TINYINT NOT NULL DEFAULT 0 COMMENT '专家是否删除：0未删/1已删';

