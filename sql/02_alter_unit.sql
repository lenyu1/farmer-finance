-- =====================================================================
-- 融销通 · 增量脚本：商品计价单位
-- 适用：已经按 01_schema.sql 建过库、不想重建表的环境
-- 执行：连上 rxt_db 后整体运行一次即可
-- 说明：MySQL 8 不支持 ADD COLUMN IF NOT EXISTS，若报 1060 Duplicate
--       column name，说明该列已存在（脚本执行过），忽略即可。
-- =====================================================================

USE `rxt_db`;

-- 1. 商品：计价与库存单位。价格、库存、订单数量共用这一个单位
ALTER TABLE `product`
  ADD COLUMN `unit` VARCHAR(10) NOT NULL DEFAULT '斤'
  COMMENT '计价与库存单位：斤/公斤/个/只/尾/棵/把/捆/袋/盒/箱/筐'
  AFTER `price`;

-- 2. 购物车：加入时的单位快照，防止农户改单位后数量含义变化
ALTER TABLE `cart`
  ADD COLUMN `unit` VARCHAR(10) NOT NULL DEFAULT '斤'
  COMMENT '加入购物车时的单位快照'
  AFTER `count`;

-- 3. 订单：下单时的单位快照，历史订单永远按当时的单位解读
ALTER TABLE `order`
  ADD COLUMN `unit` VARCHAR(10) NOT NULL DEFAULT '斤'
  COMMENT '下单时的单位快照'
  AFTER `count`;

-- 4. 价格注释同步：不再是固定“元/斤”
ALTER TABLE `product`
  MODIFY COLUMN `price` DECIMAL(10,2) NOT NULL
  COMMENT '销售单价，元/单位（单位见 unit 字段）';

-- 校验：三列都应存在，unit 默认值为 斤
SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, COLUMN_DEFAULT, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = 'rxt_db'
  AND COLUMN_NAME = 'unit'
ORDER BY TABLE_NAME;
