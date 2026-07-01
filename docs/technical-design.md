# 企业级设备运维与智能告警平台技术方案

版本：v1.0  
目标场景：央企、国企、事业单位、能源、电网、通信、交通、制造等单位的信息化运维系统  
适合岗位：Java 后端开发、全栈开发、数据开发、云平台运维、网络安全、AI 应用开发

## 1. 项目定位

本项目是一个面向企业设备运维场景的后台管理系统，核心目标是管理设备资产、采集或模拟设备运行指标、根据规则自动产生告警、将告警流转为工单，并通过数据看板和操作审计提升运维管理效率。

一句话介绍：

> 面向央国企设备运维场景，构建设备资产管理、监控数据接入、智能告警、故障工单流转、数据看板和操作审计一体化平台。

项目关键词：

- 设备资产管理
- 站点管理
- 监控数据采集
- 告警规则引擎
- 工单流转
- RBAC 权限控制
- 操作审计
- 数据可视化
- Docker 部署
- AI 运维知识库，可选

## 2. 方案纰漏与补强

前一版方案方向正确，但如果直接实现，面试时可能会被追问一些工程细节。下面是需要补强的点。

| 风险或纰漏 | 问题表现 | 补强方案 |
| --- | --- | --- |
| 告警重复产生 | 指标每 10 秒超阈值，就产生大量重复告警 | 使用 `device_id + rule_id + status` 判断，未关闭告警存在时不重复创建 |
| 工单状态混乱 | 用户可能跳过处理中直接关闭 | 用状态机限制流转，只允许合法状态变更 |
| 权限只做前端隐藏 | 用户可以绕过页面直接请求接口 | 前端控制菜单，后端使用 Spring Security 做接口级权限 |
| 设备状态恢复不准确 | 关闭一个告警后直接把设备改正常，但可能还有其他告警 | 关闭告警后检查该设备是否还有未关闭告警，没有才恢复正常 |
| 数据表缺索引 | 监控数据、告警记录增长后查询变慢 | 给设备、时间、状态、等级、站点等高频查询字段加组合索引 |
| 监控数据无限增长 | 长期运行后 `device_metric` 表过大 | 初版保留 30 天明细，后期按月分表或冷热归档 |
| 接口重复提交 | 派单、关闭告警、创建工单可能被重复点击 | 关键操作做幂等校验，例如一个告警只能创建一个未关闭工单 |
| 审计日志泄露敏感信息 | 请求参数可能包含密码、token | 审计日志对密码、token、手机号等字段脱敏 |
| AI 模块喧宾夺主 | 项目变成聊天机器人，业务系统不完整 | AI 作为运维知识库模块，放在主流程完成后再做 |
| 演示数据不足 | 项目启动后页面空白 | 准备初始化 SQL 和模拟数据生成任务 |

## 3. 技术选型

### 3.1 前端

- Vue 3
- Vite
- TypeScript，可选但推荐
- Element Plus
- Pinia
- Vue Router
- Axios
- ECharts

选择理由：

- 企业后台生态成熟。
- Element Plus 适合快速搭建表格、表单、弹窗、菜单。
- ECharts 适合做告警趋势、设备状态分布、工单统计。

### 3.2 后端

- Spring Boot 3.x
- Spring Security
- JWT
- MyBatis-Plus
- MySQL 8.x
- Redis
- Spring Scheduler
- Knife4j 或 Springdoc OpenAPI

选择理由：

- Java + Spring Boot 是央国企信息化系统常见技术路线。
- MyBatis-Plus 上手快，适合 CRUD 类管理系统。
- Redis 可用于缓存、告警去重、登录状态辅助。
- Spring Security 适合展示权限控制能力。

### 3.3 部署

- Docker
- Docker Compose
- Nginx
- MySQL 容器
- Redis 容器

### 3.4 可选 AI 模块

- Python FastAPI
- 本地向量库或轻量级数据库
- 文档解析：PDF、Markdown、TXT
- RAG 检索问答

AI 模块定位：

> 根据运维手册、故障处理文档、制度规范，为运维人员提供故障处理建议和引用来源。

## 4. 系统总体架构

