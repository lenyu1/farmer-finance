-- =====================================================================
-- 融销通（农产品融销一体平台）数据库总脚本
-- 环境：MySQL 8.0    库名：rxt_db    字符集：utf8mb4 / utf8mb4_0900_ai_ci
--
-- 本文件是项目唯一的数据库脚本，分两大部分：
--   第 5 章  表结构：18 张表（5.1 ~ 5.18），含索引、外键与字段注释
--   第 6 章  演示数据：账号、钱包、银行、知识、商品、需求、融资、
--           预约、评价、购物车、订单、公告，覆盖五种角色与各业务状态
--
-- 使用方式（全新库一次性执行）：
--   mysql -uroot -p --default-character-set=utf8mb4 < sql/rxt_db.sql
--
-- 说明：
--   1) 必须带 --default-character-set=utf8mb4，否则中文注释会乱码；
--   2) 结构部分可重复执行（CREATE TABLE IF NOT EXISTS）；
--      演示数据中带 IGNORE 的段落可重复执行，商品/订单等普通 INSERT
--      只适用于全新库，重复执行会报主键冲突；
--   3) 演示账号密码统一为 123456，五种角色均有多个账号
--      （手机号 13800000001 ~ 13800000304、11111111116 ~ 11111111129）；
--   4) 融资申请均已挂在「资金方所代理的银行」名下，资金方登录后
--      能在「融资管理」看到对应待审/待放款数据。
-- =====================================================================



CREATE DATABASE IF NOT EXISTS rxt_db
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE rxt_db;


-- =====================================================================
-- 第 5 章  表结构
-- =====================================================================


