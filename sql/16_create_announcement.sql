-- ---------------------------------------------------------------------
-- 5.x 平台公告表 announcement
-- 管理员在「管理后台」发布，普通用户在「公告」页与主页「平台公告」模块查看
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

