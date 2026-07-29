-- ============================================
-- A2V 订单统筹工作台 初始数据
-- ============================================

USE a2v_workspace;

-- -------------------------------------------
-- 默认 CPA 版本（从原 milestone_config 迁移）
-- -------------------------------------------
REPLACE INTO `cpa_version` (`id`, `name`, `description`, `is_default`) VALUES
(1, 'Default CPA', '系统默认 CPA 版本（从原全局里程碑迁移）', 1);

DELETE FROM `cpa_milestone` WHERE `version_id` = 1;
INSERT INTO `cpa_milestone` (`version_id`, `idx`, `name`, `offset_days`, `cpa_en`) VALUES
(1, 1, '下单 (PO 确认)', 0, 'A2V to Confirm PO with Supplier'),
(1, 2, '回签 PO / Buying Spec', 2, 'Supplier to Return Signed PO & Buying Spec'),
(1, 3, '产前样批准', 49, 'PP Sample Approval'),
(1, 4, 'ATP', 51, 'Approval to Production'),
(1, 5, '产中样批准', 105, 'Production Sample Approval'),
(1, 6, '尾期验货 FRI', 108, 'Final Random Inspection'),
(1, 7, 'ATS', 111, 'Approval To Ship'),
(1, 8, '出货 Handover', 113, 'Handover');

-- -------------------------------------------
-- 订单主表（5 条初始化数据）
-- -------------------------------------------
DELETE FROM checklist_item;
DELETE FROM order_info;

INSERT INTO order_info (id, contract, po, category, region, product, qty, factory, rep, cpa_version_id, order_date, current_milestone, ship_date, container_no, forwarder, remark) VALUES
('a1000001', 'BB26AC01001', 'A2V-2601', 'PARTY',  'US', '派对用品', 1200, '嘉兴华丽', '小李', 1, '2026-07-07', 7, NULL, NULL, NULL, NULL),
('a1000002', 'BB26AC01002', 'A2V-2602', 'BAG',    'EU', '纸袋',      800, '义乌卡艺', '小王', 1, '2026-04-20', 5, NULL, NULL, NULL, NULL),
('a1000003', 'BB26AC01003', 'A2V-2603', 'PARTY',  'US', '派对用品', 1500, '嘉兴华丽', '小李', 1, '2026-03-01', 3, '2026-06-20', 'MSKU7654321', 'Maersk 马士基', NULL),
('a1000004', 'BB26AC01004', 'A2V-2604', 'CARD',   'EU', '贺卡',      600, '温州纸品', '小陈', 1, '2026-06-01', 4, NULL, NULL, NULL, NULL),
('a1000005', 'sqsq',       NULL,       'PARTY',  'US', '派对用品',    0, NULL,       NULL,  1, '2026-07-12', 1, NULL, NULL, NULL, NULL);

-- -------------------------------------------
-- 跟单明细（每个订单 29 条，从模板批量生成，含 plan_date）
-- -------------------------------------------
INSERT INTO checklist_item (order_id, item_no, status, actual_date, plan_date, remark)
SELECT o.id, t.item_no, 'NOT_STARTED', NULL,
       DATE_ADD(o.order_date, INTERVAL t.offset_days DAY),
       NULL
FROM order_info o
CROSS JOIN checklist_template t;