```mermaid
flowchart LR
    U["浏览器用户"] --> FE["Vue3 前端"]
    FE --> NGINX["Nginx"]
    NGINX --> API["Spring Boot API"]
    API --> MYSQL["MySQL"]
    API --> REDIS["Redis"]
    API --> SCHEDULER["定时任务"]
    SCHEDULER --> API
    API --> MOCK["模拟设备数据生成器"]
    API --> AUDIT["操作审计"]
    API --> AI["AI 运维知识库，可选"]
```

系统分层：

```text
展示层：Vue3 后台管理界面
接口层：Controller
业务层：Service
持久层：Mapper
数据层：MySQL、Redis
任务层：定时数据生成、告警扫描
扩展层：AI 知识库、消息通知
```

## 5. 核心业务模块

### 5.1 登录与权限模块

功能：

- 用户登录
- JWT 认证
- 用户管理
- 角色管理
- 权限管理
- 菜单权限
- 接口权限

角色设计：

| 角色 | 权限范围 |
| --- | --- |
| ADMIN | 系统管理员，拥有所有权限 |
| MANAGER | 运维主管，可管理设备、告警、工单、报表 |
| ENGINEER | 运维人员，可查看设备、处理告警和本人负责工单 |
| VIEWER | 只读用户，只能查看数据 |

权限编码示例：

```text
device:list
device:create
device:update
device:delete
alarm:rule:manage
alarm:record:handle
workorder:create
workorder:assign
workorder:process
workorder:audit
dashboard:view
audit:view
```

### 5.2 站点管理模块

站点表示机房、变电站、基站、厂区、办公园区等。

功能：

- 站点列表
- 新增站点
- 编辑站点
- 停用站点
- 查看站点下设备
- 按区域筛选

关键字段：

```text
site_code
site_name
region
address
manager_name
manager_phone
status
```

### 5.3 设备资产管理模块

功能：

- 设备列表
- 新增设备
- 编辑设备
- 停用设备
- 设备详情
- 按站点、类型、状态筛选
- 查看设备关联的监控数据、告警记录、工单记录

设备状态：

```text
NORMAL      正常
ALARM       告警
REPAIRING   维修中
DISABLED    停用
```

设备类型：

```text
SERVER      服务器
SWITCH      交换机
SENSOR      传感器
POWER       电力设备
NETWORK     网络设备
```

### 5.4 监控数据模块

功能：

- 设备指标数据列表
- 按设备、指标类型、时间范围查询
- 设备详情页展示最新指标
- 模拟生成监控数据
- 为告警规则提供判断依据

指标类型：

```text
cpu_usage       CPU 使用率
temperature     温度
voltage         电压
packet_loss     丢包率
memory_usage    内存使用率
disk_usage      磁盘使用率
```

### 5.5 告警规则模块

功能：

- 告警规则列表
- 新增规则
- 编辑规则
- 启用或停用规则
- 删除规则

规则示例：

```text
服务器 CPU 使用率 > 85%，生成 WARNING 告警
服务器温度 > 75，生成 CRITICAL 告警
交换机丢包率 > 5%，生成 WARNING 告警
设备电压 < 190，生成 CRITICAL 告警
```

### 5.6 告警记录模块

功能：

- 告警列表
- 告警详情
- 按等级、状态、设备、时间筛选
- 处理告警
- 关闭告警
- 从告警创建工单

告警状态：

```text
UNHANDLED    未处理
PROCESSING   处理中
CLOSED        已关闭
```

告警等级：

```text
INFO
WARNING
CRITICAL
```

### 5.7 工单模块

功能：

- 创建工单
- 从告警一键创建工单
- 派单
- 处理工单
- 提交审核
- 审核关闭
- 查看工单流转日志

工单状态：

```text
PENDING_ASSIGN    待派单
PROCESSING        处理中
PENDING_REVIEW    待审核
CLOSED            已关闭
CANCELLED         已取消
```

状态流转规则：

```mermaid
stateDiagram-v2
    [*] --> PENDING_ASSIGN
    PENDING_ASSIGN --> PROCESSING: 派单
    PROCESSING --> PENDING_REVIEW: 提交处理结果
    PENDING_REVIEW --> CLOSED: 审核通过
    PENDING_REVIEW --> PROCESSING: 审核驳回
    PENDING_ASSIGN --> CANCELLED: 取消
    PROCESSING --> CANCELLED: 取消
```

