# 企业级设备运维与智能告警平台

面向央国企设备运维场景,构建设备资产管理、监控数据接入、智能告警、故障工单流转、数据看板、操作审计与 AI 运维知识库一体化平台。

## 业务闭环

```
设备资产 -> 监控数据 -> 告警规则 -> 告警记录 -> 工单处理 -> 操作审计 -> 数据看板
                                                  ↓
                                            AI 知识库(RAG)
```

## 技术栈

- **后端**:Java 17、Spring Boot 3.x、Spring Security、JWT、MyBatis-Plus、MySQL 8、Redis 7、Spring Kafka、MinIO SDK、Spring Scheduler、Knife4j
- **前端**:Vue 3、Vite、TypeScript、Element Plus、Pinia、Vue Router、Axios、ECharts
- **AI 服务**:Python 3.11、FastAPI、sentence-transformers (BAAI/bge-small-zh-v1.5)、ChromaDB、httpx
- **LLM 提供方**:OpenAI 兼容(覆盖 OpenAI / DeepSeek / 通义千问)、Anthropic Claude
- **部署**:Docker、Docker Compose、Nginx

## 仓库结构

```
.
├── backend/ops-platform-backend      # Spring Boot 后端
├── frontend/ops-platform-frontend    # Vue3 前端
├── ai-knowledge-service               # Python FastAPI RAG 服务
│   ├── main.py                        # FastAPI 路由
│   ├── providers/                     # LLM Provider 抽象(OpenAI / Claude)
│   ├── embedding.py                   # sentence-transformers 封装
│   ├── document_store.py              # ChromaDB 向量库
│   ├── parser.py                      # PDF/MD/TXT 解析 + 递归切片
│   └── sample-data/                   # 演示用设备维修手册
├── deploy
│   ├── docker-compose.db.yml         # 开发依赖:MySQL + Redis + Kafka + MinIO
│   ├── docker-compose.full.yml       # 完整部署:7 个服务一键编排
│   ├── nginx.conf
│   └── mysql/init                    # 数据库初始化脚本
│       ├── 01-schema.sql
│       ├── 02-data.sql
│       └── 03-middleware.sql         # Outbox、知识文档元数据与并发唯一约束
├── docs                              # 设计文档
├── scripts
├── .gitignore
├── .env.example
└── README.md
```

## 本地开发

### 1. 启动基础设施

```bash
docker compose -f deploy/docker-compose.db.yml up -d
```

首次启动会自动执行 `deploy/mysql/init/` 下的建表与演示数据脚本。

基础设施地址：MySQL `3306`、Redis `6379`、Kafka `9092`、MinIO API `9000`、MinIO Console <http://localhost:9001>。

已有 MySQL 数据卷不会重复执行初始化脚本，升级 v0.4.0 时需执行：

```bash
docker exec ops-mysql mysql -uops_user -pops_pass ops_platform \
  -e "source /docker-entrypoint-initdb.d/03-middleware.sql"
```

### 2. 启动后端

```bash
cd backend/ops-platform-backend
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

后端地址:<http://localhost:8080>
接口文档:<http://localhost:8080/doc.html>

### 3. 启动前端

```bash
cd frontend/ops-platform-frontend
npm install
npm run dev
```

前端地址:<http://localhost:5173>

### 4. 演示账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | 123456 | 系统管理员 |
| manager | 123456 | 运维主管 |
| engineer | 123456 | 运维工程师 |
| viewer | 123456 | 只读用户 |

> 演示账号首次随后端启动自动创建。生产环境务必修改密码。

## 完整部署(Docker Compose)

```bash
cp .env.example .env   # 按需修改
docker compose -f deploy/docker-compose.full.yml up -d --build
```

访问 <http://localhost> 即可使用完整系统；MinIO 管理台位于 <http://localhost:9001>。

## 核心模块

| 模块 | 说明 |
| --- | --- |
| 登录与权限 | JWT + RBAC,4 角色,26 权限,接口级权限控制 |
| 站点管理 | 机房/变电站/基站等站点台账 |
| 设备资产管理 | 设备 CRUD、分页筛选、逻辑删除、详情 |
| 监控数据 | 模拟采集 6 类指标,定时生成 |
| 告警规则 | 按设备类型 + 指标 + 阈值配置,支持启停 |
| 告警记录 | 自动扫描触发、去重、处理、关闭、设备状态恢复 |
| 工单流转 | 状态机校验,派单/处理/审核/驳回/取消,流转日志 |
| 首页看板 | ECharts + Redis Cache,设备/告警/工单统计与趋势 |
| 操作审计 | AOP 注解 + 切面,敏感字段脱敏 |
| AI 知识库 | MinIO 原件 + MySQL 元数据 + ChromaDB 向量索引,RAG 问答与告警 AI 建议 |

## AI 知识库配置

AI 服务支持两套 LLM Provider,通过环境变量 `LLM_PROVIDER` 切换:

| Provider | 覆盖 | 配置环境变量 |
| --- | --- | --- |
| `openai`(默认) | OpenAI / DeepSeek / 通义千问 OpenAI 兼容模式 | `OPENAI_API_KEY`、`OPENAI_BASE_URL`、`OPENAI_MODEL` |
| `claude` | Anthropic Claude 4.x | `CLAUDE_API_KEY`、`CLAUDE_MODEL` |

- **向量化**:统一使用本地 `BAAI/bge-small-zh-v1.5` 模型,与 chat provider 解耦,切换 chat 不影响检索
- **降级**:LLM 未配置 key 时,`/api/knowledge/ask` 仍返回检索到的切片(无生成),保证功能可用
- **国内下载加速**:`HF_ENDPOINT=https://hf-mirror.com` 已在 Dockerfile 中预设

