-- ---------------------------------------------------------------------
-- 05 订单表补字段
-- 1. 收货人、收货电话：原来只有一个 address，没法称呼买家、也没法联系
-- 2. shipped_at：发货时间，订单详情的时间线要用
-- 3. 买卖双方按「状态 + 时间」查列表的联合索引
-- ---------------------------------------------------------------------
USE rxt_db;

ALTER TABLE `order`
  ADD COLUMN `receiver_name`  VARCHAR(20) NOT NULL DEFAULT '' COMMENT '收货人' AFTER `address`,
  ADD COLUMN `receiver_phone` VARCHAR(20) NOT NULL DEFAULT '' COMMENT '收货电话' AFTER `receiver_name`,
  ADD COLUMN `shipped_at`     DATETIME    DEFAULT NULL COMMENT '发货时间' AFTER `pay_status`,
  ADD KEY `idx_order_buyer_status_created` (`buyer_id`, `order_status`, `created_at`),
  ADD KEY `idx_order_seller_status_created` (`seller_id`, `order_status`, `created_at`);