### 5.8 首页看板模块

统计指标：

- 设备总数
- 正常设备数
- 告警设备数
- 今日新增告警
- 待处理工单
- 今日完成工单
- 平均处理时长

图表：

- 近 7 日告警趋势
- 设备状态分布
- 设备类型分布
- 告警等级分布
- 工单状态分布
- 各站点告警排行

### 5.9 操作审计模块

功能：

- 记录关键业务操作
- 查询操作日志
- 按用户、模块、时间、结果筛选
- 敏感字段脱敏

记录字段：

```text
operator_id
operator_name
module_name
action_name
request_method
request_uri
request_params
ip_address
result_status
error_message
created_at
```

适合审计的操作：

- 新增设备
- 修改设备
- 停用设备
- 新增告警规则
- 处理告警
- 关闭告警
- 创建工单
- 派单
- 审核工单
- 修改用户角色

## 6. 数据库设计

### 6.1 用户与权限表

```sql
CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    real_name VARCHAR(64),
    phone VARCHAR(32),
    email VARCHAR(128),
    status TINYINT NOT NULL DEFAULT 1,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);

CREATE TABLE sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(64) NOT NULL UNIQUE,
    role_name VARCHAR(64) NOT NULL,
    description VARCHAR(255),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);

CREATE TABLE sys_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    permission_code VARCHAR(128) NOT NULL UNIQUE,
    permission_name VARCHAR(128) NOT NULL,
    type VARCHAR(32) NOT NULL,
    parent_id BIGINT,
    path VARCHAR(255),
    created_at DATETIME NOT NULL
);

CREATE TABLE sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    UNIQUE KEY uk_user_role (user_id, role_id)
);

CREATE TABLE sys_role_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    UNIQUE KEY uk_role_permission (role_id, permission_id)
);
```

### 6.2 站点表

```sql
CREATE TABLE device_site (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    site_code VARCHAR(64) NOT NULL UNIQUE,
    site_name VARCHAR(128) NOT NULL,
    region VARCHAR(128),
    address VARCHAR(255),
    manager_name VARCHAR(64),
    manager_phone VARCHAR(32),
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_region_status (region, status)
);
```

### 6.3 设备资产表

```sql
CREATE TABLE device_asset (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    device_code VARCHAR(64) NOT NULL UNIQUE,
    device_name VARCHAR(128) NOT NULL,
    device_type VARCHAR(32) NOT NULL,
    site_id BIGINT NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'NORMAL',
    manufacturer VARCHAR(128),
    model VARCHAR(128),
    purchase_date DATE,
    responsible_user_id BIGINT,
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_site_status (site_id, status),
    KEY idx_type_status (device_type, status),
    KEY idx_responsible_user (responsible_user_id)
);
```

### 6.4 监控数据表

```sql
CREATE TABLE device_metric (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    device_id BIGINT NOT NULL,
    metric_type VARCHAR(64) NOT NULL,
    metric_value DECIMAL(10,2) NOT NULL,
    unit VARCHAR(32),
    collect_time DATETIME NOT NULL,
    created_at DATETIME NOT NULL,
    KEY idx_device_time (device_id, collect_time),
    KEY idx_metric_time (metric_type, collect_time)
);
```

说明：

- 初版可以单表。
- 数据量变大后，可以按月分表或按时间归档。
- 演示项目建议准备 1000 到 10000 条模拟数据。

### 6.5 告警规则表

```sql
CREATE TABLE alarm_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    rule_name VARCHAR(128) NOT NULL,
    device_type VARCHAR(32) NOT NULL,
    metric_type VARCHAR(64) NOT NULL,
    operator VARCHAR(8) NOT NULL,
    threshold DECIMAL(10,2) NOT NULL,
    alarm_level VARCHAR(32) NOT NULL,
    enabled TINYINT NOT NULL DEFAULT 1,
    description VARCHAR(255),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_device_metric_enabled (device_type, metric_type, enabled)
);
```

### 6.6 告警记录表

