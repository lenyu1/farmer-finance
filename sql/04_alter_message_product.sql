-- ---------------------------------------------------------------------
-- 消息表补字段：咨询上下文
-- 在 rxt_db 上执行一次即可
-- ---------------------------------------------------------------------

USE rxt_db;

ALTER TABLE `message`
  ADD COLUMN `product_id` VARCHAR(20) DEFAULT NULL COMMENT '关联商品ID，咨询上下文，可为空' AFTER `receiver_id`,
  ADD KEY `idx_message_product_id` (`product_id`),
  ADD CONSTRAINT `fk_message_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`)
    ON DELETE SET NULL ON UPDATE RESTRICT;

-- ---------------------------------------------------------------------
-- 时间精确到毫秒
-- DATETIME 只到秒，连发两条时 created_at 相同，按时间排序会乱；
-- 聊天必须保证先发的在上面，所以加三位小数。
-- ---------------------------------------------------------------------
ALTER TABLE `message`
  MODIFY COLUMN `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '发送时间',
  MODIFY COLUMN `read_at`    DATETIME(3) DEFAULT NULL COMMENT '阅读时间';
