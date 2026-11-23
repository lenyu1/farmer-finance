-- =====================================================================
-- 14 融资申请表补「意向银行」字段
-- 背景：农户申请融资时选择希望放款的银行。
-- 处理：finance_apply 加 bank_id 外键指向 bank.id。
-- 执行：
--   mysql --default-character-set=utf8mb4 -uroot -p123456 rxt_db < sql/14_alter_finance_apply_bank.sql
-- =====================================================================

USE rxt_db;

ALTER TABLE `finance_apply`
  ADD COLUMN `bank_id` VARCHAR(20) DEFAULT NULL COMMENT '意向放款银行ID，外键指向 bank.id' AFTER `repay_type`,
  ADD KEY `idx_finance_apply_bank_id` (`bank_id`),
  ADD CONSTRAINT `fk_finance_apply_bank` FOREIGN KEY (`bank_id`) REFERENCES `bank` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT;
