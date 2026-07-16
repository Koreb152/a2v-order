# A2V 订单统筹工作台 · Java 项目需求规格说明书（SRS）

| 项目 | 内容 |
|---|---|
| 文档名称 | A2V 订单统筹工作台 Java 项目需求规格说明书 |
| 版本 | v2.0 |
| 日期 | 2026-07-08 |
| 状态 | Java 重构版——规划中 |
| 前身 | `A2V订单统筹工作台.html`（单文件前端 + Firebase） |

---

## 1. 项目背景与目标

### 1.1 背景

外销业务负责管理 **A2V**（英国零售供货商，终端为 ALDI 超市）的外销订单，品类为**派对用品 / 贺卡 / 纸袋**。业务核心痛点是：**流程环节多、必须严格按客人 CPA（关键路径 / Critical Path Analysis）推进，任何一环延误或出错都会影响交期与客户关系**。

原有工作方式经历了两个阶段：
- **阶段一~三**（已交付）：单文件 HTML 应用 + Firebase 云端数据库。实现了台账看板、29 项跟单明细、Excel 导出、多人云同步。
- **阶段四**（本次重构）：将应用改造为**标准 Java Web 项目**，后端 Spring Boot + MySQL，前端 Vue 3，实现数据完全自控、正式登录权限、可部署于国内服务器。

### 1.2 目标

1. 用标准 Java Web 架构重写 A2V 订单统筹工作台，前后端分离。
2. 数据存储从 Firebase JSON 树迁移至 **MySQL 关系型数据库**，数据完全自控。
3. **保留全部原有业务逻辑**：CPA 里程碑自动计算、29 项跟单明细、状态判定、Excel 导出。
4. 增加**用户登录与角色权限**（编辑 / 只读），满足多人协作安全需求。
5. 支持**国内服务器部署**（无需 Google 服务），消除 Firebase 网络不可达风险。
6. 保留数据可移植性，支持 JSON 全量导入/导出。

---

## 2. 技术选型

| 层级 | 技术 | 版本/说明 |
|---|---|---|
| 后端框架 | Spring Boot | 2.7.x / 3.x |
| 数据库 | MySQL | 8.0+ |
| ORM | MyBatis-Plus | 3.5+ |
| 接口风格 | RESTful API | JSON 请求/响应 |
| 权限认证 | Spring Security + JWT | 无状态 Token |
| API 文档 | Knife4j (Swagger) | 自动生成 |
| Excel 导出 | Apache POI | 5.x |
| 实时通知 | WebSocket (STOMP) | 可选，多人协作时推送变更 |
| 构建工具 | Maven | 3.8+ |
| 前端框架 | Vue 3 + Element Plus | 或 React + Ant Design（二选一） |
| 前端构建 | Vite | |
| 部署 | Docker / 裸 JAR | 可选 Nginx 反向代理 |
| JDK | JDK 11 / 17 LTS | |

> 前端也可替换为后端模板引擎（Thymeleaf）做单体应用，但推荐前后端分离方案以便独立迭代。

---

## 3. 系统架构

### 3.1 架构图

```
┌──────────────┐     HTTP/REST      ┌──────────────┐     JDBC      ┌──────────┐
│  Vue 3 前端   │ ◄──────────────► │  Spring Boot  │ ◄───────────► │  MySQL   │
│  (Vite 构建)   │    JSON + JWT     │  REST API    │   MyBatis-Plus │  8.0+    │
└──────────────┘                    └──────────────┘               └──────────┘
      │                                    │
      │  WebSocket (可选)                   │  POI
      │  实时推送订单变更                    │  Excel 导出
      │                                    │
      ▼                                    ▼
┌──────────────┐                    ┌──────────────┐
│  浏览器本地   │                    │  文件下载     │
│  (不再做主存)  │                    │  (Excel/JSON) │
└──────────────┘                    └──────────────┘
```

### 3.2 与旧架构的关键变化

