-- ---------------------------------------------------------------------
-- 钱包流水补关联业务字段
-- related_id 记录这笔钱对应的业务单据（订单号等），便于在流水里跳转核对；
-- 提现、充值这类没有业务单据的流水留空。
-- ---------------------------------------------------------------------
USE rxt_db;

ALTER TABLE `bill`
  ADD COLUMN `related_id` VARCHAR(20) DEFAULT NULL COMMENT '关联业务ID，如订单ID' AFTER `biz_type`,
  ADD KEY `idx_bill_related_id` (`related_id`),
  ADD KEY `idx_bill_user_biz` (`user_id`, `biz_type`, `created_at`);
