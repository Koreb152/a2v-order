-- ============================================
-- A2V 订单统筹工作台 数据库初始化脚本
-- 目标：MySQL 8.0+
-- ============================================

CREATE DATABASE IF NOT EXISTS a2v_workspace
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE a2v_workspace;

-- 按 FK 依赖顺序清理旧表（先子表后父表）
DROP TABLE IF EXISTS `checklist_item`;
DROP TABLE IF EXISTS `order_info`;
DROP TABLE IF EXISTS `cpa_milestone`;
DROP TABLE IF EXISTS `cpa_version`;
DROP TABLE IF EXISTS `checklist_template`;
DROP TABLE IF EXISTS `user`;

-- -------------------------------------------
-- 用户表
-- -------------------------------------------
CREATE TABLE `user`
(
    `id`         BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username`   VARCHAR(50)  NOT NULL UNIQUE,
    `password`   VARCHAR(255) NOT NULL COMMENT 'BCrypt 加密',
    `real_name`  VARCHAR(50)  NOT NULL COMMENT '真实姓名',
    `role`       VARCHAR(20)  NOT NULL DEFAULT 'EDITOR' COMMENT 'ADMIN=管理员 / EDITOR=编辑 / VIEWER=只读',
    `enabled`    TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '1=启用 / 0=禁用',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE = InnoDB COMMENT ='用户表';

-- -------------------------------------------
-- CPA 版本主表
-- -------------------------------------------
CREATE TABLE `cpa_version`
(
    `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
    `name`        VARCHAR(50) NOT NULL COMMENT '版本名称，如 2026-Q3 Standard',
    `description` VARCHAR(200)         DEFAULT NULL COMMENT '版本描述',
    `is_default`  TINYINT(1)  NOT NULL DEFAULT 0 COMMENT '1=默认版本',
    `created_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE = InnoDB COMMENT ='CPA 版本——每个版本独立管理 8 个里程碑';

-- -------------------------------------------
-- CPA 版本里程碑表（每个版本 8 条，idx 1~8）
-- -------------------------------------------
CREATE TABLE `cpa_milestone`
(
    `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
    `version_id`  BIGINT      NOT NULL COMMENT '关联 cpa_version.id',
    `idx`         TINYINT     NOT NULL COMMENT '里程碑索引 1~8',
    `name`        VARCHAR(50) NOT NULL COMMENT '节点名称',
    `offset_days` SMALLINT             DEFAULT NULL COMMENT '相对下单日的偏移天数',
    `cpa_en`      VARCHAR(200)         DEFAULT NULL COMMENT 'CPA 官方英文名',
    `updated_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_version_idx` (`version_id`, `idx`),
    CONSTRAINT `fk_milestone_version`
        FOREIGN KEY (`version_id`) REFERENCES `cpa_version` (`id`)
            ON DELETE CASCADE
) ENGINE = InnoDB COMMENT ='CPA 版本里程碑——每个版本 8 个关键节点（idx 1~8）';