| 项目 | 旧架构 (v1) | 新架构 (v2) |
|---|---|---|
| 部署形态 | 单个 HTML 文件 | JAR + 前端静态资源 |
| 数据库 | Firebase Realtime Database | MySQL |
| 同步机制 | Firebase 实时推送 | REST API + 可选 WebSocket |
| 权限 | 无（拿到链接即可读写） | JWT 登录 + 角色权限 |
| 离线能力 | localStorage 缓存 | 纯在线（可扩展 PWA） |
| Excel 导出 | 前端 SheetJS | 后端 Apache POI |
| 数据存储 | 浏览器 localStorage + 云端 | 仅 MySQL，前端不持久化 |

---

## 4. 项目结构

```
a2v-order-workspace/
├── a2v-common/                    # 公共模块
│   └── src/main/java/com/a2v/common/
│       ├── enums/                 # Category, Region, MilestoneIndex, ChecklistStatus...
│       ├── constant/              # 常量（里程碑偏移默认值、明细模板）
│       └── dto/                   # 共享 DTO（不依赖 Spring，前端也可引用结构）
│
├── a2v-server/                    # 后端主模块
│   └── src/main/java/com/a2v/server/
│       ├── A2vApplication.java    # Spring Boot 启动类
│       ├── config/
│       │   ├── SecurityConfig.java
│       │   ├── WebSocketConfig.java
│       │   └── CorsConfig.java
│       ├── controller/
│       │   ├── OrderController.java       # /api/orders
│       │   ├── MilestoneController.java   # /api/milestones
│       │   ├── AuthController.java        # /api/auth
│       │   ├── ExportController.java      # /api/export
│       │   └── BackupController.java      # /api/backup
│       ├── service/
│       │   ├── OrderService.java
│       │   ├── MilestoneService.java
│       │   ├── CpaCalculator.java         # CPA 核心计算（BR-1~BR-6）
│       │   ├── ExportService.java         # Excel 生成
│       │   └── UserService.java
│       ├── mapper/
│       │   ├── OrderMapper.java
│       │   ├── MilestoneMapper.java
│       │   └── UserMapper.java
│       ├── entity/
│       │   ├── Order.java
│       │   ├── ChecklistItem.java
│       │   ├── MilestoneConfig.java
│       │   └── User.java
│       ├── security/
│       │   ├── JwtTokenProvider.java
│       │   └── UserDetailsServiceImpl.java
│       └── websocket/
│           └── OrderChangeHandler.java    # 推送订单变更
│
├── a2v-web/                       # 前端模块
│   ├── src/
│   │   ├── views/                 # 页面
│   │   │   ├── Dashboard.vue      # 台账看板
│   │   │   ├── OrderDetail.vue    # 订单详情（29 项明细）
│   │   │   ├── OrderCreate.vue    # 新建订单
│   │   │   ├── MilestoneSettings.vue
│   │   │   └── Login.vue
│   │   ├── components/            # 公共组件
│   │   │   ├── ProgressBar.vue    # CPA 进度条
│   │   │   ├── StatCards.vue      # 统计卡片
│   │   │   ├── ChecklistTable.vue # 跟单明细表
│   │   │   └── OrderForm.vue      # 订单表单
│   │   ├── api/                   # API 请求封装
│   │   ├── router/
│   │   └── store/                 # Pinia 状态管理
│   ├── package.json
│   └── vite.config.js
│
├── sql/                           # 数据库初始化脚本
│   ├── schema.sql                 # 建表 DDL
│   └── data.sql                   # 初始数据（清单模板、默认里程碑参数）
│
├── doc/                           # 文档
│   └── A2V订单统筹工作台_Java项目需求文档.md
│
├── docker-compose.yml             # MySQL + App
├── pom.xml                        # 父 POM
└── README.md
```

---

## 5. 数据库设计（MySQL）

### 5.1 ER 图（逻辑）