```sql
CREATE TABLE alarm_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    alarm_no VARCHAR(64) NOT NULL UNIQUE,
    device_id BIGINT NOT NULL,
    rule_id BIGINT NOT NULL,
    alarm_level VARCHAR(32) NOT NULL,
    alarm_content VARCHAR(512) NOT NULL,
    metric_type VARCHAR(64) NOT NULL,
    metric_value DECIMAL(10,2) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'UNHANDLED',
    handled_by BIGINT,
    handled_at DATETIME,
    close_reason VARCHAR(512),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_device_status (device_id, status),
    KEY idx_level_status_time (alarm_level, status, created_at),
    KEY idx_rule_device_status (rule_id, device_id, status)
);
```

### 6.7 工单表

```sql
CREATE TABLE work_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL UNIQUE,
    alarm_id BIGINT,
    device_id BIGINT NOT NULL,
    title VARCHAR(128) NOT NULL,
    description TEXT,
    priority VARCHAR(32) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING_ASSIGN',
    creator_id BIGINT NOT NULL,
    assignee_id BIGINT,
    review_user_id BIGINT,
    process_result TEXT,
    finished_at DATETIME,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_status_priority (status, priority),
    KEY idx_assignee_status (assignee_id, status),
    KEY idx_alarm_id (alarm_id),
    KEY idx_device_id (device_id)
);

CREATE TABLE work_order_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    work_order_id BIGINT NOT NULL,
    operator_id BIGINT NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    operation VARCHAR(128) NOT NULL,
    remark VARCHAR(512),
    created_at DATETIME NOT NULL,
    KEY idx_order_time (work_order_id, created_at)
);
```

### 6.8 操作日志表

```sql
CREATE TABLE sys_operation_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    operator_id BIGINT,
    operator_name VARCHAR(64),
    module_name VARCHAR(64),
    action_name VARCHAR(64),
    request_method VARCHAR(16),
    request_uri VARCHAR(255),
    request_params TEXT,
    ip_address VARCHAR(64),
    result_status VARCHAR(32),
    error_message TEXT,
    created_at DATETIME NOT NULL,
    KEY idx_operator_time (operator_id, created_at),
    KEY idx_module_time (module_name, created_at)
);
```

## 7. 后端工程结构

建议目录：

```text
ops-platform-backend
└── src/main/java/com/example/ops
    ├── OpsApplication.java
    ├── common
    │   ├── result
    │   ├── exception
    │   ├── page
    │   └── constants
    ├── config
    │   ├── SecurityConfig.java
    │   ├── RedisConfig.java
    │   └── OpenApiConfig.java
    ├── security
    │   ├── JwtTokenProvider.java
    │   ├── JwtAuthenticationFilter.java
    │   └── LoginUser.java
    ├── module
    │   ├── auth
    │   ├── user
    │   ├── site
    │   ├── device
    │   ├── metric
    │   ├── alarm
    │   ├── workorder
    │   ├── dashboard
    │   └── audit
    ├── scheduler
    │   ├── MetricMockScheduler.java
    │   └── AlarmScanScheduler.java
    └── aspect
        └── AuditLogAspect.java
```

每个业务模块结构：

```text
controller
service
service/impl
mapper
entity
dto
vo
enums
```

示例：

```text
module/alarm
├── controller
│   ├── AlarmRuleController.java
│   └── AlarmRecordController.java
├── service
│   ├── AlarmRuleService.java
│   └── AlarmRecordService.java
├── mapper
├── entity
├── dto
├── vo
└── enums
```

## 8. 前端工程结构

```text
ops-platform-frontend
└── src
    ├── api
    │   ├── auth.ts
    │   ├── device.ts
    │   ├── alarm.ts
    │   └── workOrder.ts
    ├── assets
    ├── components
    ├── layout
    │   ├── MainLayout.vue
    │   ├── Sidebar.vue
    │   └── HeaderBar.vue
    ├── router
    ├── stores
    ├── utils
    │   ├── request.ts
    │   ├── auth.ts
    │   └── format.ts
    └── views
        ├── login
        ├── dashboard
        ├── site
        ├── device
        ├── metric
        ├── alarm
        ├── workOrder
        ├── user
        └── audit
```

页面清单：

