# 企业级设备运维与智能告警平台：面试讲解指南

本文件用于项目面试复习，内容以当前实现为准，并明确区分已实现能力与后续优化方向。

---

## 1. 项目一句话介绍

这是一个面向企业设备运维场景的全栈平台，围绕“**设备监控 -> 自动告警 -> 工单处理 -> 审核关闭 -> 设备状态恢复**”构建设备运维闭环；同时扩展 AI 运维知识库，为告警提供基于维修手册的处理建议和引用来源。

项目仓库：[ops-platform-technical](https://github.com/Asparetire/ops-platform-technical)

## 2. 面试开场

### 30 秒版本

我做的是一个企业设备运维与智能告警平台，采用 Vue 3 和 Spring Boot 前后端分离架构。系统覆盖设备资产、监控指标、告警规则、故障工单、数据看板和操作审计，并实现了告警到工单再到设备状态恢复的完整闭环。还扩展了基于 FastAPI、ChromaDB 和本地向量模型的 AI 运维知识库，可在告警详情中提供带引用来源的处理建议。

### 1 分钟版本

我做的是一个面向企业设备运维场景的平台，核心业务是管理设备资产、模拟监控指标、通过规则自动产生告警，再将告警流转为工单，最后通过审核关闭告警并恢复设备状态。

后端使用 Spring Boot、MyBatis-Plus、Spring Security 和 JWT，基于 RBAC 设计了 4 类角色和 26 项接口权限。业务上重点处理了告警重复生成、工单非法流转、重复创建工单以及告警与设备状态不一致的问题。

例如，同一设备同一告警规则在未关闭前不会重复生成告警；工单审核通过后会自动关闭关联告警，并检查设备是否还有其他活动告警，只有没有活动告警时才恢复设备为正常状态。

此外，我增加了 AI 运维知识库：上传 PDF、Markdown 或 TXT 维修手册后，系统会解析、切片、向量化并写入 ChromaDB；提问或查看告警时可以检索相关手册内容，并通过 OpenAI 兼容接口或 Claude 接口生成处理建议和引用来源。

---

## 3. 系统整体架构

```mermaid
flowchart LR
    U["运维人员"] --> FE["Vue 3 前端"]
    FE --> NG["Nginx"]
    NG --> BE["Spring Boot 模块化单体"]
    BE --> MYSQL["MySQL 8"]
    BE --> REDIS["Redis 7"]
    BE --> KAFKA["Kafka 3.9 / KRaft"]
    BE --> MINIO["MinIO 对象存储"]
    BE --> SCH["定时任务：指标模拟 / 告警扫描"]
    BE --> AI["FastAPI AI 知识库"]
    AI --> EMB["BGE 本地向量模型"]
    AI --> VDB["ChromaDB 向量库"]
    AI --> LLM["OpenAI 兼容接口 / Claude API"]
```

### 架构定位

项目核心运维业务采用**模块化单体**，而不是一开始拆成多个微服务。设备、告警、工单和审计之间存在强业务关联，例如工单审核通过后，需要同时更新工单状态、关闭告警、检查设备活动告警数量并恢复设备状态。模块化单体可以使用本地事务保证一致性，开发和部署成本也更低。

AI 知识库是独立辅助服务，因为文档解析、向量化、检索和大模型调用在 Python 生态中更成熟。它不承担核心交易状态，因此独立部署不会破坏核心业务一致性。

### 推荐表达

> 我没有为了“看起来像微服务”而拆分所有模块。当前业务规模下，核心运维流程使用模块化单体更适合保证事务一致性；AI 知识库则作为独立辅助服务，以便利用 Python 的 RAG 生态。未来当指标接入量和告警计算压力明显上升时，再将指标采集和告警计算拆成异步服务，并引入消息队列解耦。

---

## 4. 技术栈与职责

| 层级 | 技术 | 作用 |
| --- | --- | --- |
| 前端 | Vue 3、Vite、TypeScript、Element Plus、Pinia、ECharts | 管理后台、权限菜单、表格表单、数据可视化 |
| 后端 | Java 17、Spring Boot 3、MyBatis-Plus | 核心业务、REST API、事务控制、数据持久化 |
| 安全 | Spring Security、JWT、BCrypt | 登录认证、接口授权、密码加密 |
| 数据库 | MySQL 8 | 设备、指标、告警、工单、权限、审计数据 |
| 缓存与协调 | Redis 7 | 看板缓存、分布式锁、Kafka 消费幂等 |
| 消息中间件 | Kafka 3.9 | 领域事件异步解耦、缓存失效通知 |
| 对象存储 | MinIO | 维修手册原件持久化与下载 |
| 定时任务 | Spring Scheduler | 指标模拟生成、告警规则扫描 |
| AI 服务 | FastAPI、sentence-transformers、ChromaDB、httpx | 文档解析、向量检索、RAG 问答、LLM Provider 适配 |
| 部署 | Docker Compose、Nginx | 一键编排多个容器、前端静态资源和反向代理 |

---

## 5. 后端分层设计

```text
controller  接口层：接收参数、权限注解、返回统一响应
service     业务层：状态机、幂等、闭环联动、事务控制
mapper      持久层：MyBatis-Plus BaseMapper + 自定义 SQL
entity      数据库实体对象
dto         接口请求参数与参数校验
vo          面向前端的展示对象
config      安全、MyBatis-Plus、Redis、OpenAPI、HTTP 客户端配置
aspect      操作审计、敏感字段脱敏
scheduler   指标模拟、告警扫描任务
```

`Entity` 对应数据库表，`DTO` 接收和校验接口入参，`VO` 面向前端输出。这样避免前端直接操作实体，并可以在 VO 中组合设备名称、规则名称、处理人名称等展示字段。

| 模块 | 主要职责 |
| --- | --- |
| `auth / user` | 登录、JWT、RBAC、用户角色权限 |
| `site` / `device` | 站点和设备资产管理 |
| `metric` | 监控数据查询与模拟生成 |
| `alarm` | 告警规则、告警扫描、告警处理与关闭 |
| `workorder` | 创建工单、派单、提交结果、审核、流转日志 |
| `dashboard` | 设备、告警、工单统计看板 |
| `audit` | 关键操作记录、敏感字段脱敏 |
| `knowledge` | 调用 FastAPI 知识库服务，提供文档和问答接口 |

---

## 6. 数据库与索引设计

项目共有 13 张核心表。

### 权限相关表

`sys_user`、`sys_role`、`sys_permission`、`sys_user_role`、`sys_role_permission` 构成标准 RBAC：

```text
用户 --多对多--> 角色 --多对多--> 权限
```

角色包括 `ADMIN`、`MANAGER`、`ENGINEER`、`VIEWER`。权限采用 `模块:动作` 编码，例如 `device:list`、`alarm:record:handle`、`workorder:audit`、`knowledge:query`。

### 运维业务与审计表

`device_site`、`device_asset`、`device_metric`、`alarm_rule`、`alarm_record`、`work_order`、`work_order_log` 和 `sys_operation_log` 分别保存站点、设备、监控明细、规则、告警、工单、工单日志与审计日志。

### 组合索引

- 告警去重：`rule_id + device_id + status`
- 查询设备活动告警：`device_id + status`
- 告警筛选和趋势：`alarm_level + status + created_at`
- 工单状态列表：`status + priority`
- 工单处理人查询：`assignee_id + status`
- 工单关联告警：`alarm_id`

> 监控数据、告警记录和操作日志属于持续增长的数据，所以我优先围绕实际查询条件设计组合索引。后续如果数据量进一步增大，监控明细可以按月归档或分表，审计日志也可以按时间做冷热分离。

---

## 7. 核心业务闭环

```mermaid
stateDiagram-v2
    [*] --> NORMAL
    NORMAL --> ALARM: 指标超过阈值
    ALARM --> PROCESSING: 从告警创建工单
    PROCESSING --> CLOSED: 工单审核通过
    CLOSED --> NORMAL: 无其他活动告警
```

### 指标生成与告警扫描

系统通过定时任务生成或模拟 `cpu_usage`、`temperature`、`voltage`、`packet_loss`、`memory_usage`、`disk_usage` 等指标。

告警规则由“设备类型 + 指标类型 + 运算符 + 阈值 + 告警等级”组成，支持 `>`、`>=`、`<`、`<=`、`==`、`!=` 六类比较操作。

告警扫描流程：

1. 获取启用中的告警规则。
2. 找到符合设备类型的设备。
3. 读取设备对应指标的最新值。
4. 用运算符枚举比较指标值与阈值。
5. 先检查是否已有活动告警。
6. 没有才创建告警，同时将设备状态更新为 `ALARM`。

### 告警去重

去重条件是：`device_id + rule_id + status IN (UNHANDLED, PROCESSING)`。

设计原因是同一设备可以同时有 CPU 高、温度高等不同故障，不能只按设备去重；但相同规则持续触发时，不能每轮扫描都生成一条新告警。

> 告警去重的粒度是“设备 + 告警规则 + 活动状态”。同一设备可以有多类故障，但同一故障在未恢复前只保留一条活动告警，避免告警风暴。

### 业务编号

告警和工单编号分别采用 `ALM-yyyyMMddHHmmss-6位随机数` 与 `WO-yyyyMMddHHmmss-6位随机数`，数据库唯一索引作最终兜底。

> 随机后缀用于降低同秒并发下的撞号概率，数据库唯一索引作为最终兜底。若进入高并发或多实例部署，我会升级为雪花 ID、号段模式或数据库序列，并对唯一冲突增加有限重试。

---

## 8. 工单状态机、幂等与闭环联动

### 工单状态机

```text
PENDING_ASSIGN  待派单
PROCESSING      处理中
PENDING_REVIEW  待审核
CLOSED          已关闭
CANCELLED       已取消
```

合法流转：待派单可到处理中或已取消；处理中可到待审核或已取消；待审核可审核通过到已关闭，也可驳回回到处理中；已关闭和已取消不可继续流转。

状态机校验放在 Service 层，而不是前端。前端隐藏按钮不能阻止用户手动构造 HTTP 请求。

> 我将状态机校验放在 Service 层，保证任何接口调用都会经过合法性校验。即使用户手动构造请求，也无法把工单从处理中直接改为已关闭。

### 告警转工单幂等

创建工单前查询该告警是否存在状态不为 `CLOSED` 或 `CANCELLED` 的工单。如果存在，返回 409 业务冲突。已关闭告警不能创建新工单；从告警创建工单后，告警自动变为 `PROCESSING`；工程师提交处理结果时，还会验证当前用户是否为工单处理人。

### 告警与工单闭环

```mermaid
sequenceDiagram
    participant A as 告警
    participant W as 工单
    participant E as 工程师
    participant M as 主管
    participant D as 设备
    A->>W: 从告警创建工单
    A->>A: 状态变为 PROCESSING
    W->>E: 主管派单
    E->>W: 提交处理结果
    M->>W: 审核通过
    W->>W: 状态变为 CLOSED
    W->>A: 自动关闭关联告警
    A->>D: 检查是否仍有活动告警
    D->>D: 无活动告警时恢复 NORMAL
```

关闭一条告警时，系统不会直接把设备改成正常，而是先查询该设备是否还有 `UNHANDLED` 或 `PROCESSING` 告警。只有活动告警数量为 0 时，设备才恢复 `NORMAL`。

> 我没有把“关闭一条告警”等同于“设备恢复正常”。设备可能同时有多条活动告警，所以关闭后还要检查活动告警数量，只有数量为 0 才恢复设备状态。

---

## 9. 认证、权限和审计

### JWT + RBAC

```mermaid
sequenceDiagram
    participant U as 用户
    participant FE as Vue 前端
    participant BE as Spring Boot
    participant DB as MySQL
    U->>FE: 输入用户名和密码
    FE->>BE: POST /api/auth/login
    BE->>DB: 查询用户、角色、权限
    BE->>BE: BCrypt 校验密码
    BE-->>FE: 返回 JWT
    FE->>BE: 携带 Bearer Token 请求接口
    BE->>BE: JWT Filter 解析 Token
    BE->>BE: @PreAuthorize 校验权限
```

实现要点：密码使用 BCrypt 哈希保存；请求头携带 `Authorization: Bearer <token>`；`JwtAuthenticationFilter` 解析 Token 并写入 `SecurityContext`；`CustomUserDetailsService` 加载用户、角色和权限；Controller 使用 `@PreAuthorize` 做接口级鉴权。

前端路由守卫和菜单过滤只是体验优化，后端才是最终安全边界。

### 操作审计

通过自定义 `@AuditLog` 注解和 AOP 切面记录创建、派发、审核工单，处理和关闭告警，上传和删除知识库文档等关键操作。

审计记录包括操作人、模块、动作、请求方式、请求路径、参数摘要、执行状态、异常信息和客户端 IP。参数落库前会脱敏，例如 `password`、`token`、`authorization`、`phone`、`idCard` 等字段。

> 审计日志不能把请求参数原样写入数据库，否则密码、Token 和手机号会造成二次泄露。因此我在 AOP 切面中对参数序列化后进行敏感字段脱敏，再异步写入审计表。

---

## 10. 数据看板与 Redis 的准确说法

前端使用 ECharts 展示设备总数、正常数、告警数、维修数、近 7 天告警趋势、设备状态分布、设备类型分布、工单状态分布和站点告警排行。

看板的 6 类统计结果采用 Spring Cache + Redis 缓存，TTL 为 60 秒。第一次请求回源 MySQL，后续请求直接读 Redis。告警、工单和知识文档发生变化时，业务事务先写 Outbox，Relay 将领域事件投递到 Kafka，消费者收到事件后主动清理看板缓存。

为避免多实例重复扫描告警，定时任务使用 Redis `SET NX` 获取带过期时间的分布式锁，并通过 Lua 脚本“比较 token 后删除”避免误删其他实例的锁。从告警创建工单也按告警 ID 加锁。Redis 不可用时系统退化到 MySQL 生成列唯一约束，数据库是最终一致性防线。

> 我没有把所有接口都塞进 Redis，只缓存读多写少、计算成本较高的看板统计。缓存一致性采用“Kafka 事件主动失效 + 60 秒 TTL 兜底”，既降低数据库压力，也避免长期脏数据。

### Kafka Transactional Outbox 如何保证可靠性

```mermaid
sequenceDiagram
    participant S as Service 事务
    participant DB as MySQL
    participant R as Outbox Relay
    participant K as Kafka
    participant C as Consumer
    participant Redis as Redis

    S->>DB: 更新告警/工单 + 插入 event_outbox
    DB-->>S: 同一事务提交
    R->>DB: 查询 PENDING/RETRY 事件
    R->>K: 按 aggregateId 投递
    K-->>R: ACK
    R->>DB: 标记 SENT
    K->>C: 至少一次消费
    C->>Redis: SET NX eventId（7 天）
    C->>Redis: 清理看板缓存
```

不能在数据库事务中简单地“先更新 MySQL，再直接发 Kafka”，因为数据库提交和消息发送属于两个系统，任一阶段失败都会出现不一致。项目采用 Transactional Outbox：业务数据和事件记录在同一个 MySQL 事务中提交，Relay 再异步投递；失败事件按退避时间重试，连续失败 10 次标记为 `DEAD`。Kafka 是至少一次投递，所以消费者用事件 ID 在 Redis 中做幂等。

> Outbox 解决的是“业务数据已提交但消息丢失”的双写问题；它不等于绝对的 exactly-once。系统按 at-least-once 设计，依靠消费者幂等获得业务上的 effectively-once。

---

## 11. AI 运维知识库

### 功能定位

根据上传的维修手册、故障处理文档和运维规范，为运维人员提供故障处理建议和引用来源。AI 是辅助决策能力，不会自动执行维修或自动关闭告警。

### RAG 流程

```mermaid
flowchart LR
    A["上传 PDF / Markdown / TXT"] --> O["MinIO 保存原件"]
    A --> B["FastAPI 文档解析"]
    O --> M["MySQL 保存文档元数据"]
    B --> C["递归文本切片"]
    C --> D["BGE 中文向量化"]
    D --> E["ChromaDB 持久化"]
    Q["用户问题 / 告警上下文"] --> F["Top-K 向量检索"]
    E --> F
    F --> G["OpenAI / Claude 生成答案"]
    G --> H["回答 + 引用来源"]
```

支持 PDF、Markdown、TXT 文档。Java 后端先将原件写入 MinIO，再调用 FastAPI 解析、清洗、递归切片并生成向量，ChromaDB 保存向量索引，MySQL 保存文档 ID、对象键、文件大小和切片数。任一步骤失败会补偿删除已上传对象或向量索引。

### 本地 Embedding 与双 Provider

Embedding 使用本地 `BAAI/bge-small-zh-v1.5`。它对中文检索友好，且不绑定 Chat 大模型供应商；切换 OpenAI、DeepSeek、通义千问或 Claude 时不需要重建向量库。

| Provider | 接口形式 | 适用范围 |
| --- | --- | --- |
| OpenAI Compatible | `/chat/completions` | OpenAI、DeepSeek、通义千问等兼容接口 |
| Claude Provider | Anthropic Messages API | Claude 模型 |

> OpenAI 和 Claude 的 Chat API 规范不同，且 Claude 不提供通用 embedding API，因此我把向量检索和回答生成解耦。Embedding 统一使用本地 BGE 模型，Provider 层只负责调用不同厂商的 Chat API。切换模型供应商时不需要重建向量库。

### 降级策略与告警建议

外部 LLM API Key 未配置或模型服务不可用时，系统仍会返回 Top-K 检索片段和引用来源。正常模式为“检索片段 -> LLM 生成总结 -> 回答和引用”，降级模式为“检索片段 -> 直接返回片段和引用”。

告警详情请求 AI 建议时，后端会组装设备名称、设备类型、告警等级、规则、指标值和告警内容作为上下文，再交给知识库服务检索，前端以抽屉形式展示处理建议和引用片段。

---

## 12. Docker 部署

Docker Compose 编排 7 个容器：

```text
ops-mysql
ops-redis
ops-kafka
ops-minio
ops-backend
ops-frontend
ops-ai-knowledge
```

服务链路：

```text
浏览器 -> Nginx:80 -> Spring Boot:8080
Spring Boot -> MySQL / Redis / Kafka / MinIO
Spring Boot -> ai-knowledge:8001
ai-knowledge -> ChromaDB / 本地 Embedding / 外部 LLM API
```

敏感配置通过 `.env` 注入，例如 `OPENAI_API_KEY`、`CLAUDE_API_KEY`、`JWT_SECRET`、`MYSQL_PASSWORD`。`.env.example` 可提交，真实 `.env` 不提交到 Git。

---

## 13. 测试与验证

### 已覆盖测试

18 项纯单元测试覆盖告警运算符比较逻辑、工单状态机合法和非法流转、业务编号格式与批量唯一性，以及 Kafka 领域事件 JSON 往返序列化。

### Docker 端到端验证

已验证：登录 -> 创建告警工单 -> 告警自动变为处理中 -> 重复创建被 409 拦截 -> 派单 -> 仅处理人可提交结果，其他用户被 403 拦截 -> 审核通过 -> 工单关闭 -> 关联告警自动关闭 -> 无活动告警时设备恢复 NORMAL。

AI 模块已验证：上传维修手册 -> 文档切片 -> 本地向量化 -> ChromaDB 存储 -> 检索问答返回相关片段和引用 -> 告警 AI 建议接口可调用。

---

## 14. 高频面试题

### 为什么不把告警和工单拆成微服务？

> 当前业务规模下，告警、工单和设备状态之间存在强一致性要求。模块化单体配合本地事务更容易保证一致性，也降低了开发部署复杂度。未来如果指标接入和告警计算压力提升，会优先拆分指标采集和告警计算，并引入消息队列。

### 如何防止告警风暴？

> 通过 `device_id + rule_id + active status` 判断是否已有活动告警。同一个设备的同一告警规则未关闭前不再重复创建，但不同规则仍可以并存，避免丢失不同类型故障。

### 为什么审核通过才关闭告警？

> 工程师提交处理结果只代表处理动作完成，未必真的修复；主管审核通过后才表示结果被确认。因此把关闭告警放到审核通过阶段，状态语义更严谨。

### 前端隐藏菜单是否等于权限控制？

> 不等于。前端菜单过滤只是用户体验，真正的安全边界在 Spring Security 和 `@PreAuthorize`。手动请求没有权限的接口仍然会被后端拒绝。

### RAG 如何减少幻觉？

> 限定模型只能基于检索到的维修手册片段回答，并返回引用片段让使用者追溯依据。AI 只作为辅助建议，不自动执行设备操作或关闭告警；外部模型不可用时系统降级为直接返回检索片段。

### 项目目前有哪些不足？

> 监控指标目前是模拟生成，生产环境还需要接入 Prometheus、SNMP、MQTT 或设备网关；监控明细需要分表或归档；Outbox 需要补充后台重放和告警机制；测试可以增加 MockMvc、Testcontainers 和 Kafka/MinIO 集成测试；AI 文档还可以增加版本控制、权限隔离和重排序模型。

---

## 15. 面试中不要夸大的内容

- 不要说“已经是完整微服务架构”，应说“模块化单体 + 独立 AI 辅助服务”。
- 不要说“Redis 已缓存所有接口”，实际只缓存 6 类看板统计，并由 Kafka 事件失效。
- 不要说“随机编号绝对不会冲突”，应说明数据库唯一索引兜底，高并发可换雪花 ID 或号段。
- 不要说“AI 自动解决故障”，应说明 AI 提供基于手册的辅助建议和引用来源。
- 不要说“训练了大模型”，项目实现的是 RAG 检索增强，不涉及模型训练。
- 不要说“LLM 必然可用”，真实 API Key 未配置时系统会走检索降级模式。

---

## 16. 面试前复习清单

- [ ] 项目解决什么业务问题？
- [ ] 为什么选择模块化单体 + AI 辅助服务？
- [ ] RBAC 表结构和 JWT 请求流程是什么？
- [ ] 告警如何扫描、去重和恢复设备状态？
- [ ] 工单状态机有哪些状态，为什么放在 Service 层？
- [ ] 如何保证从告警创建工单不重复？
- [ ] 审计日志为何要脱敏？
- [ ] AI 知识库的文档处理、向量检索和引用返回流程是什么？
- [ ] OpenAI 和 Claude 如何通过 Provider 抽象适配？
- [ ] Docker Compose 中有哪些服务，服务之间如何通信？
- [ ] 项目目前有哪些不足，下一步如何改进？

掌握这些内容后，这个项目就不仅是“做过一个后台管理系统”，而是能完整说明业务闭环、系统设计、安全控制、工程质量和 AI 扩展能力的项目。