```
┌──────────┐       ┌──────────────┐       ┌─────────────────┐
│   user   │       │    order     │       │  checklist_item │
│          │       │              │       │                 │
│ id (PK)  │       │ id (PK)      │──┐    │ id (PK)         │
│ username │       │ contract     │  │    │ order_id (FK)   │
│ password │       │ po           │  │───▶│ item_no         │
│ role     │       │ category     │  │    │ status          │
│ real_name│       │ region       │  │    │ actual_date     │
└──────────┘       │ product      │  │    │ remark          │
                   │ qty          │  │    └─────────────────┘
                   │ factory      │  │
┌──────────────┐   │ rep          │  │
│ milestone    │   │ pm           │  │    固定数据（不入库）
│ _config      │   │ cpa_ver      │  │    ┌─────────────────┐
│              │   │ order_date   │  │    │ checklist_tpl   │
│ id (PK)      │   │ cm           │  │    │ (应用代码/配置文件 │
│ idx (0~8)    │   │ ship_date    │  │    │  中维护)         │
│ name         │   │ container_no │  │    └─────────────────┘
│ offset_days  │   │ forwarder    │  │
│ cpa_en       │   │ remark       │  │
└──────────────┘   │ created_at   │  │
                   │ updated_at   │  │
                   │ created_by   │  │
                   └──────────────┘──┘
```

### 5.2 DDL

```sql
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
  `role`        VARCHAR(20)  NOT NULL DEFAULT 'EDITOR' COMMENT 'EDITOR=编辑 / VIEWER=只读',
  `enabled`     TINYINT(1)   NOT NULL DEFAULT 1,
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
```

### 5.3 清单模板数据（INSERT）

> 具体 29 项数据见附录 A，此处为 SQL 插入脚本（`data.sql`）。

### 5.4 数据迁移路径（Firebase → MySQL）

1. 在旧版 HTML 应用中执行「导出 JSON 全量备份」获得 `a2v-backup.json`
2. 运行后端提供的 **数据导入接口** `POST /api/backup/import`，将 JSON 转换为 MySQL 记录
3. 校验一致性后，停用 Firebase，全员切换新系统

---

## 6. RESTful API 设计

### 6.1 通用约定

| 项 | 约定 |
|---|---|
| Base URL | `/api` |
| 认证 | Header `Authorization: Bearer <jwt_token>` |
| 请求体 | `Content-Type: application/json`，UTF-8 |
| 成功响应 | `{ "code": 200, "data": {...}, "message": "ok" }` |
| 错误响应 | `{ "code": 4xx/5xx, "message": "错误描述" }` |
| 分页 | `?page=1&size=20`，响应含 `{ list, total, page, size }` |

### 6.2 认证模块 `POST /api/auth`

| 接口 | 方法 | 说明 |
|---|---|---|
| `/api/auth/login` | POST | 登录，Body: `{ username, password }` → `{ token, userInfo }` |
| `/api/auth/refresh` | POST | 刷新 Token |
| `/api/auth/me` | GET | 获取当前用户信息 |

### 6.3 订单模块 `CRUD /api/orders`

| 接口 | 方法 | 说明 |
|---|---|---|
| `/api/orders` | GET | **台账列表**——按筛选/排序/分页返回订单列表（含派生字段） |
| `/api/orders` | POST | **新建订单**——Body: contract + orderDate + 其他可选字段 |
| `/api/orders/{id}` | GET | **订单详情**——含 checklist 29 项 |
| `/api/orders/{id}` | PUT | **更新订单**——修改基本信息（合同号/PO/工厂/出运信息等） |
| `/api/orders/{id}` | DELETE | 删除订单 |
| `/api/orders/{id}/checklist` | GET | 获取该订单的 29 项明细（含模板字段合并） |
| `/api/orders/{id}/checklist/{itemNo}` | PUT | **更新单条明细**——Body: `{ status, actualDate, remark }` |

**台账列表参数**：

| 参数 | 类型 | 说明 |
|---|---|---|
| status | string | 筛选：ALL / RUNNING / URGENT / DELAYED / COMPLETED |
| keyword | string | 搜索：合同号/PO/工厂/业务员/产品 |
| category | string | 品类筛选 |
| region | string | 地区筛选 |
| rep | string | 业务员筛选 |
| sortBy | string | 排序：urgency(默认) / status / shipDate / qty |
| page | int | 页码 |
| size | int | 每页条数 |

