-- =====================================================================
-- 融销通 · 增量脚本：商品浏览量
-- 适用：已经按 01_schema.sql 建过库、不想重建表的环境
-- 执行：连上 rxt_db 后整体运行一次即可
-- 说明：MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，若报 1060 Duplicate
--       column name，说明该列已存在（脚本执行过），忽略即可。
-- =====================================================================

USE `rxt_db`;

-- 商品累计浏览量，每进一次商品详情页 +1，首页卡片与详情页都展示
ALTER TABLE `product`
  ADD COLUMN `view_count` INT NOT NULL DEFAULT 0
  COMMENT '累计浏览量，进入商品详情页加一'
  AFTER `stock`;

-- 校验：应有一行 view_count
SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_DEFAULT, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'rxt_db'
  AND TABLE_NAME = 'product'
  AND COLUMN_NAME = 'view_count';
