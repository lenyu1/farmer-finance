-- =====================================================================
-- 融销通（农产品融销一体平台）数据库初始化脚本
-- 环境：MySQL 8.0    库名：rxt_db    字符集：utf8mb4 / utf8mb4_0900_ai_ci
--
-- 本文件包含：
--   1) 创建 rxt_db 库与 20 张表（建表语句、索引、外键、字段注释）；
--   2) 写入 4 家银行字典和 5 个角色测试账号（统一密码 123456），
--      其余业务表为空，业务数据需在系统中操作生成。
--
-- 使用方式（一次性执行）：
--   mysql -uroot -p --default-character-set=utf8mb4 < sql/rxt_db.sql
--
-- 说明：
--   1) 必须带 --default-character-set=utf8mb4，否则中文注释会乱码；
--   2) 每次执行都会先清空业务表，再重置基础测试数据，请勿在有业务数据时随意执行；
--   3) 如本机已有旧的 rxt_db 且想完全重来，先执行 DROP DATABASE IF EXISTS rxt_db; 再运行本脚本。
-- =====================================================================



-- 强制会话编码为 utf8mb4：即使客户端未带 --default-character-set 参数，
-- 也能保证中文注释按 UTF-8 写入，不会出现「绠＄悊鍛樻搷浣滄棩蹇」这类乱码。
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS rxt_db
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE rxt_db;