**台账列表响应**（每条记录含自动计算字段）：

```json
{
  "code": 200,
  "data": {
    "stats": {
      "total": 45, "running": 30, "urgent": 5, "delayed": 3, "completed": 7
    },
    "list": [{
      "id": "o8f3k2a",
      "contract": "BB26AC01002",
      "po": "A2V-2602",
      "category": "贺卡", "region": "欧洲 EU",
      "qty": 800, "factory": "义乌卡艺", "rep": "小王",
      "cm": 3,
      "nextMilestone": "ATP",
      "nextPlanDate": "2026-06-10",
      "daysRemaining": -28,
      "status": "DELAYED",
      "progress": 0.375,
      "planShipDate": "2026-08-11",
      "shipDate": null
    }]
  }
}
```

### 6.4 里程碑配置 `CRUD /api/milestones`

| 接口 | 方法 | 说明 |
|---|---|---|
| `/api/milestones` | GET | 获取 9 个里程碑配置（索引 0~8） |
| `/api/milestones/{idx}` | PUT | 更新单个里程碑的偏移天数 |
| `/api/milestones/recalculate` | POST | **触发全量重算**——修改偏移后调用，重新计算所有订单的下一节点/状态 |

### 6.5 导出模块 `/api/export`

| 接口 | 方法 | 说明 |
|---|---|---|
| `/api/export/excel` | GET | 导出 Excel（台账 Sheet + 每单一个明细 Sheet） |
| `/api/export/csv` | GET | 导出 CSV（仅台账列，兼容降级场景） |
| `/api/export/order/{id}` | GET | 导出单个订单的跟单明细 Excel |

响应：`Content-Type: application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`，`Content-Disposition: attachment`

### 6.6 数据备份 `/api/backup`

| 接口 | 方法 | 说明 |
|---|---|---|
| `/api/backup/export` | GET | 导出全量 JSON（所有订单 + 配置） |
| `/api/backup/import` | POST | 导入 JSON 备份（清空并重建） |

### 6.7 清单模板 `/api/template`

| 接口 | 方法 | 说明 |
|---|---|---|
| `/api/template/checklist` | GET | 获取 29 项清单模板（阶段、偏移、责任人、关键节点映射） |
| `/api/template/stages` | GET | 获取 5 阶段定义与配色 |

### 6.8 可选：WebSocket 实时推送

```
订阅地址:  /ws/orders
推送事件:
  - ORDER_UPDATED  { orderId }   订单被修改
  - ORDER_CREATED  { orderId }   新订单创建
  - ORDER_DELETED  { orderId }   订单删除
  - MILESTONE_CHANGED            CPA 参数变更（前端全量刷新）
```

---

## 7. 后端核心业务逻辑

### 7.1 包结构建议

```
com.a2v.server.service.impl/
├── OrderServiceImpl.java          # 订单 CRUD + 派生字段计算
├── CpaCalculator.java             # CPA 核心计算器（纯函数，可单测）
├── ChecklistServiceImpl.java      # 明细 CRUD + 联动更新 cm
├── MilestoneServiceImpl.java      # 里程碑配置 CRUD + 全量重算
├── ExportServiceImpl.java         # Apache POI 生成 Excel
└── UserServiceImpl.java           # 用户管理
```

### 7.2 CpaCalculator 核心方法（纯函数）

```java
/**
 * 计算订单派生字段（不存库，接口层实时计算）
 */
public class CpaCalculator {

    /**
     * 根据下单日 + 里程碑偏移表 + cm，计算下一节点名称
     */
    public String calcNextMilestone(int cm, List<MilestoneConfig> configs);

    /**
     * 计算下一节点计划日 = orderDate + offset(cm+1)
     */
    public LocalDate calcNextPlanDate(LocalDate orderDate, int cm, List<MilestoneConfig> configs);

    /**
     * 距今天数 = nextPlanDate - today
     */
    public long calcDaysRemaining(LocalDate nextPlanDate);

    /**
     * 状态判定 BR-2
     */
    public OrderStatus calcStatus(int cm, long daysRemaining);

    /**
     * 完成进度 = cm / 8
     */
    public BigDecimal calcProgress(int cm);

    /**
     * 计划出货日 = orderDate + 113
     */
    public LocalDate calcPlanShipDate(LocalDate orderDate, List<MilestoneConfig> configs);
}
```