| 页面 | 功能 |
| --- | --- |
| `/login` | 用户登录 |
| `/dashboard` | 首页看板 |
| `/sites` | 站点管理 |
| `/devices` | 设备列表 |
| `/devices/:id` | 设备详情 |
| `/metrics` | 监控数据 |
| `/alarm/rules` | 告警规则 |
| `/alarm/records` | 告警记录 |
| `/work-orders` | 工单列表 |
| `/work-orders/:id` | 工单详情 |
| `/users` | 用户管理 |
| `/audit-logs` | 操作审计 |
| `/knowledge` | AI 知识库，可选 |

## 9. 关键接口设计

### 9.1 认证接口

```text
POST /api/auth/login
GET  /api/auth/profile
POST /api/auth/logout
```

### 9.2 设备接口

```text
GET    /api/devices
GET    /api/devices/{id}
POST   /api/devices
PUT    /api/devices/{id}
DELETE /api/devices/{id}
GET    /api/devices/{id}/metrics/latest
GET    /api/devices/{id}/alarms
GET    /api/devices/{id}/work-orders
```

### 9.3 告警规则接口

```text
GET   /api/alarm/rules
POST  /api/alarm/rules
PUT   /api/alarm/rules/{id}
PATCH /api/alarm/rules/{id}/enable
DELETE /api/alarm/rules/{id}
```

### 9.4 告警记录接口

```text
GET   /api/alarm/records
GET   /api/alarm/records/{id}
POST  /api/alarm/records/{id}/handle
POST  /api/alarm/records/{id}/close
POST  /api/alarm/records/{id}/create-work-order
```

### 9.5 工单接口

```text
GET  /api/work-orders
GET  /api/work-orders/{id}
POST /api/work-orders
POST /api/work-orders/{id}/assign
POST /api/work-orders/{id}/submit-result
POST /api/work-orders/{id}/review
POST /api/work-orders/{id}/cancel
GET  /api/work-orders/{id}/logs
```

### 9.6 看板接口

```text
GET /api/dashboard/summary
GET /api/dashboard/alarm-trend
GET /api/dashboard/device-status
GET /api/dashboard/device-type
GET /api/dashboard/work-order-status
GET /api/dashboard/site-alarm-ranking
```

## 10. 核心业务流程

### 10.1 监控数据生成流程

```mermaid
sequenceDiagram
    participant Scheduler as 定时任务
    participant Device as 设备服务
    participant Metric as 监控数据服务
    participant DB as MySQL

    Scheduler->>Device: 查询启用设备
    Device-->>Scheduler: 返回设备列表
    Scheduler->>Scheduler: 生成正常或异常指标
    Scheduler->>Metric: 批量保存指标
    Metric->>DB: insert device_metric
```

模拟数据规则：

- 正常数据占 85%。
- 异常数据占 15%。
- 每台设备每轮生成 1 到 3 个指标。
- 停用设备不生成监控数据。

### 10.2 告警扫描流程

```mermaid
sequenceDiagram
    participant Scheduler as 告警扫描任务
    participant Metric as 监控数据服务
    participant Rule as 告警规则服务
    participant Alarm as 告警服务
    participant Device as 设备服务
    participant DB as MySQL

    Scheduler->>Metric: 查询最近未扫描指标
    Metric-->>Scheduler: 返回指标列表
    Scheduler->>Rule: 查询启用规则
    Rule-->>Scheduler: 返回规则列表
    Scheduler->>Scheduler: 匹配规则
    Scheduler->>Alarm: 判断是否已有未关闭告警
    Alarm-->>Scheduler: 返回判断结果
    Scheduler->>Alarm: 创建告警记录
    Alarm->>DB: insert alarm_record
    Scheduler->>Device: 更新设备状态为 ALARM
```

去重规则：

```text
同一个 device_id + rule_id 下，如果存在 UNHANDLED 或 PROCESSING 告警，则不再创建新告警。
```

增强规则：

```text
如果需要记录告警持续过程，可以增加 alarm_count 和 last_trigger_time 字段。
```

### 10.3 告警关闭流程

```mermaid
flowchart TD
    A["用户关闭告警"] --> B["校验权限"]
    B --> C["填写关闭原因"]
    C --> D["更新告警状态为 CLOSED"]
    D --> E["查询该设备是否还有未关闭告警"]
    E --> F{"是否还有未关闭告警"}
    F -- 是 --> G["设备保持 ALARM"]
    F -- 否 --> H["设备恢复 NORMAL"]
    G --> I["记录审计日志"]
    H --> I
```

