-- ============================================================
-- 18 融资还款明细：finance_record.settled_at + finance_repay 表
--
-- 背景：第十七号脚本已补上 finance_apply.due_date，
--       但还款明细表 finance_repay 与结清时间 finance_record.settled_at
--       之前只写进了 rxt_db.sql（全量脚本），老库仍缺这两项，
--       新后端查询会报 Unknown column 'settled_at' / 表不存在。
-- 作用：给已在运行的老库补齐这两处结构，并回填历史数据。
-- 特性：幂等，可重复执行；含历史回填与执行自检。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 < sql/18_finance_repay.sql
-- 说明：全新库直接执行 rxt_db.sql 即可，本脚本无需再跑。
-- ============================================================

USE `rxt_db`;

-- ------------------------------------------------------------
-- 1. finance_record 增加结清时间 settled_at（仅在不存在时执行）
-- ------------------------------------------------------------
SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'finance_record'
      AND COLUMN_NAME = 'settled_at'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `finance_record`
       ADD COLUMN `settled_at` DATETIME DEFAULT NULL
       COMMENT ''结清时间，剩余应还为 0 时写入，为空表示未结清''
       AFTER `repay_status`',
    'SELECT ''settled_at 已存在，跳过加列'' AS msg');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ------------------------------------------------------------
-- 2. 新建还款明细表 finance_repay（表存在则跳过）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `finance_repay` (
  `id`           VARCHAR(20)   NOT NULL COMMENT '还款记录ID',
  `apply_id`     VARCHAR(20)   NOT NULL COMMENT '融资申请ID',
  `record_id`    VARCHAR(20)   DEFAULT NULL COMMENT '放款记录ID，指向 finance_record.id',
  `payer_id`     VARCHAR(20)   NOT NULL COMMENT '还款人（农户）ID',
  `payee_id`     VARCHAR(20)   NOT NULL COMMENT '收款人（资金方）ID',
  `amount`       DECIMAL(12,2) NOT NULL COMMENT '本次还款金额',
  `repay_kind`   TINYINT       NOT NULL DEFAULT 1 COMMENT '0提前还款/1按期还款/2逾期还款',
  `due_date`     DATE          DEFAULT NULL COMMENT '还款时的应还日期快照',
  `overdue_days` INT           NOT NULL DEFAULT 0 COMMENT '还款时已逾期天数，0 表示未逾期',
  `paid_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '还款时间',
  `remark`       VARCHAR(100)  DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_finance_repay_apply` (`apply_id`),
  KEY `idx_finance_repay_record` (`record_id`),
  KEY `idx_finance_repay_payer` (`payer_id`),
  KEY `idx_finance_repay_paid_at` (`paid_at`),
  CONSTRAINT `fk_finance_repay_apply` FOREIGN KEY (`apply_id`) REFERENCES `finance_apply` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_finance_repay_record` FOREIGN KEY (`record_id`) REFERENCES `finance_record` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_finance_repay_payer` FOREIGN KEY (`payer_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='融资还款明细表';

-- ------------------------------------------------------------
-- 3. 回填结清时间：已还清(2) 且 settled_at 为空的，取最后一笔 REPAY 出账时间
-- ------------------------------------------------------------
UPDATE `finance_record` r
JOIN (
    SELECT related_id, MAX(created_at) AS settled
    FROM `bill`
    WHERE biz_type = 'REPAY' AND trade_type = '出账'
    GROUP BY related_id
) b ON b.related_id = r.apply_id
SET r.settled_at = b.settled
WHERE r.settled_at IS NULL
  AND r.repay_status = 2
  AND r.repay_amount > 0;

-- ------------------------------------------------------------
-- 4. 回填还款明细：已还金额 > 0 且还没有明细的历史记录，补一条「历史结清」
--    性质按还款时间与应还日期比较得出；ID 由记录ID推导，重复执行不会重复插入
-- ------------------------------------------------------------
INSERT INTO `finance_repay`
    (id, apply_id, record_id, payer_id, payee_id, amount,
     repay_kind, due_date, overdue_days, paid_at, remark)
SELECT
    CONCAT('RP', SUBSTRING(MD5(CONCAT('HIS', r.id)), 1, 18))                 AS id,
    r.apply_id,
    r.id,
    a.user_id,
    r.investor_id,
    r.repay_amount,
    CASE
        WHEN a.due_date IS NULL THEN 1
        WHEN DATE(COALESCE(r.settled_at, r.lend_time)) < a.due_date THEN 0
        WHEN DATE(COALESCE(r.settled_at, r.lend_time)) = a.due_date THEN 1
        ELSE 2
    END                                                                       AS repay_kind,
    a.due_date,
    CASE
        WHEN a.due_date IS NULL THEN 0
        WHEN DATE(COALESCE(r.settled_at, r.lend_time)) > a.due_date
            THEN DATEDIFF(DATE(COALESCE(r.settled_at, r.lend_time)), a.due_date)
        ELSE 0
    END                                                                       AS overdue_days,
    COALESCE(r.settled_at, r.lend_time, r.created_at)                        AS paid_at,
    '历史结清补录'                                                             AS remark
FROM `finance_record` r
JOIN `finance_apply` a ON a.id = r.apply_id
WHERE r.repay_amount > 0
  AND COALESCE(r.settled_at, r.lend_time) IS NOT NULL
  AND NOT EXISTS (
      SELECT 1 FROM `finance_repay` p WHERE p.apply_id = r.apply_id
  );

-- ------------------------------------------------------------
-- 5. 执行自检
--    5.1 已还清但缺结清时间的记录应为 0 行
--    5.2 明细合计应等于放款记录的已还金额（不一致的会列出来）
-- ------------------------------------------------------------
SELECT r.id, r.apply_id, r.repay_amount, r.settled_at
FROM `finance_record` r
WHERE r.repay_status = 2 AND r.settled_at IS NULL;

SELECT
    r.apply_id,
    r.repay_amount                                   AS record_repaid,
    COALESCE(SUM(p.amount), 0)                       AS detail_total,
    r.repay_amount - COALESCE(SUM(p.amount), 0)      AS diff
FROM `finance_record` r
LEFT JOIN `finance_repay` p ON p.apply_id = r.apply_id
GROUP BY r.apply_id, r.repay_amount
HAVING diff <> 0;