-- =====================================================================
-- 表结构（20 张表，含索引、外键与字段注释）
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
CREATE TABLE IF NOT EXISTS `knowledge` (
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
  KEY `idx_knowledge_user_id` (`user_id`),
  KEY `idx_knowledge_status_created_at` (`status`, `created_at`),
  CONSTRAINT `fk_knowledge_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='农业知识表';

-- ---------------------------------------------------------------------
-- 5.6 钱包表
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `wallet` (
  `id`            VARCHAR(20)   NOT NULL COMMENT '钱包ID',
  `user_id`       VARCHAR(20)   NOT NULL COMMENT '用户ID，一人一钱包',
  `balance`       DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '可用余额',
  `frozen_amount` DECIMAL(12,2) NOT NULL DEFAULT 0.00 COMMENT '冻结金额',
  `pay_password`  VARCHAR(100)  DEFAULT NULL COMMENT '支付密码，为空时沿用登录密码',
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
  `type`        TINYINT      NOT NULL DEFAULT 0 COMMENT '0系统通知/1咨询提问/2答复回复/3平台公告/4预约发起通知/5预约时间到通知',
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
  `due_date`        DATE          DEFAULT NULL COMMENT '应还日期，放款时按 放款日+融资期限 计算',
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
  KEY `idx_finance_apply_due_date` (`due_date`),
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
  `settled_at`   DATETIME      DEFAULT NULL COMMENT '结清时间，剩余应还为 0 时写入，为空表示未结清',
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


-- ---------------------------------------------------------------------
-- 5.19 融资还款明细表
-- 一次还款写入一条，支持部分还款；repay_kind 区分提前/按期/逾期
-- 汇总口径：SUM(amount) 应等于 finance_record.repay_amount
-- ---------------------------------------------------------------------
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


-- =====================================================================
-- 附：老库升级（幂等，可重复执行）
--   本文件用 CREATE TABLE IF NOT EXISTS 建表，已存在的表不会被补列。
--   若库建于本期之前（缺还款日 / 结清时间），执行到此处会补齐这两列；
--   全新库执行时下列语句自动跳过，不产生任何改动。
-- =====================================================================

SET @has_due_date := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'finance_apply'
      AND COLUMN_NAME = 'due_date'
);
SET @ddl := IF(@has_due_date = 0,
    'ALTER TABLE `finance_apply`
       ADD COLUMN `due_date` DATE DEFAULT NULL
       COMMENT ''应还日期，放款时按 放款日+融资期限 计算''
       AFTER `term_months`,
       ADD KEY `idx_finance_apply_due_date` (`due_date`)',
    'DO 0');
PREPARE s1 FROM @ddl;
EXECUTE s1;
DEALLOCATE PREPARE s1;

SET @has_settled := (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'finance_record'
      AND COLUMN_NAME = 'settled_at'
);
SET @ddl2 := IF(@has_settled = 0,
    'ALTER TABLE `finance_record`
       ADD COLUMN `settled_at` DATETIME DEFAULT NULL
       COMMENT ''结清时间，剩余应还为 0 时写入，为空表示未结清''
       AFTER `repay_status`',
    'DO 0');
PREPARE s2 FROM @ddl2;
EXECUTE s2;
DEALLOCATE PREPARE s2;

-- =====================================================================
-- 表结构结束：下面是基础测试数据
-- =====================================================================


-- =====================================================================
-- 基础测试数据（4 家银行 + 5 个测试账号）
--   本段在表结构之后执行；每次执行都会先清空业务表，再写入基础数据。
--   订单、账单、消息、评论、融资申请、采购需求、专家预约、购物车等业务数据
--   不预置，由使用者在系统中操作生成。
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;

-- ---------------------------------------------------------------------
-- 一、清空业务数据（保留银行字典，其余全部重置）
--     删除顺序按外键依赖由子表到父表，user 表放在最后
-- ---------------------------------------------------------------------
DELETE FROM `admin_log`;
DELETE FROM `announcement`;
DELETE FROM `comment`;
DELETE FROM `appoint`;
DELETE FROM `demand`;
DELETE FROM `message`;
DELETE FROM `cart`;
DELETE FROM `bill`;
DELETE FROM `wallet`;
DELETE FROM `product_image`;
DELETE FROM `product`;
DELETE FROM `finance_material`;
DELETE FROM `finance_repay`;
DELETE FROM `finance_record`;
DELETE FROM `finance_apply`;
DELETE FROM `bank_agency`;
DELETE FROM `knowledge`;
DELETE FROM `user`;

-- ---------------------------------------------------------------------
-- 二、银行字典（4 家，融资放款时的放款银行来源）
-- ---------------------------------------------------------------------
UPDATE `bank` SET bank_name='中国农业银行' WHERE id='BK0000000000000001';
DELETE FROM `bank` WHERE id NOT IN ('BK0000000000000001','BK0000000000000002','BK0000000000000003','BK0000000000000004');
INSERT IGNORE INTO `bank` (id, bank_name, created_at) VALUES ('BK0000000000000001','中国农业银行','2026-10-01 09:00:00'),('BK0000000000000002','农村商业银行','2026-10-01 09:00:00'),('BK0000000000000003','邮政储蓄银行','2026-10-01 09:00:00'),('BK0000000000000004','建设银行','2026-10-01 09:00:00');

-- ---------------------------------------------------------------------
-- 三、平台账号（5 个，五类身份各一，登录密码统一为 123456）
--     手机号即登录账号，按身份对应如下：
--       11111111111  农户      陈丰收
--       22222222222  投资方    王海涛
--       33333333333  资金方    赵国强
--       13800000401  农业专家  王技术
--       44444444444  平台管理员 张立群
-- ---------------------------------------------------------------------
INSERT INTO `user` (id, phone, password, name, intro, location, role, status, created_at, updated_at) VALUES
('U0000000000000101','11111111111','123456','陈丰收','寿光蔬菜种植大户，自建 6 个冬暖式大棚，主营黄瓜、西红柿、茄子、南瓜与人参果，兼养林下土鸡，产地直发、当日采摘。','山东省潍坊市寿光市','FARMER',1,'2026-09-08 09:12:00','2026-09-08 09:12:00'),
('U0000000000000201','22222222222','123456','王海涛','鲜达供应链采购经理，负责华东区域生鲜直采，长期寻源蔬菜、水果基地，账期稳定。','上海市浦东新区','INVESTOR',1,'2026-09-10 14:26:00','2026-09-10 14:26:00'),
('U0000000000000301','33333333333','123456','赵国强','农村商业银行信贷部客户经理，负责涉农经营贷审核与放款，专注蔬菜、粮食种植户。','山东省济南市','FUNDER',1,'2026-09-12 10:05:00','2026-09-12 10:05:00'),
('U0000000000000401','13800000401','123456','王技术','设施蔬菜栽培专家，20 年一线经验，擅长日光温室环境调控与茬口安排。','山东省寿光市','EXPERT',1,'2026-09-05 08:30:00','2026-09-05 08:30:00'),
('U0000000000000901','44444444444','123456','张立群','平台运营管理员，负责货源与需求审核、用户管理及公告发布。','北京市海淀区','ADMIN',1,'2026-08-20 08:00:00','2026-08-20 08:00:00');

SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- 数据统计：bank 4 行、user 5 行，其余业务表为空
-- 后续业务数据（货源、订单、融资、消息等）请在系统中操作生成
-- ---------------------------------------------------------------------