### 10.4 工单流转流程

```mermaid
flowchart TD
    A["从告警创建工单"] --> B["PENDING_ASSIGN 待派单"]
    B --> C["主管派单"]
    C --> D["PROCESSING 处理中"]
    D --> E["运维人员提交处理结果"]
    E --> F["PENDING_REVIEW 待审核"]
    F --> G{"主管审核"}
    G -- 通过 --> H["CLOSED 已关闭"]
    G -- 驳回 --> D
```

工单规则：

- 一个告警最多关联一个未关闭工单。
- 只有 MANAGER 可以派单和审核。
- ENGINEER 只能处理分配给自己的工单。
- 工单每次状态变化必须写入 `work_order_log`。

## 11. 关键实现细节

### 11.1 统一返回结构

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

分页结构：

```json
{
  "records": [],
  "total": 100,
  "page": 1,
  "size": 10
}
```

### 11.2 全局异常处理

需要处理：

- 参数校验失败
- 登录过期
- 权限不足
- 业务异常
- 数据不存在
- 重复提交
- 系统异常

示例错误码：

```text
200     成功
400     参数错误
401     未登录或 token 失效
403     无权限
404     数据不存在
409     业务冲突，例如重复创建工单
500     系统异常
```

### 11.3 告警规则匹配

支持操作符：

```text
>
>=
<
<=
==
!=
```

匹配逻辑：

```java
boolean match(BigDecimal value, String operator, BigDecimal threshold) {
    int result = value.compareTo(threshold);
    return switch (operator) {
        case ">" -> result > 0;
        case ">=" -> result >= 0;
        case "<" -> result < 0;
        case "<=" -> result <= 0;
        case "==" -> result == 0;
        case "!=" -> result != 0;
        default -> false;
    };
}
```

### 11.4 工单状态校验

不要在 Controller 里直接改状态，必须集中在 Service 里校验。

合法流转：

```text
PENDING_ASSIGN -> PROCESSING
PROCESSING -> PENDING_REVIEW
PENDING_REVIEW -> CLOSED
PENDING_REVIEW -> PROCESSING
PENDING_ASSIGN -> CANCELLED
PROCESSING -> CANCELLED
```

非法流转示例：

```text
PENDING_ASSIGN -> CLOSED
CLOSED -> PROCESSING
CANCELLED -> PROCESSING
```

### 11.5 操作审计 AOP

定义注解：

```java
@AuditLog(module = "设备管理", action = "新增设备")
```

使用位置：

```java
@PostMapping("/devices")
@AuditLog(module = "设备管理", action = "新增设备")
public Result<DeviceVO> create(@RequestBody DeviceCreateDTO dto) {
    return Result.success(deviceService.create(dto));
}
```

脱敏字段：

```text
password
token
authorization
phone
idCard
```

### 11.6 Redis 使用点

初版可以少用 Redis，但建议保留这些能力：

- 登录 token 黑名单，可选
- 首页统计缓存 60 秒
- 告警去重缓存，可选
- 防重复提交锁，可选

告警去重也可以先用数据库查询实现，Redis 作为优化项。

### 11.7 数据初始化

建议准备：

```text
4 个角色
3 到 5 个测试用户
10 个站点
80 到 120 台设备
6 条告警规则
1000 到 10000 条监控数据
30 到 80 条告警记录
20 到 50 条工单
```

演示账号：

```text
admin / 123456
manager / 123456
engineer / 123456
viewer / 123456
```

注意：简历项目演示可以使用简单密码，但 README 里要说明生产环境必须修改。

## 12. 安全设计

### 12.1 登录安全

- 密码使用 BCrypt 加密。
- JWT 设置过期时间。
- 登录失败可以记录日志。
- 前端退出登录后清理 token。

### 12.2 接口安全

- 后端校验权限，不只依赖前端。
- 所有修改类接口校验当前用户身份。
- 工单处理校验是否为 assignee。
- 审核操作校验是否为 MANAGER。

### 12.3 数据安全