### 7.3 BR-4 关键节点联动（明细勾选 → 自动推进 cm）

当用户更新某一明细项状态为「已完成」时，检查该项是否关联关键里程碑：

```java
// ChecklistServiceImpl.java
public void updateChecklistItem(String orderId, int itemNo, ChecklistStatus status, ...) {
    // 1. 更新明细状态
    checklistItemMapper.update(...);

    // 2. 若状态为 COMPLETED 且该项有关键里程碑映射
    CheckListTemplate tpl = templateMap.get(itemNo);
    if (status == COMPLETED && tpl.getKeyMilestone() != null) {
        Order order = orderMapper.selectById(orderId);
        int newCm = Math.max(order.getCurrentMilestone(), tpl.getKeyMilestone());
        if (newCm > order.getCurrentMilestone()) {
            order.setCurrentMilestone(newCm);
            orderMapper.updateById(order);
        }
    }
}
```

---

## 8. 业务规则（继承自 v1，无变化）

### BR-1 CPA 偏移

见 §5.2 milestone_config 表数据。计划出货日固定 = 下单日 + offset(idx=8)。

### BR-2 状态判定

设 `cm`（当前进展索引 0~8），`days = nextPlanDate - today`：

| 条件 | 状态 | 配色 |
|---|---|---|
| cm ≥ 8 | COMPLETED | 灰蓝 #64748B |
| cm = 0 | NOT_STARTED | 灰 #9CA3AF |
| days < 0 | DELAYED | 红 #EF4444 |
| 0 ≤ days ≤ 7 | URGENT | 琥珀 #F59E0B |
| days > 7 | RUNNING | 青 #14B8A6 |

### BR-3 完成进度

- 台账：`cm / 8`
- 明细：`已完成项数 / (适用项数)`，"不适用"不计分母。

### BR-4 关键节点 ↔ 明细联动

勾选/完成关键明细项时，`cm = max(cm, keyMilestone)`（单向推进，不回退）。

### BR-5 红线

- ATP（明细第 19 项）未收到，不下大货合同。
- ATS（明细第 27 项）未取得，不装柜。

### BR-6 明细状态与配色

`NOT_STARTED / IN_PROGRESS(黄) / COMPLETED(绿) / DELAYED(红) / NOT_APPLICABLE(灰)`

### BR-7 阶段配色（5 阶段）

| 阶段 | 色值 |
|---|---|
| 报价与中标 | #5B9BD5 |
| 建档·设计·合规 | #7B8FC4 |
| 产前样(PP)→ATP | #9B7EBD |
| 大货生产与测试 | #57A98A |
| 尾期验货与出运 | #C99A57 |

---

## 9. 前端页面设计

### 9.1 页面清单

| 路由 | 页面 | 说明 |
|---|---|---|
| `/login` | 登录页 | 账号密码登录 |
| `/` | 台账看板 Dashboard | FR-1：统计卡片 + 筛选 + 排序 + 表格 |
| `/order/:id` | 订单详情 | FR-3：订单信息编辑 + 出运信息 + 当前进展下拉 + 29 项明细 |
| `/order/new` | 新建订单 | FR-4：弹窗/独立页录入基础字段 |
| `/settings/milestones` | CPA 节点参数设置 | FR-5：编辑偏移天数 + 全局重算按钮 |
| `/settings/backup` | 数据备份 | FR-7：导入/导出 JSON |

### 9.2 组件树（关键页）

