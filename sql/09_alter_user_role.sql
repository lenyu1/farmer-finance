-- =====================================================================
-- 09 用户身份字段：统一为五种角色
-- 背景：user.role 原来用 VARCHAR(10)，注释里还写着「PARTNER 合作方」，
--       与实际系统（农户/投资方/资金方/农业专家/管理员）不一致，
--       任何字符串都能写进去，身份没有真正被约束住。
-- 处理：改成 ENUM，只允许五个值，默认 FARMER。
-- 说明：本脚本不删数据；历史上若存在五个值以外的脏数据，先归到 FARMER
--       再收紧字段类型，避免 ALTER 报错或出现空串。
-- 执行：mysql --default-character-set=utf8mb4 -uroot -p123456 < sql/09_alter_user_role.sql
--      一定要带 utf8mb4，否则客户端按系统 GBK 解析脚本，字段注释里的中文会存成乱码。
-- =====================================================================

USE rxt_db;

-- 1. 兜底：把历史脏值（如 PARTNER）归到农户
UPDATE `user`
SET `role` = 'FARMER'
WHERE `role` NOT IN ('FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN')
   OR `role` IS NULL;

-- 2. 字段改为枚举，只有五个身份可选
ALTER TABLE `user`
  MODIFY COLUMN `role` ENUM('FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN')
  NOT NULL DEFAULT 'FARMER'
  COMMENT '身份：FARMER农户/INVESTOR投资方/FUNDER资金方/EXPERT农业专家/ADMIN管理员';

-- 3. 结果核对：应只出现下面五种身份
SELECT `role` AS 身份, COUNT(*) AS 人数
FROM `user`
GROUP BY `role`
ORDER BY FIELD(`role`, 'FARMER', 'INVESTOR', 'FUNDER', 'EXPERT', 'ADMIN');
