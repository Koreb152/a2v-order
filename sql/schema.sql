-- ============================================
-- A2V 订单统筹工作台 数据库初始化脚本
-- 目标：MySQL 8.0+
-- ============================================

CREATE DATABASE IF NOT EXISTS a2v_workspace
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE a2v_workspace;

-- -------------------------------------------
-- 用户表
-- -------------------------------------------
CREATE TABLE `user` (
                        `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
                        `username`    VARCHAR(50)  NOT NULL UNIQUE,
                        `password`    VARCHAR(255) NOT NULL COMMENT 'BCrypt 加密',
                        `real_name`   VARCHAR(50)  NOT NULL COMMENT '真实姓名',
                        `role`        VARCHAR(20)  NOT NULL DEFAULT 'EDITOR' COMMENT 'ADMIN=管理员 / EDITOR=编辑 / VIEWER=只读',
                        `enabled`     TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '1=启用 / 0=禁用',
                        `created_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='用户表';

-- -------------------------------------------
-- 里程碑参数配置表（全局，8 条记录）
-- -------------------------------------------
CREATE TABLE `milestone_config` (
                                    `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
                                    `idx`         TINYINT      NOT NULL UNIQUE COMMENT '里程碑索引 0~8',
                                    `name`        VARCHAR(50)  NOT NULL COMMENT '节点名称',
                                    `offset_days` SMALLINT     DEFAULT NULL COMMENT '相对下单日的偏移天数，0 可 null',
                                    `cpa_en`      VARCHAR(200) DEFAULT NULL COMMENT '客人 CPA 官方英文名',
                                    `updated_at`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='里程碑参数配置——8 个关键节点偏移';

-- 默认数据
INSERT INTO `milestone_config` (idx, name, offset_days, cpa_en) VALUES
                                                                    (0, '未开始', NULL, NULL),
                                                                    (1, '下单 (PO 确认)', 0, 'A2V to Confirm PO with Supplier'),
                                                                    (2, '回签 PO / Buying Spec', 2, 'Supplier to Return Signed PO & Buying Spec'),
                                                                    (3, '产前样批准', 49, 'PP Sample Approval'),
                                                                    (4, 'ATP', 51, 'Approval to Production'),
                                                                    (5, '产中样批准', 105, 'Production Sample Approval'),
                                                                    (6, '尾期验货 FRI', 108, 'Final Random Inspection'),
                                                                    (7, 'ATS', 111, 'Approval To Ship'),
                                                                    (8, '出货 Handover', 113, 'Handover');

-- -------------------------------------------
-- 订单主表
-- -------------------------------------------
CREATE TABLE `order_info` (
                              `id`            VARCHAR(32)  NOT NULL PRIMARY KEY COMMENT '主键 UUID（短格式）',
                              `contract`      VARCHAR(50)  NOT NULL COMMENT '我方合同号',
                              `po`            VARCHAR(50)  DEFAULT NULL COMMENT 'A2V PO / 订单号',
                              `category`      VARCHAR(20)  NOT NULL COMMENT '品类：PARTY=派对 / CARD=贺卡 / BAG=纸袋',
                              `region`        VARCHAR(10)  NOT NULL COMMENT '地区：US=美国 / EU=欧洲',
                              `product`       VARCHAR(200) DEFAULT NULL COMMENT '产品名称',
                              `qty`           INT          DEFAULT NULL COMMENT '数量',
                              `factory`       VARCHAR(100) DEFAULT NULL COMMENT '工厂',
                              `rep`           VARCHAR(50)  DEFAULT NULL COMMENT '业务员',
                              `pm`            VARCHAR(50)  DEFAULT NULL COMMENT '客户 PM / 对接',
                              `cpa_ver`       VARCHAR(50)  DEFAULT NULL COMMENT 'CPA 版本 / 日期',
                              `order_date`    DATE         NOT NULL COMMENT '下单日（CPA 起点）',
                              `current_milestone` TINYINT  NOT NULL DEFAULT 0 COMMENT '当前进展 0~8',
                              `ship_date`     DATE         DEFAULT NULL COMMENT '船期 / ETD',
                              `container_no`  VARCHAR(100) DEFAULT NULL COMMENT '柜号',
                              `forwarder`     VARCHAR(100) DEFAULT NULL COMMENT '货代',
                              `remark`        TEXT         DEFAULT NULL COMMENT '备注',
                              `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                              `created_by`    VARCHAR(50)  DEFAULT NULL COMMENT '创建人',
                              `updated_by`    VARCHAR(50)  DEFAULT NULL COMMENT '最后修改人',
                              INDEX `idx_category` (`category`),
                              INDEX `idx_region` (`region`),
                              INDEX `idx_rep` (`rep`),
                              INDEX `idx_current_milestone` (`current_milestone`),
                              INDEX `idx_order_date` (`order_date`),
                              INDEX `idx_updated_at` (`updated_at`)
) ENGINE=InnoDB COMMENT='订单主表';

-- -------------------------------------------
-- 跟单明细表（1 订单 = 29 条明细）
-- -------------------------------------------
CREATE TABLE `checklist_item` (
                                  `id`          BIGINT AUTO_INCREMENT PRIMARY KEY,
                                  `order_id`    VARCHAR(32) NOT NULL COMMENT '关联订单',
                                  `item_no`     TINYINT     NOT NULL COMMENT '明细序号 1~29',
                                  `status`      VARCHAR(20) NOT NULL DEFAULT 'NOT_STARTED'
                                      COMMENT 'NOT_STARTED / IN_PROGRESS / COMPLETED / DELAYED / NOT_APPLICABLE',
                                  `actual_date` DATE        DEFAULT NULL COMMENT '实际完成日期',
                                  `remark`      TEXT        DEFAULT NULL COMMENT '备注',
                                  `updated_at`  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                  UNIQUE KEY `uk_order_item` (`order_id`, `item_no`),
                                  INDEX `idx_order_id` (`order_id`),
                                  CONSTRAINT `fk_checklist_order`
                                      FOREIGN KEY (`order_id`) REFERENCES `order_info` (`id`)
                                          ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='跟单明细——每个订单 29 项';

-- -------------------------------------------
-- 清单模板表（静态数据入库，便于维护）
-- -------------------------------------------
CREATE TABLE `checklist_template` (
                                      `item_no`       TINYINT      NOT NULL PRIMARY KEY COMMENT '序号 1~29',
                                      `stage`         VARCHAR(50)  NOT NULL COMMENT '阶段名',
                                      `stage_order`   TINYINT      NOT NULL COMMENT '阶段排序',
                                      `stage_color`   VARCHAR(10)  NOT NULL COMMENT '阶段色值',
                                      `milestone`     VARCHAR(100) NOT NULL COMMENT '里程碑/事项',
                                      `cpa_en`        VARCHAR(300) DEFAULT NULL COMMENT 'CPA 官方英文节点名',
                                      `owner`         VARCHAR(100) DEFAULT NULL COMMENT '责任人',
                                      `offset_days`   SMALLINT     DEFAULT NULL COMMENT '偏移天数（可空=内部动作）',
                                      `key_milestone` TINYINT      DEFAULT NULL COMMENT '关联关键节点索引 1~8（可空）',
                                      `us_only`       TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '美国专属',
                                      `redline`       VARCHAR(200) DEFAULT NULL COMMENT '红线说明'
) ENGINE=InnoDB COMMENT='清单模板（29 项静态数据）';