-- -------------------------------------------
-- 清单模板（29 项静态数据）
-- -------------------------------------------
REPLACE INTO checklist_template (item_no, stage, stage_order, stage_color, milestone, cpa_en, owner, offset_days, key_milestone, us_only, redline) VALUES
(1,  '报价与中标', 1, '#5B9BD5', '整理翻译 Quote Sheet/Spec，厘清需求', NULL, '外销', NULL, NULL, 0, NULL),
(2,  '报价与中标', 1, '#5B9BD5', '工厂报价审核（价格 / 覆盖 / 利润过 Gigi）', NULL, '外销/采购/Gigi', NULL, NULL, 0, NULL),
(3,  '报价与中标', 1, '#5B9BD5', '报价发客人并跟进（会议样如需已安排）', NULL, '外销', NULL, NULL, 0, NULL),
(4,  '报价与中标', 1, '#5B9BD5', '填写 POD（尺寸变更同步更新）', NULL, '外销', NULL, NULL, 0, NULL),
(5,  '报价与中标', 1, '#5B9BD5', 'A2V 与工厂确认 PO', 'A2V to Confirm PO with Supplier', '客人/外销', 0, 1, 0, NULL),
(6,  '报价与中标', 1, '#5B9BD5', '回签 PO 与 Buying Spec', 'Supplier to Return Signed PO and Buying Spec', '外销/工厂/Gigi', 2, 2, 0, NULL),
(7,  '报价与中标', 1, '#5B9BD5', 'CPA 交期与工厂确认', NULL, '外销/工厂', NULL, NULL, 0, NULL),
(8,  '建档·设计·合规', 2, '#7B8FC4', '产前样设计稿发工厂（48h 制版稿回设计师）', 'PP Artwork: Artwork Sent to Supplier', '外销/工厂/Designer', 14, NULL, 0, NULL),
(9,  '建档·设计·合规', 2, '#7B8FC4', '填写 BOM/DOT，明确三阶段测试（欧/美）', NULL, '外销/Compliance', NULL, NULL, 0, NULL),
(10, '产前样(PP)→ATP', 3, '#9B7EBD', '安排打产前样 + 产前测试样', 'Prepare PP Samples and PP Testing Samples', '外销/跟单/工厂', 15, NULL, 0, NULL),
(11, '产前样(PP)→ATP', 3, '#9B7EBD', '工厂寄产前样给 A2V', 'Supplier to Ship PP Samples to A2V', '工厂/跟单', 31, NULL, 0, NULL),
(12, '产前样(PP)→ATP', 3, '#9B7EBD', '产前样送检（欧/美对象不同）', 'PP Sample Sent for Testing', '外销/跟单', 31, NULL, 1, NULL),
(13, '产前样(PP)→ATP', 3, '#9B7EBD', '产前样自检后寄客人', NULL, '外销/跟单', NULL, NULL, 0, NULL),
(14, '产前样(PP)→ATP', 3, '#9B7EBD', '产前样预计到 A2V', 'PP Sample Expected Date at A2V', '客人', 37, NULL, 0, NULL),
(15, '产前样(PP)→ATP', 3, '#9B7EBD', '整理 PM comment、工厂改进反馈', NULL, '外销/跟单/工厂', NULL, NULL, 0, NULL),
(16, '产前样(PP)→ATP', 3, '#9B7EBD', '产前样批准', 'PP Sample Approval', '客人', 49, 3, 0, NULL),
(17, '产前样(PP)→ATP', 3, '#9B7EBD', '最终外箱尺寸与重量截止', 'Deadline for Final Carton Dimensions & Weight', '外销/工厂', 77, NULL, 0, NULL),
(18, '产前样(PP)→ATP', 3, '#9B7EBD', '大货设计稿发工厂', 'Final Artwork: Sent to Supplier', '外销/跟单/Designer', 49, NULL, 0, NULL),
(19, '产前样(PP)→ATP', 3, '#9B7EBD', '收到量产批准 ATP；交跟单下合同', 'Approval to Production', '客人/外销/跟单', 51, 4, 0, 'ATP 未收到不下大货合同'),
(20, '大货生产与测试', 4, '#57A98A', '工厂开始生产', 'Supplier Starts Production', '工厂/跟单', 53, NULL, 0, NULL),
(21, '大货生产与测试', 4, '#57A98A', '按 CPA 跟进汇报；箱唛→印外箱', NULL, '外销/跟单', NULL, NULL, 0, NULL),
(22, '尾期验货与出运', 5, '#C99A57', '订舱：OA→单证→Maersk；三方确认装柜', NULL, '外销/单证/跟单/工厂', NULL, NULL, 0, NULL),
(23, '大货生产与测试', 4, '#57A98A', '产中抽样送检（生产 20%）', 'Production Samples Collected (Prod. 20%)', '外销/跟单/Compliance', 85, NULL, 0, NULL),
(24, '大货生产与测试', 4, '#57A98A', '产中样寄 A2V', 'Production Samples Sent to A2V', '跟单/外销', 85, NULL, 0, NULL),
(25, '大货生产与测试', 4, '#57A98A', '产中样预计到 A2V', 'Production Sample Expected Date to A2V', '客人', 91, NULL, 0, NULL),
(26, '大货生产与测试', 4, '#57A98A', '产中样批准', 'Production Sample Approval', '客人', 105, 5, 0, NULL),
(27, '尾期验货与出运', 5, '#C99A57', '尾期验货 FRI（100% 产 / 80% 包装）', 'FRI (Goods 100% produced, 80% packed)', '外销/工厂/Compliance', 108, 6, 0, NULL),
(28, '尾期验货与出运', 5, '#C99A57', '取得装柜批准 ATS', 'Approval To Ship', '客人/外销', 111, 7, 0, 'ATS 未取得不装柜'),
(29, '尾期验货与出运', 5, '#C99A57', '装柜出货 / 交接', 'Handover', '外销/跟单', 113, 8, 0, NULL);