```
Dashboard.vue
├── StatCards.vue          # 5 个统计块（全部/在跑正常/临近/延误/已完成）
├── SearchBar.vue          # 搜索 + 品类/地区/业务员筛选
├── OrderTable.vue         # 台账表格
│   └── ProgressBar.vue    # CPA 进度条（每行一个）
└── Pagination.vue

OrderDetail.vue
├── OrderBasicInfo.vue     # 可编辑订单信息
├── ShippingInfo.vue       # 船期/货代/柜号
├── MilestoneDropdown.vue  # 当前进展 0~8 下拉
├── ChecklistTable.vue     # 29 项明细，按阶段分组
│   └── ChecklistRow.vue   # 单行明细：状态下拉 + 日期选择 + 备注
└── ActionBar.vue          # 保存/导出单订单一键 Excel
```

### 9.3 前端状态管理（Pinia Store）

```js
// stores/orders.js
{
  state: {
    list: [],           // 台账列表
    stats: {},          // 统计数字
    current: null,      // 当前查看的订单详情
    filters: {},        // 筛选条件
    loading: false,
  },
  actions: {
    fetchList(),        // GET /api/orders
    fetchDetail(id),    // GET /api/orders/{id}
    createOrder(data),  // POST /api/orders
    updateOrder(id, data), // PUT /api/orders/{id}
    updateChecklistItem(orderId, itemNo, data),
    deleteOrder(id),
  }
}
```

---

## 10. 非功能需求（NFR）

| 编号 | 需求 | Java 实现要点 |
|---|---|---|
| NFR-1 | 全中文界面，术语与 CPA 英文并存 | i18n 可后续扩展 |
| NFR-2 | 标准 Maven 项目，`mvn clean package` 即可构建 | 单 JAR 部署或 Docker 部署 |
| NFR-3 | MySQL 持久化，数据不在前端存储 | 前端仅维护 Pinia 内存状态 |
| NFR-4 | 数据可移植：JSON 导入/导出接口 | `BackupController` |
| NFR-5 | 兼容 Chrome / Edge / Safari | Vue 3 + Element Plus 默认支持 |
| NFR-6 | Excel 导出走 Apache POI，不依赖外部 CDN | 无降级需求（服务端生成） |
| NFR-7 | 接口响应 < 500ms（P95） | 台账列表建议加索引 + 分页 |
| NFR-8 | JWT Token 有效期 24h，支持刷新 | Spring Security 配置 |
| NFR-9 | 用户密码 BCrypt 加密 | `PasswordEncoder` |
| NFR-10 | 日志记录关键操作（新建/修改/删除订单） | SLF4J + Logback，记录操作用户 |

---

## 11. 安全与权限

| 角色 | 权限 |
|---|---|
| EDITOR（编辑） | 新建/修改/删除订单、编辑明细、修改里程碑参数、导出 |
| VIEWER（只读） | 查看台账、查看订单详情、导出 |

- 所有 `/api/**` 除 `/api/auth/**` 外均需 JWT 认证。
- 按角色做方法级鉴权（`@PreAuthorize`）。
- 前端路由守卫跳转登录页。

---

## 12. 开发阶段与里程碑

| 阶段 | 内容 | 预估产出 |
|---|---|---|
| P0 基础框架 | Spring Boot 项目初始化、数据库建表、MyBatis-Plus 配置、统一响应体 | 可启动空项目 |
| P1 认证权限 | 用户表 + 登录/注册/Token 刷新 + Spring Security + JWT | 可登录 |
| P2 订单 CRUD | 订单增删改查（含清单模板查询、自动计算 CPA 派生字段） | 台账看板可用 |
| P3 跟单明细 | 29 项明细读/写/联动推进 cm（BR-4） | 订单详情可用 |
| P4 里程碑配置 | 里程碑参数 CRUD + 全量重算 | 设置页可用 |
| P5 Excel 导出 | Apache POI 生成台账 Sheet + 每单明细 Sheet | 导出功能可用 |
| P6 数据备份 | JSON 导入/导出接口 | 数据迁移可用 |
| P7 前端重构 | Vue 3 + Element Plus，对接所有后端 API | 前端可用 |
| P8 联调测试 | 前后端联调、数据迁移验证、Excel 导出验证 | 可上线 |
| P9 可选增强 | WebSocket 实时推送、按地区隐藏不适用项、到期提醒 | 体验提升 |