-- ---------------------------------------------------------------------
-- 5.1 用户表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `user` (
  `id`         VARCHAR(20)  NOT NULL COMMENT '用户ID，注册时由系统生成',
  `phone`      VARCHAR(11)  NOT NULL COMMENT '手机号，登录账号',
  `password`   VARCHAR(20)  NOT NULL COMMENT '登录密码',
  `name`       VARCHAR(15)  DEFAULT NULL COMMENT '用户昵称，默认取手机号后四位',
  `intro`      VARCHAR(120) DEFAULT NULL COMMENT '一句话简介，个人主页展示',
  `location`   VARCHAR(50)  DEFAULT NULL COMMENT '所在地区，个人主页展示',
  `role`       ENUM('FARMER','INVESTOR','FUNDER','EXPERT','ADMIN')
                            NOT NULL DEFAULT 'FARMER'
                            COMMENT '身份：FARMER农户/INVESTOR投资方/FUNDER资金方/EXPERT农业专家/ADMIN管理员',
  `status`     TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常/0禁用',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  `updated_at` DATETIME     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_phone` (`phone`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';

-- ---------------------------------------------------------------------
-- 5.2 商品表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `product` (
  `id`             VARCHAR(20)   NOT NULL COMMENT '商品ID，发布时生成',
  `user_id`        VARCHAR(20)   NOT NULL COMMENT '发布人ID',
  `name`           VARCHAR(30)   NOT NULL COMMENT '商品名称',
  `category`       VARCHAR(20)   NOT NULL COMMENT '品类：粮食/蔬菜/水果/禽畜/水产等',
  `price`          DECIMAL(10,2) NOT NULL COMMENT '销售单价，元/单位（单位见 unit 字段）',
  `unit`           VARCHAR(10)   NOT NULL DEFAULT '斤' COMMENT '计价与库存单位：斤/公斤/个/只/尾/棵/把/捆/袋/盒/箱/筐',
  `stock`          INT           NOT NULL DEFAULT 0 COMMENT '库存数量',
  `view_count`     INT           NOT NULL DEFAULT 0 COMMENT '累计浏览量，进详情页加一',
  `product_detail` VARCHAR(500)  DEFAULT NULL COMMENT '商品描述',
  `audit_status`   TINYINT       NOT NULL DEFAULT 0 COMMENT '0待审核/1审核通过/2审核驳回',
  `audit_remark`   VARCHAR(100)  DEFAULT NULL COMMENT '审核意见，驳回时填写原因',
  `audited_at`     DATETIME      DEFAULT NULL COMMENT '审核时间',
  `status`         TINYINT       NOT NULL DEFAULT 1 COMMENT '1在售/0已下架',
  `listed_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上架时间',
  `updated_at`     DATETIME      DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_product_user_id` (`user_id`),
  KEY `idx_product_category_status_listed_at` (`category`, `status`, `listed_at`),
  CONSTRAINT `fk_product_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品表';

-- ---------------------------------------------------------------------
-- 5.3 购物车表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `cart` (
  `id`         VARCHAR(20)   NOT NULL COMMENT '购物车ID',
  `user_id`    VARCHAR(20)   NOT NULL COMMENT '用户ID，标识采购方',
  `product_id` VARCHAR(20)   NOT NULL COMMENT '商品ID',
  `count`      INT           NOT NULL DEFAULT 1 COMMENT '采购数量',
  `unit`       VARCHAR(10)   NOT NULL DEFAULT '斤' COMMENT '加入购物车时的单位快照',
  `unit_price` DECIMAL(10,2) NOT NULL COMMENT '加入时单价',
  `added_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '添加时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_cart_user_product` (`user_id`, `product_id`),
  KEY `idx_cart_product_id` (`product_id`),
  CONSTRAINT `fk_cart_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_cart_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='购物车表';

-- ---------------------------------------------------------------------
-- 5.4 订单表（order 为 MySQL 保留字，必须加反引号）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `order` (
  `id`           VARCHAR(20)   NOT NULL COMMENT '订单ID',
  `seller_id`    VARCHAR(20)   NOT NULL COMMENT '卖家ID，售货农户',
  `buyer_id`     VARCHAR(20)   NOT NULL COMMENT '买家ID，采购方',
  `product_id`   VARCHAR(20)   NOT NULL COMMENT '商品ID，一个订单只含一件商品',
  `product_name` VARCHAR(50)   NOT NULL COMMENT '下单时商品名称快照',
  `count`        INT           NOT NULL COMMENT '商品数量',
  `unit`         VARCHAR(10)   NOT NULL DEFAULT '斤' COMMENT '下单时的单位快照',
  `unit_price`   DECIMAL(10,2) NOT NULL COMMENT '成交单价快照',
  `total_amount` DECIMAL(10,2) NOT NULL COMMENT '订单总金额',
  `address`      VARCHAR(200)  NOT NULL COMMENT '收货地址',
  `receiver_name`  VARCHAR(20) NOT NULL DEFAULT '' COMMENT '收货人',
  `receiver_phone` VARCHAR(20) NOT NULL DEFAULT '' COMMENT '收货电话',
  `order_status` TINYINT       NOT NULL DEFAULT 0 COMMENT '0待付款/1待发货/2已发货/3已完成/4已取消',
  `pay_status`   TINYINT       NOT NULL DEFAULT 0 COMMENT '0未支付/1已支付/2已退款',
  `shipped_at`   DATETIME      DEFAULT NULL COMMENT '发货时间',
  `remark`       VARCHAR(200)  DEFAULT NULL COMMENT '订单备注',
  `created_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '下单时间',
  `finished_at`  DATETIME      DEFAULT NULL COMMENT '完成时间',
  PRIMARY KEY (`id`),
  KEY `idx_order_buyer_id` (`buyer_id`),
  KEY `idx_order_seller_id` (`seller_id`),
  KEY `idx_order_product_id` (`product_id`),
  KEY `idx_order_order_status` (`order_status`),
  KEY `idx_order_buyer_status_created` (`buyer_id`, `order_status`, `created_at`),
  KEY `idx_order_seller_status_created` (`seller_id`, `order_status`, `created_at`),
  CONSTRAINT `fk_order_seller_user` FOREIGN KEY (`seller_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_order_buyer_user` FOREIGN KEY (`buyer_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_order_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='订单表';

-- ---------------------------------------------------------------------
-- 5.5 农业知识表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `agc_knowledge` (
  `id`         VARCHAR(20)  NOT NULL COMMENT '知识ID',
  `user_id`    VARCHAR(20)  NOT NULL COMMENT '发布人ID，专家或管理员',
  `title`      VARCHAR(100) NOT NULL COMMENT '知识标题',
  `content`    TEXT         NOT NULL COMMENT '知识内容',
  `category`   VARCHAR(20)  DEFAULT NULL COMMENT '种植技术/养殖技术/政策资讯/市场行情',
  `view_count` INT          NOT NULL DEFAULT 0 COMMENT '浏览次数',
  `status`     TINYINT      NOT NULL DEFAULT 1 COMMENT '0草稿/1已发布/2已下架',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  `updated_at` DATETIME     DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_agc_knowledge_user_id` (`user_id`),
  KEY `idx_agc_knowledge_status_created_at` (`status`, `created_at`),
  CONSTRAINT `fk_agc_knowledge_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='农业知识表';

-- ---------------------------------------------------------------------
-- 5.6 钱包表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `wallet` (
  `id`            VARCHAR(20)   NOT NULL COMMENT '钱包ID',
  `user_id`       VARCHAR(20)   NOT NULL COMMENT '用户ID，一人一钱包',
  `balance`       DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '可用余额',
  `frozen_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '冻结金额',
  `pay_password`  VARCHAR(100)  DEFAULT NULL COMMENT '支付密码哈希，为空时沿用登录密码',
  `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updated_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_wallet_user_id` (`user_id`),
  CONSTRAINT `fk_wallet_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='钱包表';

-- ---------------------------------------------------------------------
-- 5.7 账号流水表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bill` (
  `id`            VARCHAR(20)   NOT NULL COMMENT '流水ID',
  `user_id`       VARCHAR(20)   NOT NULL COMMENT '用户ID',
  `trade_type`    ENUM('入账','出账') NOT NULL COMMENT '交易类型',
  `amount`        DECIMAL(12,2) NOT NULL COMMENT '交易金额，恒为正数',
  `balance_after` DECIMAL(12,2) NOT NULL COMMENT '交易后余额',
  `biz_type`      VARCHAR(20)   NOT NULL COMMENT 'ORDER订单/REFUND退款/LOAN放款/REPAY还款/RECHARGE充值/WITHDRAW提现',
  `related_id`    VARCHAR(20)   DEFAULT NULL COMMENT '关联业务ID，如订单ID',
  `remark`        VARCHAR(100)  DEFAULT NULL COMMENT '备注信息',
  `created_at`    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '交易时间',
  PRIMARY KEY (`id`),
  KEY `idx_bill_user_id_created_at` (`user_id`, `created_at`),
  KEY `idx_bill_related_id` (`related_id`),
  KEY `idx_bill_user_biz` (`user_id`, `biz_type`, `created_at`),
  CONSTRAINT `fk_bill_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='账号流水表';

-- ---------------------------------------------------------------------
-- 5.8 消息表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `message` (
  `id`          VARCHAR(20)  NOT NULL COMMENT '消息ID',
  `sender_id`   VARCHAR(20)  NOT NULL COMMENT '发送人ID',
  `receiver_id` VARCHAR(20)  NOT NULL COMMENT '接收人ID',
  `product_id`  VARCHAR(20)  DEFAULT NULL COMMENT '关联商品ID，咨询上下文，可为空',
  `content`     VARCHAR(500) NOT NULL COMMENT '消息内容',
  `type`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0系统通知/1咨询提问/2答复回复/3平台公告',
  `status`      TINYINT      NOT NULL DEFAULT 0 COMMENT '0未读/1已读',
  `created_at`  DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '发送时间',
  `read_at`     DATETIME(3)  DEFAULT NULL COMMENT '阅读时间',
  `deleted_by_sender`   TINYINT NOT NULL DEFAULT 0 COMMENT '发送方是否删除：0未删/1已删',
  `deleted_by_receiver` TINYINT NOT NULL DEFAULT 0 COMMENT '接收方是否删除：0未删/1已删',
  PRIMARY KEY (`id`),
  KEY `idx_message_receiver_id_status` (`receiver_id`, `status`),
  KEY `idx_message_sender_id` (`sender_id`),
  KEY `idx_message_product_id` (`product_id`),
  CONSTRAINT `fk_message_sender_user` FOREIGN KEY (`sender_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_message_receiver_user` FOREIGN KEY (`receiver_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_message_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='消息表';

-- ---------------------------------------------------------------------
-- 5.9 需求表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `demand` (
  `id`           VARCHAR(20)   NOT NULL COMMENT '需求ID',
  `user_id`      VARCHAR(20)   NOT NULL COMMENT '发布人ID，采购方或投资方',
  `title`        VARCHAR(100)  NOT NULL COMMENT '需求标题',
  `content`      VARCHAR(500)  NOT NULL COMMENT '需求内容',
  `category`     VARCHAR(20)   DEFAULT NULL COMMENT '需求品类，与 product.category 一致',
  `quantity`     DECIMAL(10,2) NOT NULL COMMENT '需求数量',
  `unit`         VARCHAR(10)   DEFAULT NULL COMMENT '需求数量单位：斤/公斤/个/只/尾/棵/把/捆/袋/盒/箱/筐',
  `expect_price` DECIMAL(10,2) DEFAULT NULL COMMENT '期望单价',
  `deadline`     DATE          DEFAULT NULL COMMENT '期望交付日期',
  `status`       TINYINT       NOT NULL DEFAULT 0 COMMENT '0待响应/1已匹配/2已关闭',
  `audit_status` TINYINT       NOT NULL DEFAULT 0 COMMENT '0待审核/1审核通过/2审核驳回',
  `audit_remark` VARCHAR(200)  DEFAULT NULL COMMENT '审核意见，驳回时填写原因',
  `audited_at`   DATETIME      DEFAULT NULL COMMENT '审核时间',
  `created_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发出时间',
  PRIMARY KEY (`id`),
  KEY `idx_demand_user_id` (`user_id`),
  KEY `idx_demand_category_status` (`category`, `status`),
  KEY `idx_demand_audit_status` (`audit_status`),
  CONSTRAINT `fk_demand_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='需求表';

-- ---------------------------------------------------------------------
-- 5.10 预约表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `appoint` (
  `id`           VARCHAR(20)  NOT NULL COMMENT '预约ID',
  `expert_id`    VARCHAR(20)  NOT NULL COMMENT '专家ID',
  `user_id`      VARCHAR(20)  NOT NULL COMMENT '预约人ID',
  `appoint_time` DATETIME     NOT NULL COMMENT '预约时间',
  `created_at`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '提起时间',
  `end_time`     DATETIME     DEFAULT NULL COMMENT '结束时间',
  `duration`     INT          NOT NULL DEFAULT 30 COMMENT '预约时长，单位分钟',
  `topic`        VARCHAR(200) DEFAULT NULL COMMENT '预约主题',
  `status`       TINYINT      NOT NULL DEFAULT 0 COMMENT '0待确认/1已确认/2已完成/3已取消',
  `remark`       VARCHAR(200) DEFAULT NULL COMMENT '备注',
  `deleted_by_user`   TINYINT NOT NULL DEFAULT 0 COMMENT '预约人是否删除：0未删/1已删',
  `deleted_by_expert` TINYINT NOT NULL DEFAULT 0 COMMENT '专家是否删除：0未删/1已删',
  `reminded`          TINYINT NOT NULL DEFAULT 0 COMMENT '到时间是否已提醒专家：0未提醒/1已提醒',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_appoint_expert_time` (`expert_id`, `appoint_time`),
  KEY `idx_appoint_user_id` (`user_id`),
  CONSTRAINT `fk_appoint_expert_user` FOREIGN KEY (`expert_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_appoint_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='预约表';

-- ---------------------------------------------------------------------
-- 5.11 银行表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bank` (
  `id`         VARCHAR(20) NOT NULL COMMENT '银行ID，主键，由系统生成',
  `bank_name`  VARCHAR(50) NOT NULL COMMENT '银行名称，如 中国农业银行',
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_bank_name` (`bank_name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='银行表';

-- ---------------------------------------------------------------------
-- 5.12 银行代理表
-- 一行 = 一个资金方（agent_id）代理一家银行（bank_id）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `bank_agency` (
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

-- ---------------------------------------------------------------------
-- 5.13 融资申请表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `finance_apply` (
  `id`              VARCHAR(20)   NOT NULL COMMENT '申请ID',
  `apply_no`        VARCHAR(32)   NOT NULL COMMENT '申请单号，FIN+日期+流水',
  `user_id`         VARCHAR(20)   NOT NULL COMMENT '申请人ID',
  `lender_id`       VARCHAR(20)   DEFAULT NULL COMMENT '放款方ID，认投后写入',
  `purpose`         VARCHAR(200)  NOT NULL COMMENT '申请原因',
  `amount`          DECIMAL(12,2) NOT NULL COMMENT '申请金额',
  `approved_amount` DECIMAL(12,2) DEFAULT NULL COMMENT '核定金额',
  `term_months`     INT           NOT NULL COMMENT '融资期限，单位月',
  `repay_type`      VARCHAR(20)   NOT NULL COMMENT '等额本息/到期还本/按季付息',
  `bank_id`         VARCHAR(20)   DEFAULT NULL COMMENT '意向放款银行ID，外键指向 bank.id',
  `audit_status`    TINYINT       NOT NULL DEFAULT 0 COMMENT '0待审核/1审核通过/2审核驳回/3已放款/4已还清',
  `audit_opinion`   VARCHAR(200)  DEFAULT NULL COMMENT '审核意见',
  `created_at`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
  `updated_at`      DATETIME      DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_finance_apply_apply_no` (`apply_no`),
  KEY `idx_finance_apply_user_id` (`user_id`),
  KEY `idx_finance_apply_audit_status` (`audit_status`),
  KEY `idx_finance_apply_lender_id` (`lender_id`),
  KEY `idx_finance_apply_bank_id` (`bank_id`),
  CONSTRAINT `fk_finance_apply_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT,
  CONSTRAINT `fk_finance_apply_lender` FOREIGN KEY (`lender_id`) REFERENCES `user` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT,
  CONSTRAINT `fk_finance_apply_bank` FOREIGN KEY (`bank_id`) REFERENCES `bank` (`id`) ON DELETE SET NULL ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='融资申请表';

-- ---------------------------------------------------------------------
-- 5.14 融资记录表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `finance_record` (
  `id`           VARCHAR(20)   NOT NULL COMMENT '记录ID',
  `apply_id`     VARCHAR(20)   NOT NULL COMMENT '融资申请表ID',
  `investor_id`  VARCHAR(20)   NOT NULL COMMENT '投资方ID',
  `amount`       DECIMAL(12,2) NOT NULL COMMENT '放款金额',
  `is_agree`     ENUM('是','否') NOT NULL DEFAULT '是' COMMENT '是否同意认投',
  `lend_time`    DATETIME      DEFAULT NULL COMMENT '放款时间',
  `repay_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '已还金额',
  `repay_status` TINYINT       NOT NULL DEFAULT 0 COMMENT '0未还款/1部分还款/2已还清/3已逾期',
  `created_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
  `remark`       VARCHAR(200)  DEFAULT NULL COMMENT '说明',
  PRIMARY KEY (`id`),
  KEY `idx_finance_record_apply_id` (`apply_id`),
  KEY `idx_finance_record_investor_id` (`investor_id`),
  CONSTRAINT `fk_finance_record_apply` FOREIGN KEY (`apply_id`) REFERENCES `finance_apply` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `fk_finance_record_user` FOREIGN KEY (`investor_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='融资记录表';

-- ---------------------------------------------------------------------
-- 5.15 评论表（多态关联，不建物理外键）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `comment` (
  `id`          VARCHAR(20)  NOT NULL COMMENT '评论ID',
  `user_id`     VARCHAR(20)  NOT NULL COMMENT '评论人ID',
  `target_type` VARCHAR(20)  NOT NULL COMMENT 'KNOWLEDGE知识/PRODUCT商品/ORDER订单/USER个人主页',
  `target_id`   VARCHAR(20)  NOT NULL COMMENT '评论对象ID',
  `content`     VARCHAR(500) NOT NULL COMMENT '评论内容',
  `score`       TINYINT      DEFAULT NULL COMMENT '评分，1~5分',
  `parent_id`   VARCHAR(20)  DEFAULT NULL COMMENT '父评论ID，为空表示顶层评论',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常显示/0已隐藏',
  `deleted_by`  VARCHAR(20)  DEFAULT NULL COMMENT '删除人ID，管理员软删除时写入',
  `deleted_at`  DATETIME     DEFAULT NULL COMMENT '删除时间',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '评论时间',
  PRIMARY KEY (`id`),
  KEY `idx_comment_target` (`target_type`, `target_id`),
  KEY `idx_comment_user_id` (`user_id`),
  CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评论表';

-- ---------------------------------------------------------------------
-- 5.15.1 管理员操作日志表
-- 审核商品/需求、删除评价、启用禁用账号都写一条，
-- 管理员个人主页的「最近管理动作」读这张表，也是处理争议时的追责依据
-- ---------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `admin_log` (
  `id`          VARCHAR(20)  NOT NULL COMMENT '日志ID',
  `admin_id`    VARCHAR(20)  NOT NULL COMMENT '操作人ID',
  `action`      VARCHAR(30)  NOT NULL COMMENT '动作：商品通过/商品驳回/需求通过/需求驳回/删除评价/启用账号/禁用账号',
  `target_type` VARCHAR(20)  DEFAULT NULL COMMENT 'product/demand/comment/user',
  `target_id`   VARCHAR(20)  DEFAULT NULL COMMENT '目标对象ID',
  `target_name` VARCHAR(100) DEFAULT NULL COMMENT '目标名称快照，便于直接展示',
  `reason`      VARCHAR(200) DEFAULT NULL COMMENT '审核意见或删除理由',
  `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_admin_log_created_at` (`created_at`),
  KEY `idx_admin_log_admin_id` (`admin_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='管理员操作日志';

-- ---------------------------------------------------------------------
-- 5.16 商品图片表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `product_image` (
  `id`         VARCHAR(20)  NOT NULL COMMENT '图片ID',
  `product_id` VARCHAR(20)  NOT NULL COMMENT '商品ID',
  `image_url`  VARCHAR(255) NOT NULL COMMENT '图片存储路径',
  `sort_order` INT          NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前，首图为封面',
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (`id`),
  KEY `idx_product_image_product_id` (`product_id`, `sort_order`),
  CONSTRAINT `fk_product_image_product` FOREIGN KEY (`product_id`) REFERENCES `product` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='商品图片表';

-- ---------------------------------------------------------------------
-- 5.17 融资材料表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `finance_material` (
  `id`            VARCHAR(20)  NOT NULL COMMENT '材料ID',
  `apply_id`      VARCHAR(20)  NOT NULL COMMENT '融资申请ID',
  `material_name` VARCHAR(100) NOT NULL COMMENT '材料名称，如土地承包合同、销售订单、银行流水',
  `file_path`     VARCHAR(255) NOT NULL COMMENT '材料文件存储路径',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '上传时间',
  PRIMARY KEY (`id`),
  KEY `idx_finance_material_apply_id` (`apply_id`),
  CONSTRAINT `fk_finance_material_apply` FOREIGN KEY (`apply_id`) REFERENCES `finance_apply` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='融资材料表';


-- ---------------------------------------------------------------------
-- 5.18 平台公告表
-- 管理员在「管理后台 - 公告」发布，用户在「公告」页与首页「平台公告」查看
-- ---------------------------------------------------------------------

CREATE TABLE IF NOT EXISTS `announcement` (
  `id`           VARCHAR(20)   NOT NULL COMMENT '公告ID',
  `title`        VARCHAR(100)  NOT NULL COMMENT '公告标题',
  `content`      VARCHAR(2000) NOT NULL COMMENT '公告内容',
  `is_top`       TINYINT       NOT NULL DEFAULT 0 COMMENT '是否置顶：0否/1是',
  `status`       TINYINT       NOT NULL DEFAULT 1 COMMENT '状态：0隐藏/1显示',
  `publisher_id` VARCHAR(20)   NOT NULL COMMENT '发布人（管理员）ID',
  `created_at`   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
  `updated_at`   DATETIME      DEFAULT NULL COMMENT '最近更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_announcement_status_top` (`status`, `is_top`),
  CONSTRAINT `fk_announcement_publisher` FOREIGN KEY (`publisher_id`) REFERENCES `user` (`id`) ON DELETE CASCADE ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='平台公告表';


-- =====================================================================
-- 第 6 章  演示数据
-- 覆盖五种角色与各业务状态，账号密码统一 123456
-- =====================================================================

-- ---------------------------------------------------------------------
-- 6.1 账号（农户 / 投资方 / 资金方 / 农业专家 / 管理员）
-- ---------------------------------------------------------------------

-- 0. 脚本用到的演示账号（密码统一 123456，已存在则跳过）
-- ---------------------------------------------------------------------
INSERT IGNORE INTO `user`
(`id`, `phone`, `password`, `name`, `intro`, `location`, `role`, `status`) VALUES
('U0000000000000001', '13800000001', '123456', '李建国',
 '临平区种粮 12 年，主做稻花香大米与应季蔬菜，支持产地直发。', '浙江杭州', 'FARMER', 1),
('U0000000000000101', '13900000101', '123456', '张大山',
 '临平山货铺，笋干、莲藕、土鸡蛋常年有货，可少量起批。', '浙江杭州', 'FARMER', 1),
('U0000000000000102', '13900000102', '123456', '刘桂芳',
 '家里鱼塘 40 亩，草鱼、鲫鱼现捞现发，活鱼运输有经验。', '浙江湖州', 'FARMER', 1),
('U261116141104469', '11111111112', '123456', '冷雨奕',
 '城郊蔬菜大棚 60 亩，主种叶菜和茄果类。', '北京', 'FARMER', 1),
('U0000000000000002', '13800000002', '123456', '陈明',
 '关注农业加工与冷链项目，单笔 50-300 万。', '江苏南京', 'INVESTOR', 1),
('U0000000000000201', '13900000201', '123456', '恒远农产品贸易',
 '华东区域农产品采购，年均采购额 800 万，优先看产地直供。', '上海', 'INVESTOR', 1),
('U0000000000000202', '13900000202', '123456', '周晓雯',
 '做社区团购供应链，关注生鲜品类的稳定供货能力。', '浙江杭州', 'INVESTOR', 1),
('U261116214819995', '22222222223', '123456', '李海基',
 '做水果批发与社区团购，长期寻找稳定产地。', '浙江宁波', 'INVESTOR', 1),
('U261113131500001', '13800000005', '123456', '农信信贷',
 '专注涉农信贷 8 年，服务种植养殖户与合作社。', '浙江杭州', 'FUNDER', 1),
('U0000000000000003', '13800000003', '123456', '王技术',
 '县农技推广中心，主攻设施蔬菜与水肥一体化。', '浙江杭州', 'EXPERT', 1),
('U0000000000000004', '13800000004', '123456', '平台管理',
 '平台运营管理员，负责货源与需求审核。', '平台', 'ADMIN', 1),
-- 预约表要引用这三位专家，08 号脚本里也有同样的记录，重复执行会跳过
('U0000000000000301', '13800000301', '123456', '李农技',
 '县农技站退休，专攻水稻病虫害防治，田间跑得比谁都勤。', '浙江嘉兴', 'EXPERT', 1),
('U0000000000000302', '13800000302', '123456', '陈水产',
 '水产养殖 18 年，四大家鱼和虾蟹都养过，擅长水质调控。', '江苏苏州', 'EXPERT', 1),
('U0000000000000303', '13800000303', '123456', '周政策',
 '农业政策研究员，常年跟踪补贴、土地与流通政策。', '山东寿光', 'EXPERT', 1);

-- ---------------------------------------------------------------------

-- 1. 用户：补到每个角色 3 个（新增 8 个）
--    现状 FARMER 2 / ADMIN 1 / INVESTOR 1 / FUNDER 3 / EXPERT 0
-- ---------------------------------------------------------------------
INSERT INTO `user` (id, phone, password, name, intro, location, role, status, created_at, updated_at) VALUES
('U261123231000001', '11111111116', '123456', '张稻香', '种粮 10 年，主做富硒大米', '浙江杭州', 'FARMER', 1, NOW(), NOW()),
('U261123231000002', '11111111117', '123456', '李平台', '平台运营管理', '浙江杭州', 'ADMIN', 1, NOW(), NOW()),
('U261123231000003', '11111111118', '123456', '王后盾', '平台风控审核', '浙江杭州', 'ADMIN', 1, NOW(), NOW()),
('U261123231000004', '11111111119', '123456', '陈采购', '华东农产品采购，年采购 500 万', '上海', 'INVESTOR', 1, NOW(), NOW()),
('U261123231000005', '11111111120', '123456', '刘集采', '生鲜供应链采购', '江苏南京', 'INVESTOR', 1, NOW(), NOW()),
('U261123231000006', '11111111121', '123456', '赵植保', '省农科院植保方向，病虫害防治', '浙江杭州', 'EXPERT', 1, NOW(), NOW()),
('U261123231000007', '11111111122', '123456', '孙农技', '农技推广，水稻高产栽培', '江苏南京', 'EXPERT', 1, NOW(), NOW()),
('U261123231000008', '11111111123', '123456', '周养殖', '水产养殖 15 年，鱼塘管理', '浙江湖州', 'EXPERT', 1, NOW(), NOW());

-- ---------------------------------------------------------------------


-- 6.1.3 演示业务数据引用的其他账号（商品、融资、订单的归属人）
INSERT IGNORE INTO `user` (id, phone, password, name, intro, location, role, status, created_at, updated_at) VALUES
('U261119172505522', '11111111124', '123456', '王土根',   '散养土鸡蛋与淡水鱼，湖边 30 亩水面',        '浙江湖州', 'FARMER',   1, NOW(), NOW()),
('U261121171442751', '11111111125', '123456', '绿源采购', '生鲜采购商，专做蛋品与水产批发',            '浙江杭州', 'INVESTOR', 1, NOW(), NOW()),
('U261123193950756', '11111111126', '123456', '禾丰金服', '县域农业金融服务，专注设施农业',            '浙江杭州', 'FUNDER',   1, NOW(), NOW()),
('U261123195604156', '11111111127', '123456', '丰泽资本', '农业产业基金，支持加工与仓储项目',          '江苏南京', 'FUNDER',   1, NOW(), NOW()),
('U261123200440517', '11111111128', '123456', '沃野信贷', '农资与种植环节小额信贷',                    '浙江宁波', 'FUNDER',   1, NOW(), NOW()),
('U261123202322308', '11111111129', '123456', '吴稻生',   '水稻种植 200 亩，计划扩种与购置设备',        '江苏盐城', 'FARMER',   1, NOW(), NOW());

-- ---------------------------------------------------------------------
-- 6.2 钱包（一人一钱包）
-- ---------------------------------------------------------------------

-- 2. 钱包：给新增的 8 个用户各建一个钱包（一人一钱包）
-- ---------------------------------------------------------------------
INSERT INTO `wallet` (id, user_id, balance, frozen_amount, pay_password, created_at, updated_at) VALUES
('W261123231000001', 'U261123231000001', 0.00, 0.00, NULL, NOW(), NOW()),
('W261123231000002', 'U261123231000002', 0.00, 0.00, NULL, NOW(), NOW()),
('W261123231000003', 'U261123231000003', 0.00, 0.00, NULL, NOW(), NOW()),
('W261123231000004', 'U261123231000004', 0.00, 0.00, NULL, NOW(), NOW()),
('W261123231000005', 'U261123231000005', 0.00, 0.00, NULL, NOW(), NOW()),
('W261123231000006', 'U261123231000006', 0.00, 0.00, NULL, NOW(), NOW()),
('W261123231000007', 'U261123231000007', 0.00, 0.00, NULL, NOW(), NOW()),
('W261123231000008', 'U261123231000008', 0.00, 0.00, NULL, NOW(), NOW());

-- 资金方是放款方，钱包余额就是放款资金池。
-- 不预置额度的话，资金方点「放款」会直接提示「余额不足」，
-- 而单笔充值上限只有 5 万，超过 5 万的申请要反复充值才能放出去。
INSERT IGNORE INTO `wallet` (id, user_id, balance, frozen_amount, pay_password, created_at, updated_at)
SELECT CONCAT('W', SUBSTRING(u.id, 2)), u.id, 2000000.00, 0.00, NULL, NOW(), NOW()
FROM `user` u
WHERE u.role = 'FUNDER'
  AND NOT EXISTS (SELECT 1 FROM `wallet` w WHERE w.user_id = u.id);

-- ---------------------------------------------------------------------


INSERT IGNORE INTO `wallet` (id, user_id, balance, frozen_amount, pay_password, created_at, updated_at) VALUES
('W261123231000011', 'U261119172505522', 12000.00,  0.00, NULL, NOW(), NOW()),
('W261123231000012', 'U261121171442751', 80000.00,  0.00, NULL, NOW(), NOW()),
('W261123231000013', 'U261123193950756', 500000.00, 0.00, NULL, NOW(), NOW()),
('W261123231000014', 'U261123195604156', 600000.00, 0.00, NULL, NOW(), NOW()),
('W261123231000015', 'U261123200440517', 300000.00, 0.00, NULL, NOW(), NOW()),
('W261123231000016', 'U261123202322308', 26000.00,  0.00, NULL, NOW(), NOW());

-- ---------------------------------------------------------------------
-- 6.3 银行与银行代理（一个资金方代理一家银行）
-- ---------------------------------------------------------------------

-- 1. 银行字典
-- ---------------------------------------------------------------------
INSERT IGNORE INTO `bank` (`id`, `bank_name`, `created_at`) VALUES
('BK0000000000000001', '中国农业银行',      '2026-10-01 09:00:00'),
('BK0000000000000002', '中国农村商业银行',  '2026-10-01 09:00:00'),
('BK0000000000000003', '中国邮政储蓄银行',  '2026-10-01 09:00:00'),
('BK0000000000000004', '中国建设银行',      '2026-10-01 09:00:00');

-- ---------------------------------------------------------------------
-- 2. 银行代理关系：农信信贷（FUNDER）代理中国农业银行
-- ---------------------------------------------------------------------
INSERT IGNORE INTO `bank_agency` (`id`, `agent_id`, `bank_id`, `created_at`) VALUES
('BA0000000000000001', 'U261113131500001', 'BK0000000000000001', '2026-10-08 10:00:00');

-- ---------------------------------------------------------------------

-- 3. 银行：补 5 家
-- ---------------------------------------------------------------------
INSERT INTO `bank` (id, bank_name, created_at) VALUES
('BK261123231000001', '惠农银行', NOW()),
('BK261123231000002', '富农村镇银行', NOW()),
('BK261123231000003', '金穗银行', NOW()),
('BK261123231000004', '绿源银行', NOW()),
('BK261123231000005', '禾丰银行', NOW());

-- ---------------------------------------------------------------------


INSERT IGNORE INTO `bank_agency` (`id`, `agent_id`, `bank_id`, `created_at`) VALUES
('BA0000000000000002', 'U261123193950756', 'BK261123231000001', NOW()),
('BA0000000000000003', 'U261123195604156', 'BK261123231000002', NOW()),
('BA0000000000000004', 'U261123200440517', 'BK261123231000003', NOW());

-- ---------------------------------------------------------------------
-- 6.4 农业知识（专家账号与文章）
-- ---------------------------------------------------------------------

-- ---------------------------------------------------------------------
-- 农业知识演示数据：补 4 位专家 + 15 篇文章
-- 可重复执行：用户与文章都用固定 ID，已存在则跳过
-- 密码与演示账号一致：123456
-- ---------------------------------------------------------------------

INSERT IGNORE INTO `user` (`id`, `phone`, `password`, `name`, `intro`, `location`, `role`, `status`) VALUES
('U0000000000000301', '13800000301', '123456', '李农技',
 '县农技站退休，专攻水稻病虫害防治，田间跑得比谁都勤。', '浙江嘉兴', 'EXPERT', 1),
('U0000000000000302', '13800000302', '123456', '陈水产',
 '水产养殖 18 年，四大家鱼和虾蟹都养过，擅长水质调控。', '江苏苏州', 'EXPERT', 1),
('U0000000000000303', '13800000303', '123456', '周政策',
 '农业政策研究员，常年跟踪补贴、土地与流通政策。', '山东寿光', 'EXPERT', 1);

INSERT IGNORE INTO `agc_knowledge` (`id`, `user_id`, `title`, `content`, `category`, `view_count`, `status`, `created_at`) VALUES
('K0000000000000001', 'U0000000000000003', '大棚番茄秋延后栽培的三个关键期', '秋延后番茄能不能卖上价，就看三个时间点卡得准不准。

一、定植期（8 月中下旬）
苗龄 30 到 35 天、四叶一心时定植，株距 35 厘米、行距 60 厘米。这段时间棚内温度高，定植后三天要遮阳，上午十点到下午四点盖遮阳网，其余时间揭开，否则苗会徒长。

二、开花坐果期（9 月下旬到 10 月上旬）
白天保持 25 到 28 度，夜间不低于 15 度。温度超过 30 度花粉活力下降，容易落花，要及时放风。第一穗果坐住后再追肥，每亩用平衡水溶肥 5 公斤，兑水冲施，不要过早施氮肥。

三、转色期（11 月上中旬）
棚温降到 12 度以下转色会变慢，夜间要加盖二层膜。这时要控水，土壤见干见湿，湿度大容易裂果和灰霉病。采收前七天停止追肥，果实风味更足。

补一句：秋延后最怕连阴天，连续三天没太阳就要补光，同时减少浇水，等天晴再恢复正常管理。', '种植技术', 1240, 1, '2026-11-15 09:20:00'),

('K0000000000000002', 'U0000000000000301', '水稻稻飞虱防治：抓住低龄若虫期', '稻飞虱一旦形成冒穿，再打药就晚了。关键是低龄若虫高峰期这一次。

怎么判断时间：田间拍查，每丛平均有 5 到 8 头若虫、且多数是二龄三龄，就是防治适期。长江中下游一般在 8 月下旬到 9 月上旬，晚稻再往后推十天左右。

用什么药：优先选三氟苯嘧啶、吡蚜酮这类对天敌影响小的，按标签剂量兑水 30 公斤，重点喷稻株中下部。水稻封行后药液很难下去，可以把喷头斜向下压，或者用弥雾机。

注意事项：
1. 同一片田不要连续两次用同一种药，抗性上得很快；
2. 施药前田间保留 3 到 5 厘米浅水层，效果更好；
3. 高温天避开中午，上午九点前、下午四点后施药；
4. 用药后六小时内下雨要补喷。

如果已经出现冒穿，先把田水排干，用速效药压低虫口，三天后再复查一次，不要指望一次打干净。', '种植技术', 860, 1, '2026-11-14 10:05:00'),

('K0000000000000003', 'U0000000000000301', '土壤酸化改良的六步清单', '南方大棚种几年后土壤发酸，pH 掉到 5 以下，根系就长不好。改良不用一次到位，按这六步走。

1. 先测土。取 0 到 20 厘米耕层，五点混合，送县农技中心测 pH 和有机质，几十块钱，比自己瞎猜准。
2. 石灰要算量。pH 5.0 左右的田块，每亩用生石灰 75 到 100 公斤，撒施后翻耕 15 厘米，不要年年撒，隔两年一次。
3. 增施有机肥。腐熟的商品有机肥每亩 300 到 500 公斤，和石灰错开半个月用，否则氮会挥发。
4. 换用生理碱性肥料。硝酸钙、草木灰这类可以替代一部分硫酸铵、氯化钾。
5. 水旱轮作。条件允许就种一季水稻，酸化和盐渍化都能缓过来。
6. 少用含氯肥料。长期用氯化钾的棚，酸化会更快。

改良是个慢功夫，一年 pH 能提 0.3 到 0.5 就算不错，别指望一季见效。', '种植技术', 532, 1, '2026-11-10 15:40:00'),

('K0000000000000004', 'U0000000000000003', '柑橘黄龙病识别要点与处置流程', '黄龙病没有特效药，早发现、早挖除，是唯一有效的办法。

典型症状三看：
一看叶。出现斑驳黄化，黄绿相间、边界模糊，区别于缺锌缺镁的均匀黄化。
二看果。果实小而畸形，转色时果蒂附近先红、其余青，俗称红鼻子果。
三看梢。新梢短、叶片僵化，树势一年比一年弱。

处置流程：
1. 发现疑似树，先挂牌，不要马上砍，观察 15 到 30 天；
2. 结合木虱发生情况判断，木虱是传播媒介，果园里有木虱更要警惕；
3. 确诊后整株挖除，树桩要处理掉，不能留在地里；
4. 挖除前全园喷一次防治木虱的药，防止病树上的木虱飞到健康树；
5. 补种必须用无病毒苗，这个钱不能省。

日常防控就一句话：管好木虱、用健康苗、勤巡园。', '种植技术', 1780, 1, '2026-11-08 08:30:00'),

('K0000000000000005', 'U0000000000000003', '冬季大棚保温的三层做法', '寒潮来之前，把这三层做好，棚内能差 4 到 6 度。

第一层：棚膜本身。用 PO 膜而不是普通 PE 膜，保温性好一档；旧膜透光率下降，该换就换。膜要绷紧，松了容易积水积雪。

第二层：二层膜或内保温。棚内加一道薄膜，白天拉开、夜间合上，形成空气隔层。注意白天必须拉开，不然湿气排不出去，病害更重。

第三层：地面覆盖。地膜加稻草，或者直接铺一层稻壳，能减少地面散热。根区温度比空气温度更影响生长。

再加两个细节：
- 棚四周尤其是北侧，用草帘或保温被挡一下，风大的地方效果明显；
- 寒潮期间不要浇水，湿度高会加剧低温伤害。

如果棚内已经降到 5 度以下，临时加温要有人守着，煤炉加温一定要通风，防止一氧化碳中毒。', '种植技术', 2360, 1, '2026-11-05 16:10:00'),

('K0000000000000006', 'U0000000000000302', '草鱼越冬前的投喂与水质管理', '越冬掉膘是草鱼养殖最容易被忽视的损失，管理得当能少掉两三成。

投喂：水温降到 12 度以前，把投喂量逐步降到正常量的 1 到 2 个百分点，饲料换成低蛋白的越冬料，减少肠道负担。水温 8 度以下基本停料，天晴中午可以少量投一点。

水质：越冬前把水位加到 2 米以上，水体大、温度稳。氨氮和亚硝酸盐超标的一定要先调好再越冬，否则整个冬天都在死鱼。用生石灰清塘的老办法仍然有效，每亩 15 到 20 公斤，化浆泼洒。

密度：越冬池每亩不要超过 800 公斤，密度大了容易缺氧。有条件的把规格分开，大鱼小鱼不要混在一起越冬。

日常：封冰期每天中午破冰增氧，南方不结冰也要坚持开增氧机，晴天中午开两小时，阴天凌晨开。发现鱼在水面浮头，立刻加大增氧并换水。', '养殖技术', 641, 1, '2026-11-14 14:20:00'),

('K0000000000000007', 'U0000000000000302', '蛋鸡秋冬季节光照与产蛋率', '秋冬产蛋率掉得快，八成是光照没管好。

光照时长：产蛋期稳定在 16 小时，不能缩短。秋冬自然光照不足，早晚补光，早上五点开灯、晚上九点关灯，用一个定时器控制，比人记靠谱。

光照强度：每平方米 3 到 5 瓦，灯泡离地 2 米，灯距 3 米，光线均匀比亮度更重要。灯泡脏了要擦，灰尘会挡掉三成光。

补光原则：只能加不能减。一旦把光照时间加上去，整个产蛋期就不能再减，减了会诱发换羽、停产。

配套两件事：
1. 温度。鸡舍保持 13 到 18 度，低于 10 度采食量上升、产蛋下降，该保温就保温，但别把通风全堵死，氨气浓度高同样掉蛋。
2. 营养。天冷能量需求上升，饲料里适当提高玉米比例，同时保证钙磷，蛋壳质量才稳得住。', '养殖技术', 918, 1, '2026-11-11 09:00:00'),

('K0000000000000008', 'U0000000000000302', '生猪常见呼吸道病的早期信号', '猪呼吸道病发展到咳嗽明显时，已经传了一圈。早期信号其实在采食和体温上。

四个信号：
1. 采食量下降 5 到 10 个百分点，但看不出明显病猪，这是最早的提示；
2. 早晨巡栏听到零星干咳，尤其是刚起床时；
3. 猪卧姿改变，喜欢趴在水嘴附近或者墙角；
4. 体温 40 度以上，耳朵、腹下发绀。

常见三类病因：
- 支原体肺炎：干咳、生长慢，解剖见肺尖叶肉变；
- 传染性胸膜肺炎：突然死亡，口鼻有泡沫状分泌物；
- 蓝耳病：母猪流产、仔猪呼吸困难，需要实验室确诊。

处理原则：先隔离病猪，再做药敏或者送检，不要一上来就全场投药。通风和密度是根子上的问题，氨气浓度超过 25ppm，用什么药都费劲。

提醒一句：秋冬为了保温把门窗关死，呼吸道病必然高发，保温与通风要平衡。', '养殖技术', 1502, 1, '2026-11-07 11:30:00'),

('K0000000000000009', 'U0000000000000302', '冬季鱼塘缺氧的三个前兆', '冬天也会缺氧，而且比夏天更难察觉，因为鱼不浮头。

前兆一：水色变暗。越冬期以硅藻、隐藻为主，水色是茶褐色或黄绿色。如果水发黑、发臭，说明有机质在厌氧分解，夜里必然缺氧。

前兆二：鱼群散在池边。正常越冬鱼群集中在深水区，如果鱼散到浅水、靠边，多半是底层缺氧在找氧。

前兆三：冰面或水面有气泡。气泡是底泥发酵产生的甲烷和硫化氢，说明底层已经缺氧。

应对：
1. 晴天中午开增氧机两小时，把表层富氧水打到下层；
2. 每亩备 5 到 10 公斤增氧剂，紧急时全池泼洒；
3. 越冬前把底泥清一清，淤泥超过 30 厘米的池塘最容易出事；
4. 别在越冬期大量施肥，肥水会加重夜间耗氧。', '养殖技术', 430, 1, '2026-11-03 13:15:00'),

('K0000000000000010', 'U0000000000000303', '2026 年农机购置补贴申领流程', '今年的农机补贴继续走“自主购机、定额补贴、先购后补、县级结算、直补到卡”。

一、谁能申请
从事农业生产的个人和农业生产经营组织，购机发票上的名字必须是申请人本人或本组织。

二、补贴机具范围
以省级补贴机具目录为准，今年新增了部分丘陵山区小型机具和烘干设备。买之前一定先查目录，目录外的机具不给补。

三、办理流程
1. 自主选机购机，索要正规发票；
2. 带身份证、发票、银行卡、机具铭牌照片，到县级农机部门或乡镇便民服务中心申请；
3. 工作人员核验机具，部分机具需要现场演示；
4. 公示 5 个工作日；
5. 县级财政结算，补贴直接打到卡上。

四、注意事项
- 补贴额是定额，不是按比例，买贵了不会多补；
- 同一台机具不能重复享受补贴；
- 申请时限一般是购机后 6 个月内，过期视同放弃；
- 各地材料要求略有差异，去之前打个电话问清楚，少跑冤枉路。', '政策资讯', 2103, 1, '2026-11-12 08:50:00'),

('K0000000000000011', 'U0000000000000303', '高标准农田建设补贴怎么申请', '高标准农田项目是自上而下立项的，不是想申请就能随时申请，但村集体和经营主体可以主动争取。

谁能报：以村集体经济组织、农民合作社、家庭农场、涉农企业为实施主体，通常要求集中连片，平原地区不低于 500 亩，丘陵山区可适当降低。

建设内容：土地平整、灌排设施、田间道路、农田防护与生态环境保持、输配电等。核心是“田成方、路相通、渠相连、旱能灌、涝能排”。

申报路径：
1. 每年年初向乡镇农业农村服务中心报需求；
2. 县级农业农村局编制年度项目库；
3. 纳入项目库后做初步设计、评审；
4. 批复后组织施工，竣工验收后移交管护。

提醒三点：
- 项目资金是财政资金，不允许套取，验收很严；
- 占地调整要提前和农户谈妥，别等开工再扯皮；
- 建成后的管护责任要落实到人，不然两三年就荒废。', '政策资讯', 1120, 1, '2026-11-09 10:40:00'),

('K0000000000000012', 'U0000000000000303', '农产品产地冷藏保鲜设施补助要点', '产地冷藏保鲜设施建设，这几年补助力度一直不小，尤其支持田头小冷库。

支持对象：县级以上示范家庭农场、农民合作社、已登记的农村集体经济组织。

支持内容：通风贮藏库、机械冷库、气调贮藏库、预冷及配套设施设备。注意是新建或改扩建，单纯买一台移动冷柜不在范围内。

补助标准：一般按设施类型定额补助，冷藏库每立方米补助有上限，单个主体补助总额也有封顶线，具体看省级实施方案。

申请流程：
1. 关注省级农业农村部门年度通知，通常上半年发布；
2. 编制建设方案，明确选址、库容、设备清单；
3. 县级审核、公示；
4. 先建后补，建成验收合格后拨付。

容易踩的坑：
- 土地性质要先落实，基本农田上不能建；
- 冷库用电容量提前和供电所沟通，建好再增容很麻烦；
- 发票、合同、验收资料要留存齐全，补贴核查要看。', '政策资讯', 720, 1, '2026-11-04 09:10:00'),

('K0000000000000013', 'U0000000000000303', '生猪价格周期怎么看', '猪价这几年周期变短、波动变急，但基本的判断框架没变。

一看能繁母猪存栏。这是先行指标，从配种到肥猪出栏大约 10 个月，能繁母猪存栏的变化，基本决定了 10 个月后的供应。农业农村部每月公布数据，关注环比连续三个月的变化，比看单月更有意义。

二看二次育肥情绪。标猪价格低于肥猪价格时，二次育肥会进场，短期抬价、后期集中出栏又会砸价，这一块会放大波动。

三看消费季节性。四季度腌腊、元旦春节是传统旺季，但近几年旺季不旺的情况变多，不能按老经验压栏。

四看饲料成本。玉米、豆粕价格决定养殖盈亏平衡点，猪价没怎么变但成本降了，养殖户就不愿意去产能，周期会被拉长。

给养殖户的建议：不要赌单边行情，把出栏节奏摊平，比押对一次价格更稳。', '市场行情', 1680, 1, '2026-11-13 07:40:00'),

('K0000000000000014', 'U0000000000000303', '十一月蔬菜批发价走势与备货建议', '十一月是北方设施菜和南方露地菜交替上市的月份，价格波动有明显规律。

走势判断：
- 上旬：北方大棚菜开始放量，价格从高位回落；
- 中旬：南方菜还没大量上市，遇到寒潮容易短期反弹；
- 下旬：南方菜集中上市，叶菜类价格通常走到阶段性低点。

品类分化：
叶菜类对温度最敏感，寒潮一来涨幅最大、跌得也最快；根茎类耐储，价格相对平稳；茄果类受大棚成本支撑，跌幅有限。

给采购方的建议：
1. 叶菜按三到五天用量备货，不要囤；
2. 根茎类可以在下旬低价时多备，窖藏条件好的可备一个月量；
3. 关注产地天气，寒潮预警发布后提前锁价，比事后追高划算。

给种植户的建议：错峰上市永远比赌价格可靠，能提前或推后一周，收益差得很明显。', '市场行情', 950, 1, '2026-11-15 11:00:00'),

('K0000000000000015', 'U0000000000000303', '柑橘集中上市期怎么定价', '十一月中下旬沙糖桔、沃柑陆续上市，同一片产区价格能差一倍，差别在定价方法。

先算清成本底线：种植成本加采摘、分选、包装、运输，得出每斤的保本价。低于这个价宁可不卖，存园等行情，但要注意留树保鲜的极限，一般不超过一个月。

再看三个价：
1. 产地收购价。以当地代办报价为基准，多问三家；
2. 批发市场价。销地批发价减掉运费、损耗、档口费用，倒推能接受的价格；
3. 电商价。电商对果径、糖度要求高，但溢价也高，适合分级销售。

分级是关键：统货一个价最省事也最吃亏。把果子按果径分三级，一级走电商和商超，二级走批发，三级走加工，综合收益比统货高 15% 到 30%。

最后一点：不要因为一天的价格波动就急着出手，集中上市期价格天天变，谈好订单再采摘，比采下来等买家强。', '市场行情', 380, 1, '2026-11-06 16:30:00');


-- ---------------------------------------------------------------------
-- 6.5 商品、交易与融资演示数据
-- 说明：6.5 与 6.6 是两批来源互补的演示数据——
--       6.5 偏「商品 + 订单 + 评价」的交易链路，6.6 偏「需求大厅 + 融资」；
--       两者账号、银行、商品相互独立，可整体执行，也可只保留其中一批。
-- ---------------------------------------------------------------------

-- 6.5.1 商品（审核通过且在售，货源大厅可见）
-- ---------------------------------------------------------------------
INSERT INTO `product` (id, user_id, name, category, price, unit, stock, view_count, product_detail, audit_status, status, listed_at) VALUES
('P261123231000001', 'U261123231000001', '富硒大米', '粮食', 4.80, '斤', 2000, 12, '当季新米，富硒，碎米率低于 3%', 1, 1, NOW()),
('P261123231000002', 'U261123231000001', '红富士苹果', '水果', 6.50, '斤', 1500, 8, '脆甜多汁，产地直发', 1, 1, NOW()),
('P261123231000003', 'U261119172505522', '散养土鸡蛋', '禽畜', 1.50, '个', 3000, 20, '农家散养，蛋黄饱满', 1, 1, NOW()),
('P261123231000004', 'U261119172505522', '新鲜鲫鱼', '水产', 12.00, '斤', 500, 5, '现捞现发，活鱼运输', 1, 1, NOW()),
('P261123231000005', 'U261123231000001', '大棚黄瓜', '蔬菜', 3.20, '斤', 800, 3, '无公害，清脆爽口', 1, 1, NOW());

-- ---------------------------------------------------------------------
-- 6.5.2 商品图片
-- ---------------------------------------------------------------------
INSERT INTO `product_image` (id, product_id, image_url, sort_order, created_at) VALUES
('PI26112323100001', 'P261123231000001', '/upload/product/P261123231000001.jpg', 0, NOW()),
('PI26112323100002', 'P261123231000002', '/upload/product/P261123231000002.jpg', 0, NOW()),
('PI26112323100003', 'P261123231000003', '/upload/product/P261123231000003.jpg', 0, NOW()),
('PI26112323100004', 'P261123231000004', '/upload/product/P261123231000004.jpg', 0, NOW()),
('PI26112323100005', 'P261123231000005', '/upload/product/P261123231000005.jpg', 0, NOW());

-- ---------------------------------------------------------------------
-- 6.5.3 需求（审核通过，大厅可见）
-- ---------------------------------------------------------------------
INSERT INTO `demand` (id, user_id, title, content, category, quantity, unit, expect_price, deadline, status, audit_status, created_at) VALUES
('D261123231000001', 'U261123231000004', '求购富硒大米', '要求当季新米，可长期合作', '粮食', 5000.00, '斤', 5.00, '2026-12-10', 0, 1, NOW()),
('D261123231000002', 'U261123231000005', '求购红富士苹果', '果径 80mm 以上，甜度高', '水果', 3000.00, '斤', 7.00, '2026-12-15', 0, 1, NOW()),
('D261123231000003', 'U261121171442751', '求购土鸡蛋', '散养土鸡蛋，日供 500 个', '禽畜', 2000.00, '个', 1.60, '2026-12-20', 0, 1, NOW()),
('D261123231000004', 'U261123231000004', '求购鲫鱼', '规格 0.5 斤以上，活鱼', '水产', 800.00, '斤', 11.00, '2026-12-18', 0, 1, NOW()),
('D261123231000005', 'U261123231000005', '求购大棚黄瓜', '新鲜无公害，日供 300 斤', '蔬菜', 1000.00, '斤', 3.50, '2026-12-12', 0, 1, NOW());

-- ---------------------------------------------------------------------
-- 6.5.4 融资申请（覆盖待审核/待放款/已放款/已驳回）
-- ---------------------------------------------------------------------
INSERT INTO `finance_apply` (id, apply_no, user_id, lender_id, purpose, amount, approved_amount, term_months, repay_type, bank_id, audit_status, audit_opinion, created_at, updated_at) VALUES
('FA261123231000001', 'FIN261123231000001', 'U261123231000001', NULL, '扩建蔬菜大棚 6 亩，购置灌溉设备', 50000.00, NULL, 12, '等额本息', 'BK261123231000004', 0, NULL, NOW(), NOW()),
('FA261123231000002', 'FIN261123231000002', 'U261119172505522', NULL, '购置联合收割机一台', 30000.00, NULL, 6, '到期还本', 'BK261123231000005', 0, NULL, NOW(), NOW()),
('FA261123231000003', 'FIN261123231000003', 'U261123231000001', NULL, '鱼塘改造，铺设增氧设备', 80000.00, NULL, 24, '按季付息', 'BK261123231000003', 1, NULL, NOW(), NOW()),
('FA261123231000004', 'FIN261123231000004', 'U261119172505522', NULL, '购买鸡饲料一批', 10000.00, NULL, 6, '到期还本', 'BK261123231000001', 2, '材料不完整，请补充近半年银行流水', NOW(), NOW()),
('FA261123231000005', 'FIN261123231000005', 'U261123231000001', 'U261123193950756', '新建钢架大棚 10 亩', 60000.00, 60000.00, 12, '等额本息', 'BK261123231000001', 3, NULL, NOW(), NOW()),
('FA261123231000006', 'FIN261123231000006', 'U261123202322308', 'U261123195604156', '扩大水稻种植面积', 45000.00, 45000.00, 12, '等额本息', 'BK261123231000002', 3, NULL, NOW(), NOW()),
('FA261123231000007', 'FIN261123231000007', 'U261119172505522', 'U261123200440517', '采购化肥与农药', 20000.00, 20000.00, 6, '到期还本', 'BK261123231000003', 3, NULL, NOW(), NOW()),
('FA261123231000008', 'FIN261123231000008', 'U261123231000001', 'U261123193950756', '建设农产品冷藏库', 90000.00, 90000.00, 24, '按季付息', 'BK261123231000001', 3, NULL, NOW(), NOW()),
('FA261123231000009', 'FIN261123231000009', 'U261123231000001', 'U261123195604156', '购置自动包装流水线', 35000.00, 35000.00, 12, '等额本息', 'BK261123231000002', 3, NULL, NOW(), NOW());

-- ---------------------------------------------------------------------
-- 6.5.5 放款记录
-- ---------------------------------------------------------------------
INSERT INTO `finance_record` (id, apply_id, investor_id, amount, is_agree, lend_time, repay_amount, repay_status, created_at, remark) VALUES
('FR261123231000001', 'FA261123231000005', 'U261123193950756', 60000.00, '是', NOW(), 0.00, 0, NOW(), '融资放款'),
('FR261123231000002', 'FA261123231000006', 'U261123195604156', 45000.00, '是', NOW(), 0.00, 0, NOW(), '融资放款'),
('FR261123231000003', 'FA261123231000007', 'U261123200440517', 20000.00, '是', NOW(), 0.00, 0, NOW(), '融资放款'),
('FR261123231000004', 'FA261123231000008', 'U261123193950756', 90000.00, '是', NOW(), 0.00, 0, NOW(), '融资放款'),
('FR261123231000005', 'FA261123231000009', 'U261123195604156', 35000.00, '是', NOW(), 0.00, 0, NOW(), '融资放款');

-- ---------------------------------------------------------------------
-- 6.5.6 融资材料
-- ---------------------------------------------------------------------
INSERT INTO `finance_material` (id, apply_id, material_name, file_path, created_at) VALUES
('FM26112323100001', 'FA261123231000001', '土地承包合同', '/upload/material/contract_1.pdf', NOW()),
('FM26112323100002', 'FA261123231000001', '近半年银行流水', '/upload/material/bill_1.xlsx', NOW()),
('FM26112323100003', 'FA261123231000005', '土地承包合同', '/upload/material/contract_5.pdf', NOW()),
('FM26112323100004', 'FA261123231000008', '冷库建设方案', '/upload/material/plan_8.pdf', NOW()),
('FM26112323100005', 'FA261123231000009', '营业执照副本', '/upload/material/license_9.jpg', NOW());

-- ---------------------------------------------------------------------
-- 6.5.7 农业知识（专家发布）
-- ---------------------------------------------------------------------
INSERT INTO `agc_knowledge` (id, user_id, title, content, category, view_count, status, created_at, updated_at) VALUES
('K261123231000001', 'U261123231000006', '水稻稻瘟病的识别与防治', '稻瘟病是水稻主要病害之一，防治要点在于选用抗病品种、合理施肥、及时喷药。', '种植技术', 66, 1, NOW(), NOW()),
('K261123231000002', 'U261123231000007', '高产水稻栽培技术要点', '从育秧、插秧到水肥管理，掌握关键期管理是高产的前提。', '种植技术', 42, 1, NOW(), NOW()),
('K261123231000003', 'U261123231000008', '鱼塘水质管理的几个关键指标', '溶氧、氨氮、pH 值是鱼塘水质的三大指标，日常需定期检测。', '养殖技术', 35, 1, NOW(), NOW()),
('K261123231000004', 'U261123231000006', '蔬菜大棚病虫害绿色防控', '采用物理防治与生物防治相结合，减少化学农药使用。', '种植技术', 28, 1, NOW(), NOW()),
('K261123231000005', 'U261123231000007', '2026 年稻谷市场行情分析', '受供需影响，本年度稻谷价格稳中有升，建议农户适时售粮。', '市场行情', 51, 1, NOW(), NOW());

-- ---------------------------------------------------------------------
-- 6.5.8 专家预约
-- ---------------------------------------------------------------------
INSERT INTO `appoint` (id, expert_id, user_id, appoint_time, created_at, end_time, duration, topic, status, remark) VALUES
('A261123231000001', 'U261123231000006', 'U261123231000001', '2026-11-26 10:00:00', NOW(), '2026-11-26 11:00:00', 60, '水稻病害现场诊断', 0, NULL),
('A261123231000002', 'U261123231000007', 'U261119172505522', '2026-11-27 14:00:00', NOW(), '2026-11-27 15:00:00', 60, '高产栽培技术指导', 1, NULL),
('A261123231000003', 'U261123231000008', 'U261123231000001', '2026-11-28 09:00:00', NOW(), '2026-11-28 10:00:00', 60, '鱼塘水质检测', 0, NULL),
('A261123231000004', 'U261123231000006', 'U261123202322308', '2026-12-02 15:00:00', NOW(), '2026-12-02 16:00:00', 60, '大棚蔬菜病虫害', 0, NULL),
('A261123231000005', 'U261123231000008', 'U261119172505522', '2026-12-05 10:00:00', NOW(), '2026-12-05 11:00:00', 60, '水产养殖答疑', 0, NULL);

-- ---------------------------------------------------------------------
-- 6.5.9 商品评价
-- ---------------------------------------------------------------------
INSERT INTO `comment` (id, user_id, target_type, target_id, content, score, parent_id, status, created_at) VALUES
('C261123231000001', 'U261123231000004', 'PRODUCT', 'P261123231000001', '大米品质很好，包装也严实，会回购。', 5, NULL, 1, NOW()),
('C261123231000002', 'U261123231000005', 'PRODUCT', 'P261123231000002', '苹果很甜，物流也快。', 5, NULL, 1, NOW()),
('C261123231000003', 'U261123231000004', 'KNOWLEDGE', 'K261123231000001', '讲得很实用，学习了。', 5, NULL, 1, NOW()),
('C261123231000004', 'U261121171442751', 'PRODUCT', 'P261123231000003', '鸡蛋新鲜，包装严实没有破损。', 4, NULL, 1, NOW()),
('C261123231000005', 'U261123231000005', 'PRODUCT', 'P261123231000004', '鲫鱼是活的，很新鲜。', 5, NULL, 1, NOW());

-- ---------------------------------------------------------------------
-- 6.5.10 购物车
-- ---------------------------------------------------------------------
INSERT INTO `cart` (id, user_id, product_id, count, unit, unit_price, added_at) VALUES
('CT26112323100001', 'U261123231000004', 'P261123231000001', 100, '斤', 4.80, NOW()),
('CT26112323100002', 'U261123231000004', 'P261123231000002', 50, '斤', 6.50, NOW()),
('CT26112323100003', 'U261123231000005', 'P261123231000003', 200, '个', 1.50, NOW()),
('CT26112323100004', 'U261121171442751', 'P261123231000004', 30, '斤', 12.00, NOW()),
('CT26112323100005', 'U261123231000005', 'P261123231000005', 80, '斤', 3.20, NOW());

-- ---------------------------------------------------------------------
-- 6.5.11 订单（覆盖待付款/待发货/待收货/已完成/已取消）
-- ---------------------------------------------------------------------
INSERT INTO `order` (id, seller_id, buyer_id, product_id, product_name, count, unit, unit_price, total_amount, address, receiver_name, receiver_phone, order_status, pay_status, created_at) VALUES
('O261123231000001', 'U261123231000001', 'U261123231000004', 'P261123231000001', '富硒大米', 500, '斤', 4.80, 2400.00, '上海市浦东新区', '陈采购', '11111111119', 0, 0, NOW()),
('O261123231000002', 'U261123231000001', 'U261123231000005', 'P261123231000002', '红富士苹果', 300, '斤', 6.50, 1950.00, '江苏省南京市', '刘集采', '11111111120', 1, 1, NOW()),
('O261123231000003', 'U261119172505522', 'U261121171442751', 'P261123231000003', '散养土鸡蛋', 500, '个', 1.50, 750.00, '浙江省杭州市', '绿巨人', '11111111112', 2, 1, NOW()),
('O261123231000004', 'U261119172505522', 'U261123231000004', 'P261123231000004', '新鲜鲫鱼', 100, '斤', 12.00, 1200.00, '上海市浦东新区', '陈采购', '11111111119', 3, 1, NOW()),
('O261123231000005', 'U261123231000001', 'U261123231000005', 'P261123231000005', '大棚黄瓜', 200, '斤', 3.20, 640.00, '江苏省南京市', '刘集采', '11111111120', 4, 2, NOW());

-- 6.6.1 需求大厅
--    audit_status：0待审核/1通过/2驳回；status：0待响应/1已匹配/2已关闭
--    大厅只显示 audit_status=1 的，所以主体数据都是已通过；
--    另留 1 条待审核、1 条已驳回，方便管理后台演示审核操作。
-- ---------------------------------------------------------------------
INSERT IGNORE INTO `demand`
(`id`, `user_id`, `title`, `content`, `category`, `quantity`, `unit`, `expect_price`, `deadline`,
 `status`, `audit_status`, `audit_remark`, `audited_at`, `created_at`) VALUES
('D0000000000000001', 'U0000000000000201', '求购优质稻谷 100 吨，出米率 68% 以上',
 '收购当年产籼稻，水分 14% 以内，出米率 68% 以上，杂质不超过 1%。产地不限，能提供质检报告优先，收购后现款结算，可长期合作。',
 '粮食', 200000.00, '斤', 1.35, '2026-12-10', 0, 1, NULL, '2026-11-21 10:00:00', '2026-11-20 16:20:00'),

('D0000000000000002', 'U0000000000000201', '长期采购大棚番茄，日供 3 吨',
 '社区团购渠道长期要货，要求果形周正、无裂果，八成熟采摘，每天早上六点前送到分拣中心。价格随行就市，稳定供货的可以签季度协议。',
 '蔬菜', 3000.00, '公斤', 3.00, '2026-12-31', 1, 1, NULL, '2026-11-18 09:30:00', '2026-11-17 14:05:00'),

('D0000000000000003', 'U0000000000000002', '采购沙糖桔 20 万斤，果径 55 以上',
 '销地批发市场档口直采，果径 55 毫米以上，糖度 13 度以上，青果、病果挑干净。需要分级装箱，一级果走商超，二级果走批发。',
 '水果', 200000.00, '斤', 2.80, '2026-12-20', 0, 1, NULL, '2026-11-19 11:20:00', '2026-11-19 08:40:00'),

('D0000000000000004', 'U0000000000000101', '收购散养土鸡 2000 只，单只 3 斤以上',
 '做农家乐和礼盒，要求散养 180 天以上，单只 3 斤以上，羽毛光亮、无病残。可分三批交货，每批提前一周通知。',
 '禽畜', 2000.00, '只', 35.00, '2026-12-15', 0, 1, NULL, '2026-11-20 15:10:00', '2026-11-20 10:30:00'),

('D0000000000000005', 'U0000000000000102', '求购草鱼苗 10 万尾，规格 3 厘米以上',
 '稻虾田改造后套养草鱼，要规格整齐、无伤无病的夏花鱼苗，3 厘米以上。需要送到塘口并指导过水，运输距离两小时以内优先。',
 '水产', 100000.00, '尾', 0.35, '2027-03-01', 0, 1, NULL, '2026-11-16 16:40:00', '2026-11-16 09:10:00'),

('D0000000000000006', 'U0000000000000202', '求购烘干玉米 300 吨，水分 14% 以内',
 '饲料厂原料，水分 14% 以内，霉变粒不超过 2%，容重 700 以上。有烘干塔的合作社优先，可预付三成定金。',
 '粮食', 600000.00, '斤', 1.25, '2027-01-15', 0, 1, NULL, '2026-11-22 10:05:00', '2026-11-21 17:30:00'),

('D0000000000000007', 'U261116141104469', '求购西兰花 5000 公斤，规格一致',
 '中央厨房净菜配送用，要求花球紧实、直径 12 到 14 厘米，规格统一，当天采摘当天到货。',
 '蔬菜', 5000.00, '公斤', 4.50, '2026-12-05', 2, 1, NULL, '2026-11-15 14:30:00', '2026-11-14 11:00:00'),

('D0000000000000008', 'U261116214819995', '求购脐橙 3 万斤，用于社区团购',
 '社区团购团长直采，果径 70 到 80 毫米，糖度 12 度以上，要求有产地证明。每周发一次货，破损率控制在 2% 以内。',
 '水果', 30000.00, '斤', 3.20, '2026-12-25', 0, 1, NULL, '2026-11-23 09:20:00', '2026-11-22 19:40:00'),

-- 待审核：给管理后台「需求审核」留一条可操作的数据
('D0000000000000009', 'U0000000000000101', '求购大棚辣椒 2000 斤，红椒青椒均可',
 '本地商超短期补货，红椒青椒都要，单果 80 克以上，无虫眼。价格可谈，这两天就能提货。',
 '蔬菜', 2000.00, '斤', 3.00, '2026-12-02', 0, 0, NULL, NULL, '2026-11-23 18:10:00'),

-- 已驳回：演示驳回原因展示
('D0000000000000010', 'U0000000000000102', '求购鲫鱼 1000 斤',
 '塘口收购，规格半斤以上。',
 '水产', 1000.00, '斤', 8.00, '2026-12-08', 0, 2,
 '需求内容过于简单，请补充规格要求、交货方式和联系方式后重新发布', '2026-11-13 10:40:00', '2026-11-12 15:20:00');

-- ---------------------------------------------------------------------
-- 6.6.2 融资申请（挂中国农业银行，农信信贷代理）
--    audit_status：0待审核/1已通过/2已驳回/3已放款/4已还清
--    覆盖全部五种状态，资金方工作台四张统计卡都能出数字
-- ---------------------------------------------------------------------
INSERT IGNORE INTO `finance_apply`
(`id`, `apply_no`, `user_id`, `lender_id`, `purpose`, `amount`, `approved_amount`,
 `term_months`, `repay_type`, `bank_id`, `audit_status`, `audit_opinion`, `created_at`, `updated_at`) VALUES

-- 待审核 2 条
('FA0000000000000001', 'FIN2611210915001', 'U0000000000000101', NULL,
 '新建两座钢架大棚并采购棚膜、滴灌设备，春季育苗前要建成。', 80000.00, NULL, 12, '等额本息',
 'BK0000000000000001', 0, NULL, '2026-11-21 09:15:00', NULL),

('FA0000000000000002', 'FIN2611221420002', 'U0000000000000102', NULL,
 '改造 30 亩稻虾田，加高田埂、开挖环沟并配套进排水设施。', 50000.00, NULL, 18, '按季付息',
 'BK0000000000000001', 0, NULL, '2026-11-22 14:20:00', NULL),

-- 已通过待放款 2 条
('FA0000000000000003', 'FIN2611181030003', 'U0000000000000001', NULL,
 '秋粮收购旺季周转，用于向周边农户现款收粮，收购结束后两个月内回款。', 120000.00, 100000.00, 6, '到期还本',
 'BK0000000000000001', 1, '经营情况属实，核定授信 10 万元', '2026-11-18 10:30:00', '2026-11-19 09:10:00'),

('FA0000000000000004', 'FIN2611171615004', 'U261116141104469', NULL,
 '柑橘采收后需要预冷和冷藏，租用冷库并添置周转筐、包装线。', 200000.00, 180000.00, 24, '等额本息',
 'BK0000000000000001', 1, '同意授信，按 18 万元执行', '2026-11-17 16:15:00', '2026-11-18 11:00:00'),

-- 已驳回 1 条
('FA0000000000000005', 'FIN2611120930005', 'U0000000000000101', NULL,
 '购买一台二手旋耕机，用于自有 20 亩菜地翻耕，农闲时给周边农户代耕。', 35000.00, NULL, 9, '到期还本',
 'BK0000000000000001', 2, '经营规模与申请金额不匹配，请补充近半年销售流水和代耕收入证明后重新提交',
 '2026-11-12 09:30:00', '2026-11-13 10:20:00'),

-- 已放款 3 条
('FA0000000000000006', 'FIN2610081015006', 'U0000000000000102', 'U261113131500001',
 '稻虾共作基地从 30 亩扩到 60 亩，需要开挖新田块、购置围网和增氧设备。', 150000.00, 140000.00, 24, '等额本息',
 'BK0000000000000001', 3, '同意放款 14 万元，按月等额本息', '2026-10-08 10:15:00', '2026-10-15 14:30:00'),

('FA0000000000000007', 'FIN2609201430007', 'U0000000000000001', 'U261113131500001',
 '购置 15 吨粮食烘干机一台，解决阴雨天稻谷晾晒难题。', 90000.00, 90000.00, 12, '等额本息',
 'BK0000000000000001', 3, '设备采购合同齐全，同意放款', '2026-09-20 14:30:00', '2026-09-28 10:00:00'),

('FA0000000000000008', 'FIN2608150910008', 'U261116141104469', 'U261113131500001',
 '蔬菜大棚冬季保温改造，更换保温被、加装二层膜和补光灯。', 60000.00, 60000.00, 12, '按季付息',
 'BK0000000000000001', 3, '同意放款，按季付息', '2026-08-15 09:10:00', '2026-08-22 16:20:00'),

-- 已还清 1 条
('FA0000000000000009', 'FIN2606101020009', 'U0000000000000101', 'U261113131500001',
 '春季备耕周转，采购种子、化肥和农药。', 40000.00, 40000.00, 6, '到期还本',
 'BK0000000000000001', 4, '已结清，履约情况良好', '2026-06-10 10:20:00', '2026-11-05 09:40:00');

-- ---------------------------------------------------------------------
-- 6.6.3 放款记录
--    资金方工作台的「累计放款」统计的是这张表的金额合计
-- ---------------------------------------------------------------------
INSERT IGNORE INTO `finance_record`
(`id`, `apply_id`, `investor_id`, `amount`, `is_agree`, `lend_time`,
 `repay_amount`, `repay_status`, `created_at`, `remark`) VALUES
('FR0000000000000001', 'FA0000000000000006', 'U261113131500001', 140000.00, '是',
 '2026-10-15 14:30:00', 35000.00, 1, '2026-10-15 14:30:00', '融资放款，已收回第一期本息'),

('FR0000000000000002', 'FA0000000000000007', 'U261113131500001', 90000.00, '是',
 '2026-09-28 10:00:00', 90000.00, 2, '2026-09-28 10:00:00', '融资放款，本息已全部结清'),

('FR0000000000000003', 'FA0000000000000008', 'U261113131500001', 60000.00, '是',
 '2026-08-22 16:20:00', 30000.00, 3, '2026-08-22 16:20:00', '第二期利息逾期 12 天，已电话催收'),

('FR0000000000000004', 'FA0000000000000009', 'U261113131500001', 40000.00, '是',
 '2026-06-12 09:00:00', 40000.00, 2, '2026-06-12 09:00:00', '融资放款，到期一次还清');

-- ---------------------------------------------------------------------
-- 6.6.4 融资材料
--    当前页面还没做材料展示与下载，先把数据备好；文件路径为占位，
--    等上传功能做完可替换为真实地址。
-- ---------------------------------------------------------------------
INSERT IGNORE INTO `finance_material` (`id`, `apply_id`, `material_name`, `file_path`, `created_at`) VALUES
('FM0000000000000001', 'FA0000000000000001', '土地承包经营权证', '/upload/finance/2026/11/fa0001-land-contract.pdf', '2026-11-21 09:18:00'),
('FM0000000000000002', 'FA0000000000000001', '大棚建设预算清单', '/upload/finance/2026/11/fa0001-budget.xlsx',      '2026-11-21 09:19:00'),
('FM0000000000000003', 'FA0000000000000003', '近半年粮食收购流水', '/upload/finance/2026/11/fa0003-cashflow.pdf',    '2026-11-18 10:33:00'),
('FM0000000000000004', 'FA0000000000000003', '仓库租赁合同',       '/upload/finance/2026/11/fa0003-warehouse.pdf',   '2026-11-18 10:34:00'),
('FM0000000000000005', 'FA0000000000000006', '稻虾共作基地流转合同', '/upload/finance/2026/10/fa0006-lease.pdf',     '2026-10-08 10:20:00'),
('FM0000000000000006', 'FA0000000000000006', '增氧设备报价单',       '/upload/finance/2026/10/fa0006-quotation.pdf', '2026-10-08 10:22:00'),
('FM0000000000000007', 'FA0000000000000009', '春季农资采购清单',     '/upload/finance/2026/06/fa0009-purchase.pdf',  '2026-06-10 10:25:00');

-- ---------------------------------------------------------------------
-- 6.6.5 专家预约
--    status：0待确认/1已确认/2已完成/3已取消
--    预约模块（appoint）后端与前端目前仍是空文件，数据先备好。
-- ---------------------------------------------------------------------
INSERT IGNORE INTO `appoint`
(`id`, `expert_id`, `user_id`, `appoint_time`, `created_at`, `end_time`, `duration`, `topic`, `status`, `remark`) VALUES
('AP0000000000000001', 'U0000000000000301', 'U0000000000000101',
 '2026-11-25 09:00:00', '2026-11-20 15:30:00', NULL, 30,
 '水稻育秧期烂秧怎么处理', 1, '专家已确认，电话沟通'),

('AP0000000000000002', 'U0000000000000302', 'U0000000000000102',
 '2026-11-24 14:00:00', '2026-11-22 10:10:00', NULL, 45,
 '稻虾田冬季水质管理', 0, '想请教水位和肥水的问题'),

('AP0000000000000003', 'U0000000000000301', 'U0000000000000001',
 '2026-11-19 10:00:00', '2026-11-18 09:20:00', '2026-11-19 10:32:00', 30,
 '小麦越冬前病虫害防治', 2, '建议清沟排水，压低越冬虫源'),

('AP0000000000000004', 'U0000000000000303', 'U261116141104469',
 '2026-11-15 15:00:00', '2026-11-14 17:40:00', NULL, 60,
 '设施农业补贴申报流程', 3, '农户临时有事，已取消'),

('AP0000000000000005', 'U0000000000000003', 'U0000000000000002',
 '2026-11-26 16:00:00', '2026-11-21 11:00:00', NULL, 30,
 '智慧大棚传感器选型', 1, '专家已确认，线上会议');

-- ---------------------------------------------------------------------
-- 6.6.6 执行结果核对（仅输出统计，不写数据）
-- ---------------------------------------------------------------------
SELECT '银行' AS 表名, COUNT(*) AS 行数 FROM `bank`
UNION ALL SELECT '银行代理', COUNT(*) FROM `bank_agency`
UNION ALL SELECT '需求', COUNT(*) FROM `demand`
UNION ALL SELECT '融资申请', COUNT(*) FROM `finance_apply`
UNION ALL SELECT '放款记录', COUNT(*) FROM `finance_record`
UNION ALL SELECT '融资材料', COUNT(*) FROM `finance_material`
UNION ALL SELECT '专家预约', COUNT(*) FROM `appoint`;


-- ---------------------------------------------------------------------
-- 6.7 平台公告
-- ---------------------------------------------------------------------
INSERT IGNORE INTO `announcement` (id, title, content, is_top, status, publisher_id, created_at, updated_at) VALUES
('AN0000000000000001', '平台试运行公告',
 '融销通平台进入试运行阶段：农户可发布货源、申请融资，采购方可发布需求。使用中如遇问题，请通过消息中心联系平台管理员。',
 1, 1, 'U0000000000000004', '2026-11-20 09:00:00', NULL),
('AN0000000000000002', '融资申请与放款说明',
 '申请融资请如实填写金额、期限与用途。资金方审核通过后安排放款，款项直接进入申请人钱包余额，可在「钱包 - 账单」查看流水。',
 0, 1, 'U0000000000000004', '2026-11-22 10:30:00', NULL),
('AN0000000000000003', '农产品质量与发货提醒',
 '发布货源请如实填写规格与库存；买家付款后请及时发货，确认收货后货款自动进入卖家钱包。如遇纠纷可在消息中心协商。',
 0, 1, 'U0000000000000004', '2026-11-25 15:00:00', NULL);

-- ---------------------------------------------------------------------
-- 6.8 个人主页评价（target_type = 'USER'，直接挂在被评价人的主页上）
-- 与商品评价区分开：主页评分的口径只统计这一批，避免同一笔交易被算两次
-- ---------------------------------------------------------------------
INSERT IGNORE INTO `comment` (id, user_id, target_type, target_id, content, score, parent_id, status, created_at) VALUES
('M261120100000001', 'U0000000000000101', 'USER', 'U0000000000000301',
 '稻瘟病那篇写得很实用，按您说的时间打的药，控制住了。', 5, NULL, 1, '2026-11-20 10:12:00'),
('M261121100000002', 'U0000000000000102', 'USER', 'U0000000000000301',
 '约的 60 分钟，讲了 40 分钟就结束了，有些问题没问完。', 3, NULL, 1, '2026-11-21 16:40:00'),
('M261122100000003', 'U0000000000000001', 'USER', 'U0000000000000301',
 '连阴雨之后怎么防，讲得很清楚，照着做没再烂根。', 5, NULL, 1, '2026-11-22 09:05:00'),
('M261123100000004', 'U0000000000000101', 'USER', 'U0000000000000002',
 '采购量稳定，结款也及时，合作两年了。', 5, NULL, 1, '2026-11-23 14:20:00'),
('M261124100000005', 'U0000000000000102', 'USER', 'U0000000000000002',
 '验收的时候没怎么压价，比较省心。', 5, NULL, 1, '2026-11-24 11:30:00'),
('M261125100000006', 'U261116141104469', 'USER', 'U0000000000000002',
 '第一次合作，下单前问得比较细，量也压得低。', 4, NULL, 1, '2026-11-25 15:10:00'),
('M261126100000007', 'U0000000000000101', 'USER', 'U261113131500001',
 '放款比说好的晚了两天，其他都还好。', 4, NULL, 1, '2026-11-26 09:40:00'),
('M261127100000008', 'U0000000000000102', 'USER', 'U261113131500001',
 '额度批了 8 万，但要求追加担保人，找了半个月才凑齐。', 3, NULL, 1, '2026-11-27 17:05:00'),
('M261128100000009', 'U261116141104469', 'USER', 'U261113131500001',
 '上门看了果园，材料一次说清，没来回跑。', 5, NULL, 1, '2026-11-28 10:00:00');

-- 管理员操作日志：管理员主页「最近管理动作」
INSERT IGNORE INTO `admin_log` (id, admin_id, action, target_type, target_id, target_name, reason, created_at) VALUES
('AL26120100000001', 'U0000000000000004', '商品通过', 'product', 'P0000000000000101', '赣南脐橙', NULL, '2026-12-01 09:20:00'),
('AL26120100000002', 'U0000000000000004', '需求驳回', 'demand', 'D0000000000000001', '大量收购早稻', '数量与单位不匹配，请重新填写', '2026-12-01 11:05:00'),
('AL26120100000003', 'U0000000000000004', '删除评价', 'comment', 'M261116230731233', '666', '与业务无关的灌水内容', '2026-12-02 09:15:00'),
('AL26120100000004', 'U0000000000000004', '商品驳回', 'product', 'P0000000000000105', '散养土鸡蛋', '缺少质检证明', '2026-12-02 14:30:00');
