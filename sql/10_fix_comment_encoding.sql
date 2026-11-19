-- =====================================================================
-- 10 修正字段注释：乱码修复 + 补充流水类型说明
-- 背景：
--   1) 早期执行 04/05/06 几个 ALTER 脚本时，MySQL 客户端没有带
--      --default-character-set=utf8mb4，Git Bash 按 GBK 解析脚本，
--      字段注释里的中文被二次编码存成了「鏀惰揣浜」这类乱码。
--      注意这是库里的脏数据，不是客户端显示问题（HEX 可验证）。
--   2) bill.biz_type 注释漏了 REFUND（退款），实际代码在用：
--      WalletService 的合法类型是 ORDER/REFUND/LOAN/REPAY/RECHARGE/WITHDRAW。
-- 处理：用 MODIFY COLUMN 重写这几个字段的完整定义（类型/空值/默认值不变，
--       只换注释），不涉及数据变更。
-- 执行：mysql --default-character-set=utf8mb4 -uroot -p123456 rxt_db < sql/10_fix_comment_encoding.sql
--       一定要带 utf8mb4，否则这次又会把中文写坏一遍。
-- =====================================================================

USE rxt_db;

-- 1. 订单表：收货人 / 收货电话 / 发货时间
ALTER TABLE `order`
  MODIFY COLUMN `receiver_name`  VARCHAR(20) NOT NULL DEFAULT '' COMMENT '收货人',
  MODIFY COLUMN `receiver_phone` VARCHAR(20) NOT NULL DEFAULT '' COMMENT '收货电话',
  MODIFY COLUMN `shipped_at`     DATETIME    DEFAULT NULL COMMENT '发货时间';

-- 2. 流水表：关联业务ID + 补齐 REFUND 类型说明
ALTER TABLE `bill`
  MODIFY COLUMN `biz_type`   VARCHAR(20) NOT NULL COMMENT 'ORDER订单/REFUND退款/LOAN放款/REPAY还款/RECHARGE充值/WITHDRAW提现',
  MODIFY COLUMN `related_id` VARCHAR(20) DEFAULT NULL COMMENT '关联业务ID，如订单ID';

-- 3. 消息表：关联商品ID
ALTER TABLE `message`
  MODIFY COLUMN `product_id` VARCHAR(20) DEFAULT NULL COMMENT '关联商品ID，咨询上下文，可为空';

-- 4. 核对：这几条注释应为正常中文，且 HEX 里不再出现「鏀/鍏/鍙」等二次编码字符
SELECT TABLE_NAME AS 表, COLUMN_NAME AS 字段, COLUMN_COMMENT AS 注释
FROM information_schema.columns
WHERE table_schema = 'rxt_db'
  AND (TABLE_NAME, COLUMN_NAME) IN (
        ('order', 'receiver_name'), ('order', 'receiver_phone'), ('order', 'shipped_at'),
        ('bill', 'biz_type'), ('bill', 'related_id'), ('message', 'product_id')
      )
ORDER BY TABLE_NAME, COLUMN_NAME;