- 逻辑删除替代物理删除。
- 操作日志记录关键变更。
- 敏感信息脱敏。
- 查询接口限制分页大小，避免一次查太多数据。

## 13. 性能与扩展设计

### 13.1 查询优化

重点索引：

- `device_metric(device_id, collect_time)`
- `alarm_record(device_id, status)`
- `alarm_record(alarm_level, status, created_at)`
- `work_order(assignee_id, status)`
- `work_order(status, priority)`

### 13.2 首页统计优化

首页数据可以缓存 60 秒：

```text
dashboard:summary
dashboard:alarm_trend:7d
dashboard:device_status
```

### 13.3 监控数据增长处理

初版：

- 保留最近 30 天明细。
- 定时清理旧数据。

增强版：

- 按月分表。
- 明细数据归档。
- 按小时或按天聚合指标。

## 14. 部署设计

### 14.1 Docker Compose 服务

```text
frontend     Vue 构建后的静态文件，由 Nginx 提供
backend      Spring Boot 服务
mysql        MySQL 数据库
redis        Redis 缓存
```

### 14.2 端口规划

```text
80      Nginx 前端入口
8080    Spring Boot API
3306    MySQL
6379    Redis
```

### 14.3 环境变量

```text
MYSQL_HOST
MYSQL_PORT
MYSQL_DATABASE
MYSQL_USERNAME
MYSQL_PASSWORD
REDIS_HOST
REDIS_PORT
JWT_SECRET
```

### 14.4 Nginx 反向代理

```text
/api/  -> backend:8080
/      -> 前端静态资源
```

## 15. 开发里程碑

### 第 1 阶段：基础框架

目标：项目能跑起来，前后端打通。

任务：

- 初始化 Spring Boot 项目
- 初始化 Vue3 项目
- 配置 MySQL 和 Redis
- 实现统一返回和异常处理
- 实现 Swagger 或 Knife4j
- 实现 `/health` 接口
- 前端完成登录页和后台 Layout

交付物：

- 后端启动成功
- 前端启动成功
- 前端能请求后端健康检查接口

### 第 2 阶段：权限系统

目标：完成企业后台基础权限。

任务：

- 用户表、角色表、权限表
- 登录接口
- JWT 生成和校验
- Spring Security 配置
- 前端路由守卫
- 菜单权限
- 测试账号初始化

交付物：

- 不同角色登录后看到不同菜单
- 无权限访问接口返回 403

### 第 3 阶段：资产管理

目标：完成站点和设备管理。

任务：

- 站点 CRUD
- 设备 CRUD
- 设备详情页
- 设备筛选查询
- 逻辑删除
- 数据初始化

交付物：

- 可以管理站点和设备
- 设备详情能查看基础信息

### 第 4 阶段：监控与告警

目标：系统自动生成数据并产生告警。

任务：

- 监控数据表
- 模拟指标生成任务
- 告警规则 CRUD
- 告警扫描任务
- 告警去重
- 告警记录查询
- 告警关闭

交付物：

- 系统能自动产生监控数据
- 超阈值后自动生成告警
- 告警关闭后设备状态正确恢复

### 第 5 阶段：工单系统

目标：完成告警到工单的闭环。

任务：

- 工单表
- 工单流转日志表
- 从告警创建工单
- 派单
- 处理
- 审核
- 驳回
- 关闭
- 状态机校验

交付物：

- 告警可以转为工单
- 工单可完整流转
- 工单详情展示时间线

### 第 6 阶段：看板与审计

目标：提升项目展示效果和企业感。

任务：

- 首页统计接口
- ECharts 图表
- 操作审计注解
- 操作日志查询
- 首页缓存

交付物：

- 首页有完整数据看板
- 关键操作能查到审计日志

### 第 7 阶段：部署与文档

目标：让项目可运行、可演示、可写进简历。

任务：

- Dockerfile
- docker-compose.yml
- Nginx 配置
- 初始化 SQL
- README
- 接口文档
- 项目截图
- 演示视频
- 简历描述

交付物：

- 一条命令启动项目
- README 能指导别人运行
- 有截图和演示数据

### 第 8 阶段：AI 知识库，可选

目标：作为加分项，不影响主流程。

任务：