---

## 13. 验收标准

1. **台账看板**：列表正确展示所有订单，筛选/排序/搜索可用，5 个统计卡片数字准确。
2. **新建订单**：填写合同号+下单日后创建成功，自动生成 29 条空的 checklist_item。
3. **订单详情**：编辑订单信息保存成功；勾选明细状态后 cm 正确联动推进。
4. **CPA 计算**：各订单的下一节点、计划日、距今天数、状态均按 BR-1~BR-3 正确计算。
5. **里程碑修改**：修改偏移天数后全量重算，所有订单状态立即反映新参数。
6. **Excel 导出**：下载的 Excel 含台账 Sheet + 每单一 Sheet，阶段色块与状态配色正确。
7. **JSON 备份**：导出再导入后数据一致，可用于跨环境迁移。
8. **权限**：VIEWER 角色无法调用写接口；未登录无法访问任何 `/api/**` 接口。
9. **数据迁移**：从旧 Firebase JSON 备份导入 MySQL 后，数据完整、业务状态一致。

---

## 附录 A · 清单模板 SQL（29 项，完整版）

```sql
INSERT INTO checklist_template (item_no, stage, stage_order, stage_color, milestone, cpa_en, owner, offset_days, key_milestone, us_only, redline) VALUES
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
(22, '大货生产与测试', 4, '#57A98A', '产中抽样送检（生产 20%）', 'Production Samples Collected (Prod. 20%)', '外销/跟单/Compliance', 85, NULL, 0, NULL),
(23, '大货生产与测试', 4, '#57A98A', '产中样寄 A2V', 'Production Samples Sent to A2V', '跟单/外销', 85, NULL, 0, NULL),
(24, '大货生产与测试', 4, '#57A98A', '产中样预计到 A2V', 'Production Sample Expected Date to A2V', '客人', 91, NULL, 0, NULL),
(25, '大货生产与测试', 4, '#57A98A', '产中样批准', 'Production Sample Approval', '客人', 105, 5, 0, NULL),
(26, '尾期验货与出运', 5, '#C99A57', '尾期验货 FRI（100% 产 / 80% 包装）', 'FRI (Goods 100% produced, 80% packed)', '外销/工厂/Compliance', 108, 6, 0, NULL),
(27, '尾期验货与出运', 5, '#C99A57', '取得装柜批准 ATS', 'Approval To Ship', '客人/外销', 111, 7, 0, 'ATS 未取得不装柜'),
(28, '尾期验货与出运', 5, '#C99A57', '订舱：OA→单证→Maersk；三方确认装柜', NULL, '外销/单证/跟单/工厂', NULL, NULL, 0, NULL),
(29, '尾期验货与出运', 5, '#C99A57', '装柜出货 / 交接', 'Handover', '外销/跟单', 113, 8, 0, NULL);
```

---

## 附录 B · 术语表

| 术语 | 含义 |
|---|---|
| CPA | Critical Path Analysis，客人关键路径 |
| PO | Purchase Order，采购订单 |
| PP Sample | Pre-Production Sample，产前样 |
| ATP | Approval To Production，量产批准 |
| FRI | Final Random Inspection，尾期验货 |
| ATS | Approval To Ship，装柜批准 |
| BOM / DOT | 物料清单 / 测试要求 |
| POD | 产品资料表 |

---

## 附录 C · 旧版交付物对照

| 旧文件 | 新对应 |
|---|---|
| `A2V订单统筹工作台.html` | `a2v-web/` (Vue 前端) + `a2v-server/` (Spring Boot 后端) |
| 云同步设置指南 | 不再需要——改为标准登录流程 |
| `A2V生产进度_导出样例.xlsx` | `ExportServiceImpl.java` 生成格式保持一致 |
