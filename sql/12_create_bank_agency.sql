-- =====================================================================
-- 12 银行代理表：资金方（FUNDER）代理哪家银行
-- 关系：一行 = 一家银行 + 它的代理人（资金方）
-- 主键：bank_id，沿用 IdUtil 生成（前缀 BK），与全库 VARCHAR(20) 一致
-- 执行：
--   mysql --default-character-set=utf8mb4 -uroot -p123456 rxt_db < sql/12_create_bank_agency.sql
-- =====================================================================

USE rxt_db;

CREATE TABLE IF NOT EXISTS `bank_agency` (
  `bank_id`    VARCHAR(20) NOT NULL COMMENT '银行ID，主键，由系统生成（前缀 BK）',
  `agent_id`   VARCHAR(20) NOT NULL COMMENT '代理人ID，对应 user 表资金方 FUNDER',
  `bank_name`  VARCHAR(50) NOT NULL COMMENT '银行名称，如 中国农业银行',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建立代理关系时间',
  PRIMARY KEY (`bank_id`),
  KEY `idx_bank_agency_agent_id` (`agent_id`),
  CONSTRAINT `fk_bank_agency_agent_user` FOREIGN KEY (`agent_id`)
    REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='银行代理表';