-- -------------------------------------------
-- 订单主表
-- -------------------------------------------
CREATE TABLE `order_info`
(
    `id`                VARCHAR(32) NOT NULL PRIMARY KEY COMMENT '主键 UUID（短格式）',
    `contract`          VARCHAR(50) NOT NULL COMMENT '我方合同号',
    `po`                VARCHAR(50)          DEFAULT NULL COMMENT 'A2V PO / 订单号',
    `category`          VARCHAR(20) NOT NULL COMMENT '品类：PARTY=派对 / CARD=贺卡 / BAG=纸袋',
    `region`            VARCHAR(10) NOT NULL COMMENT '地区：US=美国 / EU=欧洲',
    `product`           VARCHAR(200)         DEFAULT NULL COMMENT '产品名称',
    `qty`               INT                  DEFAULT NULL COMMENT '数量',
    `factory`           VARCHAR(100)         DEFAULT NULL COMMENT '工厂',
    `rep`               VARCHAR(50)          DEFAULT NULL COMMENT '业务员',
    `pm`                VARCHAR(50)          DEFAULT NULL COMMENT '客户 PM / 对接',
    `cpa_version_id`    BIGINT               DEFAULT NULL COMMENT '关联 cpa_version.id',
    `order_date`        DATE        NOT NULL COMMENT '下单日（CPA 起点）',
    `current_milestone` TINYINT     NOT NULL DEFAULT 0 COMMENT '当前进展 0~8',
    `ship_date`         DATE                 DEFAULT NULL COMMENT '船期 / ETD',
    `container_no`      VARCHAR(100)         DEFAULT NULL COMMENT '柜号',
    `forwarder`         VARCHAR(100)         DEFAULT NULL COMMENT '货代',
    `remark`            TEXT                 DEFAULT NULL COMMENT '备注',
    `created_at`        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`        DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `created_by`        VARCHAR(50)          DEFAULT NULL COMMENT '创建人',
    `updated_by`        VARCHAR(50)          DEFAULT NULL COMMENT '最后修改人',
    INDEX `idx_category` (`category`),
    INDEX `idx_region` (`region`),
    INDEX `idx_rep` (`rep`),
    INDEX `idx_current_milestone` (`current_milestone`),
    INDEX `idx_order_date` (`order_date`),
    INDEX `idx_updated_at` (`updated_at`),
    INDEX `idx_cpa_version_id` (`cpa_version_id`),
    CONSTRAINT `fk_order_cpa_version`
        FOREIGN KEY (`cpa_version_id`) REFERENCES `cpa_version` (`id`)
            ON DELETE SET NULL
) ENGINE = InnoDB COMMENT ='订单主表';

-- -------------------------------------------
-- 跟单明细表（1 订单 = 29 条明细）
-- -------------------------------------------
CREATE TABLE `checklist_item`
(
    `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
    `order_id`    VARCHAR(32) NOT NULL COMMENT '关联订单',
    `item_no`     TINYINT     NOT NULL COMMENT '明细序号 1~29',
    `status`      VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED'
        COMMENT 'NOT_STARTED / IN_PROGRESS / COMPLETED / DELAYED / NOT_APPLICABLE',
    `actual_date` DATE                 DEFAULT NULL COMMENT '实际完成日期',
    `plan_date`   DATE                 DEFAULT NULL COMMENT '计划日期 = orderDate + template.offsetDays',
    `remark`      TEXT                 DEFAULT NULL COMMENT '备注',
    `updated_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY `uk_order_item` (`order_id`, `item_no`),
    INDEX `idx_order_id` (`order_id`),
    CONSTRAINT `fk_checklist_order`
        FOREIGN KEY (`order_id`) REFERENCES `order_info` (`id`)
            ON DELETE CASCADE
) ENGINE = InnoDB COMMENT ='跟单明细——每个订单 29 项';

-- -------------------------------------------
-- 清单模板表（静态数据入库，便于维护）
-- -------------------------------------------
CREATE TABLE `checklist_template`
(
    `item_no`       TINYINT      NOT NULL PRIMARY KEY COMMENT '序号 1~29',
    `stage`         VARCHAR(50)  NOT NULL COMMENT '阶段名',
    `stage_order`   TINYINT      NOT NULL COMMENT '阶段排序',
    `stage_color`   VARCHAR(10)  NOT NULL COMMENT '阶段色值',
    `milestone`     VARCHAR(100) NOT NULL COMMENT '里程碑/事项',
    `cpa_en`        VARCHAR(300)          DEFAULT NULL COMMENT 'CPA 官方英文节点名',
    `owner`         VARCHAR(100)          DEFAULT NULL COMMENT '责任人',
    `offset_days`   SMALLINT              DEFAULT NULL COMMENT '偏移天数（可空=内部动作）',
    `key_milestone` TINYINT               DEFAULT NULL COMMENT '关联关键节点索引 1~8（可空）',
    `us_only`       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '美国专属',
    `redline`       VARCHAR(200)          DEFAULT NULL COMMENT '红线说明'
) ENGINE = InnoDB COMMENT ='清单模板（29 项静态数据）';
