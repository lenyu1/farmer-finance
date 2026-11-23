-- =====================================================================
-- 13 银行表 + 银行代理表重构
-- 背景：
--   原 bank_agency 用 bank_id 做主键、bank_name 存银行名，
--   银行信息散落在代理表里，不利于复用（银行字典应独立成表）。
-- 处理：
--   1) 新增银行表 bank：id 主键 + bank_name；
--   2) bank_agency 主键改为 id，银行改成外键 bank_id 指向 bank.id，
--      删除 bank_name 字段（银行名统一去 bank 表取）。
-- 执行：
--   mysql --default-character-set=utf8mb4 -uroot -p123456 rxt_db < sql/13_bank_and_agency.sql
-- 说明：bank_agency 是本次刚建的临时表、无业务数据，直接 DROP 重建；
--       若你已往里面写过数据，请先自行备份再执行。
-- =====================================================================

USE rxt_db;

-- ---------------------------------------------------------------------
-- 1. 银行表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bank` (
  `id`         VARCHAR(20) NOT NULL COMMENT '银行ID，主键，由系统生成',
  `bank_name`  VARCHAR(50) NOT NULL COMMENT '银行名称，如 中国农业银行',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_bank_name` (`bank_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='银行表';

-- ---------------------------------------------------------------------
-- 2. 银行代理表（重建）
--    关系：一行 = 一个资金方（agent_id）代理一家银行（bank_id）
-- ---------------------------------------------------------------------
DROP TABLE IF EXISTS `bank_agency`;

CREATE TABLE `bank_agency` (
  `id`         VARCHAR(20) NOT NULL COMMENT '代理关系ID，主键，由系统生成',
  `agent_id`   VARCHAR(20) NOT NULL COMMENT '代理人ID，对应 user 表资金方 FUNDER',
  `bank_id`    VARCHAR(20) NOT NULL COMMENT '银行ID，外键指向 bank.id',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建立代理关系时间',
  PRIMARY KEY (`id`),
  KEY `idx_bank_agency_agent_id` (`agent_id`),
  KEY `idx_bank_agency_bank_id` (`bank_id`),
  CONSTRAINT `fk_bank_agency_agent_user` FOREIGN KEY (`agent_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_bank_agency_bank` FOREIGN KEY (`bank_id`) REFERENCES `bank` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='银行代理表';