- 上传运维文档
- 文档切片
- 检索问答
- 返回引用来源
- 在告警详情页提供故障处理建议

交付物：

- 可以针对告警查询处理建议
- 回答包含引用来源

## 16. 测试方案

### 16.1 后端测试

重点测试：

- 登录成功和失败
- 权限不足返回 403
- 设备编号唯一
- 告警规则匹配
- 告警去重
- 告警关闭后的设备状态恢复
- 工单状态流转
- 一个告警不能重复创建未关闭工单

### 16.2 前端测试

重点验证：

- 登录态失效后跳转登录页
- 不同角色菜单不同
- 表格筛选和分页正常
- 表单校验正常
- 图表在无数据时有空状态
- 移动端或窄屏不严重错位

### 16.3 联调测试

核心链路：

```text
新增站点 -> 新增设备 -> 生成监控数据 -> 触发告警 -> 创建工单 -> 派单 -> 处理 -> 审核关闭 -> 查看审计日志 -> 首页统计更新
```

## 17. 简历写法

项目名称：

```text
企业级设备运维与智能告警平台
```

简历描述：

```text
开发面向央国企设备运维场景的智能告警平台，支持设备资产台账、监控数据采集、告警规则配置、故障工单流转、可视化看板与操作审计。

基于 Spring Boot、Vue3、MySQL、Redis 实现前后端分离系统，设计 RBAC 权限模型和 JWT 登录认证，支持管理员、主管、运维人员、只读用户等多角色访问控制。

设计定时告警扫描任务，根据设备实时指标与阈值规则自动生成告警，并通过数据库状态校验避免重复告警。

实现工单全流程管理，支持派单、处理、审核、驳回、关闭，并记录工单流转日志，保证故障处理过程可追溯。

使用 ECharts 构建设备状态、告警趋势、工单处理效率等数据看板，并通过 Docker Compose 完成前后端、MySQL、Redis 一体化部署。
```

如果做了 AI 模块，可以加：

```text
扩展 AI 运维知识库模块，支持上传运维手册并基于检索增强生成故障处理建议，在告警详情页辅助运维人员快速定位处理方案。
```

## 18. 面试可讲亮点

可以重点讲这些问题：

1. 为什么选择设备运维场景？
   - 因为央国企有大量设备、站点、巡检、工单、审计、报表需求，贴近真实业务。

2. 如何避免重复告警？
   - 同一个设备和同一条规则下，如果存在未关闭告警，就不再重复创建。

3. 关闭告警后设备状态怎么恢复？
   - 关闭后查询该设备是否还有未关闭告警，没有才恢复正常。

4. 工单状态如何保证不乱？
   - 通过状态机限制合法流转，所有状态变更集中在 Service 层。

5. 权限是怎么做的？
   - 前端控制菜单和按钮，后端使用 Spring Security 校验接口权限。

6. 操作审计怎么实现？
   - 使用 AOP 和自定义注解记录关键操作，并对敏感字段脱敏。

7. 数据量大了怎么办？
   - 高频查询字段加索引，首页统计做缓存，监控数据按时间清理或归档。

8. 项目怎么部署？
   - 使用 Docker Compose 编排前端、后端、MySQL、Redis，Nginx 做静态资源服务和 API 反向代理。

## 19. 推荐优先级

必须做：

- 登录与权限
- 站点管理
- 设备管理
- 监控数据模拟
- 告警规则
- 告警记录
- 工单流转
- 首页看板
- 操作审计
- README 和部署文档

有时间再做：

- Redis 缓存优化
- AI 运维知识库
- 数据导出
- 消息通知
- 指标数据归档
- 单元测试和接口测试

不建议初期做：

- 复杂微服务拆分
- Kubernetes 部署
- 过度复杂的大模型 Agent
- 真实硬件接入
- 太复杂的流程引擎

## 20. 最终结论

这个项目的核心不是做一个页面很多的后台，而是做出一条完整、可信的业务闭环：

```text
设备资产 -> 监控数据 -> 告警规则 -> 告警记录 -> 工单处理 -> 审计追踪 -> 数据看板
```

只要这条链路完整，再加上权限、安全、部署和文档，就已经足够作为央国企计算机相关实习的主项目。AI 模块可以作为锦上添花，不要替代主业务系统。
