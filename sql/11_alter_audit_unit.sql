-- =====================================================================
-- 11 商品/需求表补「审核」字段，需求表补「单位」
-- 背景：
--   1) 商品审核：Product 实体、product.xml 的 baseColumns / updateAudit
--      使用了 audit_remark（审核意见）与 audited_at（审核时间），
--      旧库没有这两列，管理后台查询会报
--      Unknown column 'p.audit_remark' in 'field list'。
--   2) 需求审核：需求发布后需平台审核，新增 audit_status / audit_remark / audited_at。
--   3) 需求单位：需求数量需要单位，新增 unit。
-- 新的 01_schema.sql 已内置这些字段，本脚本用于给已存在的旧库补上。
-- 执行：
--   mysql --default-character-set=utf8mb4 -uroot -p123456 rxt_db < sql/11_alter_audit_unit.sql
--   必须带 utf8mb4，否则中文注释会存成乱码。
-- =====================================================================

USE rxt_db;

-- 1. 商品表补审核字段
ALTER TABLE `product`
  ADD COLUMN `audit_remark` VARCHAR(100) DEFAULT NULL COMMENT '审核意见，驳回时填写原因' AFTER `audit_status`,
  ADD COLUMN `audited_at`   DATETIME     DEFAULT NULL COMMENT '审核时间' AFTER `audit_remark`;

-- 2. 需求表补「单位」与「审核」字段
ALTER TABLE `demand`
  ADD COLUMN `unit`         VARCHAR(10)  DEFAULT NULL COMMENT '需求数量单位：斤/公斤/个/只/尾/棵/把/捆/袋/盒/箱/筐' AFTER `quantity`,
  ADD COLUMN `audit_status` TINYINT      NOT NULL DEFAULT 0 COMMENT '0待审核/1审核通过/2审核驳回' AFTER `status`,
  ADD COLUMN `audit_remark` VARCHAR(200) DEFAULT NULL COMMENT '审核意见，驳回时填写原因' AFTER `audit_status`,
  ADD COLUMN `audited_at`   DATETIME     DEFAULT NULL COMMENT '审核时间' AFTER `audit_remark`,
  ADD KEY `idx_demand_audit_status` (`audit_status`);
