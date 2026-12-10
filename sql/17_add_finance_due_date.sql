-- ============================================================
-- 17 融资申请增加应还日期 due_date
--
-- 背景：融资模块目前只记录放款金额与还款状态，缺少“应还日期”，
--       无法在列表/详情中提示到期时间，也无法判断逾期。
-- 规则：放款时按 放款日 + 融资期限(term_months) 计算应还日期，
--       例如 2026-12-10 放款、期限 12 个月 → 2027-12-10。
-- 特性：幂等，可重复执行；含历史数据回填与执行自检。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 < sql/17_add_finance_due_date.sql
-- 说明：MySQL 8.0 不支持 ADD COLUMN IF NOT EXISTS，
--       故用 information_schema + PREPARE 实现幂等。
-- ============================================================

USE `rxt_db`;

-- ------------------------------------------------------------
-- 1. 新增列 due_date（仅在不存在时执行）
-- ------------------------------------------------------------
SET @col_exists := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'finance_apply'
      AND COLUMN_NAME = 'due_date'
);
SET @ddl := IF(@col_exists = 0,
    'ALTER TABLE `finance_apply`
       ADD COLUMN `due_date` DATE DEFAULT NULL
       COMMENT ''应还日期，放款时按 放款日+融资期限 计算''
       AFTER `term_months`',
    'SELECT ''due_date 已存在，跳过加列'' AS msg');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- ------------------------------------------------------------
-- 2. 新增索引（逾期筛选与统计用，仅在不存在时执行）
-- ------------------------------------------------------------
SET @idx_exists := (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'finance_apply'
      AND INDEX_NAME = 'idx_finance_apply_due_date'
);
SET @ddl2 := IF(@idx_exists = 0,
    'ALTER TABLE `finance_apply` ADD KEY `idx_finance_apply_due_date` (`due_date`)',
    'SELECT ''idx_finance_apply_due_date 已存在，跳过加索引'' AS msg');
PREPARE stmt2 FROM @ddl2;
EXECUTE stmt2;
DEALLOCATE PREPARE stmt2;

-- ------------------------------------------------------------
-- 3. 历史数据回填：已放款(3)/已还清(4) 的申请按 放款日+期限 补齐
--    未放款(0/1/2) 保持 NULL，待放款时由后端写入
-- ------------------------------------------------------------
UPDATE `finance_apply` f
JOIN `finance_record` r ON r.apply_id = f.id
SET f.due_date = DATE_ADD(DATE(r.lend_time), INTERVAL f.term_months MONTH)
WHERE f.due_date IS NULL
  AND r.lend_time IS NOT NULL
  AND f.audit_status IN (3, 4);

-- ------------------------------------------------------------
-- 4. 执行自检：应还日期应等于 放款日 + 期限，diff_months 与 term_months 一致
-- ------------------------------------------------------------
SELECT
    a.id,
    a.apply_no,
    a.term_months,
    a.audit_status,
    DATE(r.lend_time)                                            AS lend_day,
    a.due_date,
    TIMESTAMPDIFF(MONTH, DATE(r.lend_time), a.due_date)          AS diff_months
FROM `finance_apply` a
JOIN `finance_record` r ON r.apply_id = a.id
WHERE a.audit_status IN (3, 4)
ORDER BY a.due_date DESC;