详细配置见 `.env.example`。

## 关键设计

- **告警去重**:同一 `device_id + rule_id` 下存在未关闭告警时,不重复创建
- **设备状态恢复**:关闭告警后检查该设备是否还有未关闭告警,无则恢复 NORMAL
- **工单状态机**:所有状态变更集中在 Service 层校验,拒绝非法流转
- **幂等**:一个告警最多关联一个未关闭工单
- **Redis**:看板 Cache Aside 缓存、告警扫描分布式锁、告警转工单并发锁、Kafka 消费幂等
- **Kafka**:业务事务写 Outbox,定时 Relay 可靠投递领域事件,消费者异步刷新看板缓存
- **MinIO**:保存维修手册原文件,支持权限校验后的下载和删除;向量库仅保存检索索引
- **并发兜底**:Redis 不可用时退化到 MySQL 生成列唯一约束,防止活动告警/工单重复
- **审计脱敏**:对 password/token/phone 等字段脱敏后落库

详见 `docs/technical-design.md` 与 `docs/development-plan.md`。

## 文档

- [技术方案](docs/technical-design.md)
- [开发流程与版本规划](docs/development-plan.md)
- [数据库设计](docs/database-design.md)
- [接口设计](docs/api-design.md)
- [面试讲解指南](docs/interview-guide.md)

## 版本

当前版本:v0.4.0

### 变更记录

- **v0.4.0** — Java 中间件与可靠事件架构
  - Redis 缓存 6 类看板数据,通过 Kafka 领域事件主动失效并保留 60 秒 TTL 兜底
  - Redis `SET NX + Lua` 实现告警扫描和告警转工单分布式锁,Redis 故障时由数据库唯一约束兜底
  - Kafka 3.9 KRaft + Transactional Outbox,可靠投递告警、工单和知识文档领域事件
  - MinIO 保存知识库原件,MySQL 保存文档元数据,ChromaDB 专注向量索引,新增文档下载
  - Docker Compose 扩展为 MySQL、Redis、Kafka、MinIO、Spring Boot、FastAPI、Vue/Nginx 7 个服务
  - 新增 Kafka 领域事件序列化测试,后端测试总数扩展为 18 项;前后端生产构建通过

- **v0.3.0** — AI 运维知识库模块
  - 新增 Python FastAPI 微服务 (`ai-knowledge-service`):PDF/MD/TXT 上传 → 递归切片 → embedding → ChromaDB 检索
  - 双 LLM Provider:OpenAI 兼容 + Anthropic Claude,通过 `LLM_PROVIDER` 环境变量切换
  - 向量化统一本地 `BAAI/bge-small-zh-v1.5`,与 chat provider 解耦
  - Java 后端新增 `knowledge` 模块代理 Python 服务,告警详情接入「AI 故障处理建议」端点
  - 前端新增 AI 知识库页面(上传/列表/问答/引用来源)与告警记录 AI 建议抽屉
  - RBAC 新增 `knowledge:manage` / `knowledge:query` 两个权限
- **v0.2.0** — 告警与工单状态联动修复
  - 告警/工单编号追加 6 位随机后缀,消除秒级唯一索引冲突
  - 禁止已关闭告警创建工单;工单创建后告警自动置处理中
  - 工单审核通过自动关闭关联告警,补全「告警->工单->告警关闭->设备恢复」闭环
  - 修正设备 25 演示数据与已关闭告警状态不一致
  - 补充工单状态机、告警操作符、编号生成单元测试
- **v0.1.0** — 初始版本
  - 完整业务闭环骨架:设备资产 / 监控数据 / 告警规则 / 告警记录 / 工单流转 / 操作审计 / 数据看板
  - JWT + RBAC(4 角色 / 24 权限)、MyBatis-Plus、AOP 审计脱敏、Docker Compose 全栈部署

规划版本见 `docs/development-plan.md` 第 8 节。
