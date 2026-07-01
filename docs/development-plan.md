# 企业级设备运维与智能告警平台项目规划与开发流程

版本：v2.0  
开发方式：本地开发 + Docker 跑 MySQL/Redis + Git 版本控制  
不使用：本机安装数据库、SSH 远程开发、复杂微服务  

## 1. 当前开发路线

你的实际情况是：

- 本地不想安装 MySQL。
- 现在不打算用 SSH 远程开发。
- 希望用 Git 做版本控制。
- 希望项目能用于投央企、国企、运营商、电网、能源、交通、制造业等计算机相关实习。

因此新版路线定为：

```text
本地电脑写代码
Docker Desktop 跑 MySQL 和 Redis
Spring Boot 后端连接 Docker 里的数据库
Vue3 前端本地运行
Git 管理每个开发阶段
最终用 Docker Compose 做完整部署
```

核心目标不是炫技，而是做出一个真实、稳定、能讲清楚业务闭环的系统：

```text
设备资产 -> 监控数据 -> 告警规则 -> 告警记录 -> 工单处理 -> 操作审计 -> 数据看板
```

## 2. 项目定位

项目名称：

```text
企业级设备运维与智能告警平台
```

一句话介绍：

```text
面向央国企设备运维场景，构建设备资产管理、监控数据接入、智能告警、故障工单流转、数据看板与操作审计一体化平台。
```

适合包装的岗位方向：

- Java 后端开发
- 全栈开发
- 信息化系统开发
- 数据平台开发
- 云平台/运维开发
- 网络安全
- AI 应用开发，可选加分项

## 3. 技术栈

### 3.1 后端

```text
Java 17
Spring Boot 3.x
Spring Security
JWT
MyBatis-Plus
MySQL 8
Redis 7
Spring Scheduler
Springdoc OpenAPI 或 Knife4j
Maven
```

### 3.2 前端

```text
Vue 3
Vite
TypeScript，推荐
Element Plus
Pinia
Vue Router
Axios
ECharts
```

### 3.3 本地基础环境

本地需要安装：

```text
Git
JDK 17
Maven
Node.js LTS
npm 或 pnpm
Docker Desktop
IDEA 或 VS Code
```

本地不需要安装：

```text
MySQL
Redis
Nginx，开发阶段不需要
SSH 工具，暂时不需要
```

## 4. 本地开发架构

```mermaid
flowchart LR
    Browser["浏览器"] --> FE["Vue3 Dev Server :5173"]
    FE --> BE["Spring Boot :8080"]
    BE --> MYSQL["Docker MySQL :3306"]
    BE --> REDIS["Docker Redis :6379"]
```

开发时各服务位置：

| 服务 | 运行方式 | 地址 |
| --- | --- | --- |
| 前端 | 本地命令启动 | `http://localhost:5173` |
| 后端 | 本地 IDEA/Maven 启动 | `http://localhost:8080` |
| MySQL | Docker 容器 | `localhost:3306` |
| Redis | Docker 容器 | `localhost:6379` |
| API 文档 | 后端提供 | `http://localhost:8080/swagger-ui.html` 或 Knife4j 地址 |

## 5. 推荐仓库结构

建议用一个仓库管理整个项目。

```text
ops-platform
├── backend
│   └── ops-platform-backend
├── frontend
│   └── ops-platform-frontend
├── docs
│   ├── technical-design.md
│   ├── development-plan.md
│   ├── database-design.md
│   └── api-design.md
├── deploy
│   ├── docker-compose.db.yml
│   ├── docker-compose.full.yml
│   ├── nginx.conf
│   └── mysql
│       └── init
│           ├── 01-schema.sql
│           └── 02-data.sql
├── scripts
│   ├── start-db.md
│   └── reset-demo-data.sql
├── .gitignore
├── .env.example
└── README.md
```

说明：

- `docker-compose.db.yml`：开发阶段只启动 MySQL 和 Redis。
- `docker-compose.full.yml`：最终部署阶段启动前端、后端、MySQL、Redis。
- `01-schema.sql`：建表脚本。
- `02-data.sql`：演示数据。
- `.env.example`：环境变量模板，可以提交。
- `.env`：真实配置，不能提交。

## 6. Docker 数据库方案

### 6.1 开发阶段 Docker Compose

建议创建：

```text
deploy/docker-compose.db.yml
```

内容：

```yaml
services:
  mysql:
    image: mysql:8.0
    container_name: ops-mysql
    restart: unless-stopped
    environment:
      MYSQL_ROOT_PASSWORD: root123456
      MYSQL_DATABASE: ops_platform
      MYSQL_USER: ops_user
      MYSQL_PASSWORD: ops_pass
      TZ: Asia/Shanghai
    ports:
      - "3306:3306"
    command:
      - --character-set-server=utf8mb4
      - --collation-server=utf8mb4_unicode_ci
    volumes:
      - ops_mysql_data:/var/lib/mysql
      - ./mysql/init:/docker-entrypoint-initdb.d
    healthcheck:
      test: ["CMD", "mysqladmin", "ping", "-h", "localhost"]
      interval: 10s
      timeout: 5s
      retries: 5

  redis:
    image: redis:7
    container_name: ops-redis
    restart: unless-stopped
    ports:
      - "6379:6379"
    volumes:
      - ops_redis_data:/data

volumes:
  ops_mysql_data:
  ops_redis_data:
```

启动数据库：

```bash
docker compose -f deploy/docker-compose.db.yml up -d
```

查看容器：

```bash
docker ps
```

查看 MySQL 日志：

```bash
docker logs ops-mysql
```

停止数据库：

```bash
docker compose -f deploy/docker-compose.db.yml stop
```

重新启动：

```bash
docker compose -f deploy/docker-compose.db.yml start
```

如果你要清空数据库重新来过，才使用：

```bash
docker compose -f deploy/docker-compose.db.yml down -v
```

注意：`down -v` 会删除数据库数据，只在你确定要重置演示数据时使用。

### 6.2 端口冲突处理

如果你电脑上 3306 已经被占用，把 Compose 改成：

```yaml
ports:
  - "3307:3306"
```

然后 Spring Boot 配置改成：

```text
localhost:3307
```

### 6.3 后端本地配置

建议创建：

```text
backend/ops-platform-backend/src/main/resources/application-local.yml
```

示例：

```yaml
server:
  port: 8080

spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/ops_platform?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai
    username: ops_user
    password: ops_pass

  data:
    redis:
      host: localhost
      port: 6379

jwt:
  secret: change_me_to_a_long_random_string
  expiration: 86400000
```

启动后端时使用 `local` profile：

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

或者在 IDEA 里配置：

```text
Active profiles: local
```

## 7. Git 版本控制策略

### 7.1 分支设计

使用简化分支模型：

| 分支 | 作用 |
| --- | --- |
| `main` | 稳定可演示版本 |
| `develop` | 日常集成分支 |
| `feature/*` | 功能开发分支 |
| `fix/*` | Bug 修复分支 |
| `docs/*` | 文档修改分支 |

不建议直接在 `main` 上写代码。

### 7.2 初始化仓库

```bash
git init
git add .
git commit -m "chore: initialize repository"
git branch -M main
git checkout -b develop
```

如果以后创建远程仓库，再添加 remote：

```bash
git remote add origin 你的仓库地址
git push -u origin main
git push -u origin develop
```

### 7.3 每个功能的开发方式

```bash
git checkout develop
git checkout -b feature/auth-rbac
```

开发完成：

```bash
git status
git add .
git commit -m "feat(auth): add jwt login and rbac"
git checkout develop
git merge feature/auth-rbac
```

### 7.4 提交规范

格式：

```text
type(scope): description
```

示例：

```bash
git commit -m "chore: add docker database compose"
git commit -m "feat(base): add backend health check"
git commit -m "feat(device): add device asset CRUD"
git commit -m "fix(alarm): prevent duplicate active alarms"
git commit -m "docs: update local development guide"
```

常用类型：

| 类型 | 用途 |
| --- | --- |
| `feat` | 新功能 |
| `fix` | 修复问题 |
| `docs` | 文档 |
| `chore` | 配置、依赖、脚本 |
| `refactor` | 重构 |
| `test` | 测试 |
| `style` | 格式调整 |

## 8. 版本规划

| 版本 | 阶段 | 目标 |
| --- | --- | --- |
| `v0.1.0` | 本地环境和项目骨架 | Docker 数据库、前后端项目能启动 |
| `v0.2.0` | 登录和权限 | JWT、RBAC、角色菜单 |
| `v0.3.0` | 资产管理 | 站点和设备 CRUD |
| `v0.4.0` | 监控和告警 | 模拟指标、告警规则、自动告警 |
| `v0.5.0` | 告警处理 | 告警处理、关闭、设备状态恢复 |
| `v0.6.0` | 工单闭环 | 派单、处理、审核、流转日志 |
| `v0.7.0` | 看板和审计 | ECharts 看板、操作审计 |
| `v0.8.0` | 完整部署 | Docker Compose 完整部署 |
| `v1.0.0` | 简历版本 | README、截图、演示数据、可展示 |
| `v1.1.0` | AI 加分项 | 运维知识库，可选 |

打 tag：

```bash
git tag v0.1.0
git tag v0.2.0
git tag v1.0.0
```

如果有远程仓库：

```bash
git push origin v1.0.0
```

## 9. 阶段 0：本地环境准备

目标：开发环境可用，数据库由 Docker 提供。

分支：

```text
feature/local-dev-setup
```

需要做：

- 安装 Git。
- 安装 JDK 17。
- 安装 Maven。
- 安装 Node.js LTS。
- 安装 Docker Desktop。
- 创建项目仓库。
- 创建 `deploy/docker-compose.db.yml`。
- 启动 MySQL 和 Redis 容器。
- 准备 `.gitignore`。
- 准备 `.env.example`。

验收标准：

- `docker ps` 能看到 `ops-mysql` 和 `ops-redis`。
- MySQL 容器正常启动。
- Redis 容器正常启动。
- Git 仓库初始化完成。

建议提交：

```bash
git commit -m "chore: add local docker database setup"
```

## 10. 阶段 1：前后端基础骨架

目标：前端、后端、数据库连通。

分支：

```text
feature/base-framework
```

后端任务：

- 创建 Spring Boot 项目。
- 引入 Web、Validation、MyBatis-Plus、MySQL Driver。
- 引入 Redis 依赖。
- 配置 `application-local.yml`。
- 实现统一返回结构 `Result`。
- 实现全局异常处理。
- 创建 `/api/health` 接口。
- 测试后端连接 MySQL。
- 测试后端连接 Redis。

前端任务：

- 创建 Vue3 + Vite 项目。
- 引入 Element Plus。
- 配置 Vue Router。
- 配置 Pinia。
- 封装 Axios。
- 创建基础 Layout。
- 创建登录页占位。
- 创建首页占位。
- 调用 `/api/health`。

数据库任务：

- 创建最小测试表，可选。
- 确认数据库字符集为 `utf8mb4`。

验收标准：

- Docker 数据库正常运行。
- 后端能启动到 `8080`。
- 前端能启动到 `5173`。
- 前端能请求后端健康检查接口。

建议提交：

```bash
git commit -m "feat(base): add frontend and backend scaffold"
git tag v0.1.0
```

## 11. 阶段 2：登录认证与权限

目标：完成后台系统基础安全框架。

分支：

```text
feature/auth-rbac
```

后端任务：

- 创建用户表、角色表、权限表。
- 创建用户角色关联表。
- 创建角色权限关联表。
- 初始化角色：`ADMIN`、`MANAGER`、`ENGINEER`、`VIEWER`。
- 初始化测试账号。
- 使用 BCrypt 加密密码。
- 实现登录接口。
- 实现 JWT 生成和校验。
- 实现当前用户信息接口。
- 配置 Spring Security。
- 给接口增加权限控制。

前端任务：

- 登录页。
- 保存 token。
- Axios 自动携带 token。
- 登录过期跳回登录页。
- 路由守卫。
- 根据角色展示菜单。
- 顶部用户信息和退出登录。

验收标准：

- 4 个角色都能登录。
- 未登录不能进入后台。
- token 失效后自动退出。
- 无权限访问接口返回 403。

建议提交：

```bash
git commit -m "feat(auth): add jwt authentication and rbac"
git tag v0.2.0
```

## 12. 阶段 3：站点和设备资产管理

目标：完成最核心的资产数据管理。

分支：

```text
feature/device-asset
```

后端任务：

- 创建 `device_site` 表。
- 创建 `device_asset` 表。
- 实现站点 CRUD。
- 实现设备 CRUD。
- 实现设备分页查询。
- 支持按站点、类型、状态筛选。
- 实现设备编号唯一校验。
- 实现逻辑删除。
- 实现设备详情接口。

前端任务：

- 站点管理页面。
- 设备列表页面。
- 新增和编辑弹窗。
- 删除确认。
- 筛选表单。
- 分页表格。
- 设备状态标签。
- 设备详情页。

验收标准：

- 可以新增站点。
- 可以新增设备并绑定站点。
- 设备编号重复会提示错误。
- 删除后数据不会物理删除。
- 设备列表支持筛选和分页。

建议提交：

```bash
git commit -m "feat(device): add site and device asset management"
git tag v0.3.0
```

## 13. 阶段 4：监控数据与告警规则

目标：系统能模拟设备运行数据，并自动产生告警。

分支：

```text
feature/metric-alarm
```

后端任务：

- 创建 `device_metric` 表。
- 创建 `alarm_rule` 表。
- 创建 `alarm_record` 表。
- 实现监控数据查询接口。
- 实现模拟监控数据生成任务。
- 实现手动生成监控数据接口。
- 实现告警规则 CRUD。
- 实现告警规则启用和停用。
- 实现告警扫描定时任务。
- 实现告警去重逻辑。

模拟指标：

```text
CPU 使用率
内存使用率
磁盘使用率
温度
电压
丢包率
```

告警规则示例：

```text
服务器 CPU > 85%，生成 WARNING 告警
服务器温度 > 75，生成 CRITICAL 告警
交换机丢包率 > 5%，生成 WARNING 告警
电压 < 190，生成 CRITICAL 告警
```

前端任务：

- 监控数据列表页。
- 告警规则页面。
- 告警规则新增和编辑。
- 规则启用和停用。
- 告警记录列表初版。

关键规则：

```text
同一 device_id + rule_id 下，如果存在未关闭告警，不重复创建。
```

验收标准：

- 能自动生成监控数据。
- 能配置告警规则。
- 超阈值后能自动生成告警。
- 告警产生后设备状态变为 ALARM。
- 同一规则不会无限重复告警。

建议提交：

```bash
git commit -m "feat(alarm): add metric simulation and alarm rules"
git tag v0.4.0
```

## 14. 阶段 5：告警处理与状态恢复

目标：完成告警生命周期管理。

分支：

```text
feature/alarm-processing
```

后端任务：

- 告警详情接口。
- 告警处理接口。
- 告警关闭接口。
- 保存处理人、处理时间、关闭原因。
- 关闭告警后检查设备是否还有未关闭告警。
- 如果没有未关闭告警，设备恢复 `NORMAL`。

前端任务：

- 告警记录完整页面。
- 告警详情抽屉或详情页。
- 处理告警按钮。
- 关闭告警弹窗。
- 关闭原因必填。
- 按等级、状态、设备、时间筛选。

验收标准：

- 告警能从未处理变为处理中。
- 告警能关闭。
- 关闭最后一条告警后设备恢复正常。
- 如果设备仍有其他告警，设备保持告警状态。

建议提交：

```bash
git commit -m "feat(alarm): add alarm lifecycle processing"
git tag v0.5.0
```

## 15. 阶段 6：工单流转闭环

目标：从告警到工单处理形成完整业务闭环。

分支：

```text
feature/work-order-flow
```

后端任务：

- 创建 `work_order` 表。
- 创建 `work_order_log` 表。
- 实现工单列表。
- 实现工单详情。
- 实现手动创建工单。
- 实现从告警创建工单。
- 实现派单。
- 实现提交处理结果。
- 实现审核通过。
- 实现审核驳回。
- 实现取消工单。
- 实现状态机校验。
- 限制一个告警最多关联一个未关闭工单。

工单状态：

```text
PENDING_ASSIGN    待派单
PROCESSING        处理中
PENDING_REVIEW    待审核
CLOSED            已关闭
CANCELLED         已取消
```

合法流转：

```text
PENDING_ASSIGN -> PROCESSING
PROCESSING -> PENDING_REVIEW
PENDING_REVIEW -> CLOSED
PENDING_REVIEW -> PROCESSING
PENDING_ASSIGN -> CANCELLED
PROCESSING -> CANCELLED
```

前端任务：

- 工单列表页。
- 工单详情页。
- 创建工单弹窗。
- 从告警创建工单按钮。
- 派单弹窗。
- 处理结果填写。
- 审核通过和驳回。
- 工单流转时间线。

验收标准：

- 告警可以一键创建工单。
- 主管可以派单。
- 工程师只能处理分配给自己的工单。
- 主管可以审核。
- 每次状态变化都有日志。
- 非法状态流转会被后端拒绝。

建议提交：

```bash
git commit -m "feat(workorder): add work order state flow"
git tag v0.6.0
```

## 16. 阶段 7：首页看板与操作审计

目标：让项目更像真实企业系统。

分支：

```text
feature/dashboard-audit
```

后端任务：

- 首页汇总接口。
- 近 7 日告警趋势接口。
- 设备状态分布接口。
- 设备类型分布接口。
- 工单状态分布接口。
- 站点告警排行接口。
- 创建 `sys_operation_log` 表。
- 实现 `@AuditLog` 注解。
- 使用 AOP 记录关键操作。
- 日志字段脱敏。

前端任务：

- 首页统计卡片。
- 告警趋势折线图。
- 设备状态饼图。
- 设备类型柱状图。
- 工单状态图。
- 站点告警排行。
- 操作日志页面。
- 操作日志筛选。

验收标准：

- 首页能看到真实统计数据。
- 图表能随数据库数据变化。
- 新增设备、关闭告警、派单、审核等操作会留下日志。
- 日志中不出现密码、token 等敏感信息。

建议提交：

```bash
git commit -m "feat(dashboard): add operations dashboard"
git commit -m "feat(audit): add operation audit logs"
git tag v0.7.0
```

## 17. 阶段 8：完整 Docker 部署

目标：从“开发环境”升级到“可交付演示环境”。

分支：

```text
feature/full-docker-deploy
```

需要做：

- 后端 Dockerfile。
- 前端 Dockerfile。
- Nginx 配置。
- `docker-compose.full.yml`。
- MySQL 初始化脚本。
- Redis 配置。
- 环境变量模板。
- README 部署说明。

完整部署服务：

```text
frontend
backend
mysql
redis
```

最终访问：

```text
http://localhost
```

API 代理：

```text
/api -> backend:8080
```

验收标准：

- 可以用一条命令启动完整项目。
- 不依赖本地安装 MySQL。
- 前端能访问后端。
- 后端能访问 MySQL 和 Redis。
- 演示账号可登录。

建议提交：

```bash
git commit -m "chore(deploy): add full docker compose deployment"
git tag v0.8.0
```

## 18. 阶段 9：README、演示数据与简历版本

目标：让项目可以被面试官快速理解。

分支：

```text
docs/final-polish
```

需要做：

- 完整 README。
- 项目背景。
- 技术栈。
- 功能列表。
- 系统架构图。
- 数据库设计说明。
- 启动方式。
- 演示账号。
- 页面截图。
- 核心业务流程图。
- 常见问题。
- 简历描述。

演示数据建议：

```text
4 个角色
4 个用户
10 个站点
80 到 120 台设备
6 条告警规则
1000 到 10000 条监控数据
30 到 80 条告警
20 到 50 条工单
```

验收标准：

- 别人看 README 能知道项目是什么。
- 别人按 README 能启动项目。
- 项目里有足够演示数据。
- 你能完整演示主链路。

建议提交：

```bash
git commit -m "docs: add final project readme and demo guide"
git tag v1.0.0
```

## 19. 阶段 10：AI 运维知识库，可选

目标：作为加分项，不影响主业务。

分支：

```text
feature/ai-knowledge-base
```

功能：

- 上传运维手册。
- 文档解析。
- 文档切片。
- 检索问答。
- 返回引用来源。
- 在告警详情页推荐处理建议。

建议技术：

```text
FastAPI
本地向量库或轻量级检索
PDF/Markdown/TXT 解析
```

注意：

AI 模块不要一开始就做。先把主系统做到 `v1.0.0`，再加 AI。否则项目容易变成半成品聊天机器人。

## 20. 每天开发流程

每天开始：

```bash
git checkout develop
git status
```

启动数据库：

```bash
docker compose -f deploy/docker-compose.db.yml up -d
```

启动后端：

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

启动前端：

```bash
npm run dev
```

开发一个功能：

```bash
git checkout -b feature/current-task
```

完成后检查：

```bash
git status
git diff
```

提交：

```bash
git add .
git commit -m "feat(scope): description"
```

阶段结束：

```bash
git checkout develop
git merge feature/current-task
git tag v0.x.0
```

## 21. 数据库开发流程

初期推荐直接写 SQL：

```text
deploy/mysql/init/01-schema.sql
deploy/mysql/init/02-data.sql
```

后期推荐使用 Flyway：

```text
backend/ops-platform-backend/src/main/resources/db/migration
├── V1__init_schema.sql
├── V2__init_users_roles.sql
├── V3__create_device_tables.sql
├── V4__create_alarm_tables.sql
└── V5__create_work_order_tables.sql
```

规则：

- 表结构变更要留 SQL。
- 演示数据和表结构分开。
- 不要手动在数据库里改完就忘了同步到 SQL。
- 初始化脚本必须能从空数据库创建完整演示环境。

## 22. `.gitignore` 建议

```gitignore
# dependencies
node_modules/
target/

# build
dist/
build/

# environment
.env
.env.local
application-local.yml
application-prod.yml

# logs
*.log
logs/

# IDE
.idea/
.vscode/

# OS
.DS_Store
Thumbs.db

# secrets
*.pem
*.key
id_rsa
id_ed25519

# database local bind mounts
deploy/mysql/data/
```

说明：

- 如果 `application-local.yml` 里有真实密码，就不要提交。
- 可以提交 `application-local.example.yml`。
- Docker named volume 不在项目目录里，不需要提交。

## 23. 常见问题处理

### 23.1 MySQL 容器启动失败

检查：

```bash
docker logs ops-mysql
```

常见原因：

- 3306 端口被占用。
- 之前的 volume 里已有旧数据库。
- 初始化 SQL 有语法错误。

### 23.2 后端连不上数据库

检查：

- Docker 容器是否启动。
- 端口是不是 3306。
- 用户名密码是否一致。
- 数据库名是不是 `ops_platform`。
- URL 是否带了 `serverTimezone=Asia/Shanghai`。

### 23.3 初始化 SQL 没执行

MySQL 官方镜像只会在第一次创建空数据库时执行 `/docker-entrypoint-initdb.d` 下的脚本。

如果 volume 已经存在，修改初始化 SQL 后不会自动重新执行。

需要重置时使用：

```bash
docker compose -f deploy/docker-compose.db.yml down -v
docker compose -f deploy/docker-compose.db.yml up -d
```

注意：这会删除旧数据。

### 23.4 前端跨域

开发阶段用 Vite proxy：

```ts
server: {
  proxy: {
    '/api': {
      target: 'http://localhost:8080',
      changeOrigin: true
    }
  }
}
```

这样前端请求：

```text
/api/health
```

会代理到：

```text
http://localhost:8080/api/health
```

## 24. 最终验收主链路

项目做到 `v1.0.0` 时，你应该能完整演示：

```text
1. 登录 admin
2. 新增站点
3. 新增设备
4. 生成监控数据
5. 配置告警规则
6. 自动触发告警
7. 查看告警详情
8. 从告警创建工单
9. 主管派单
10. 工程师处理工单
11. 主管审核关闭
12. 关闭告警
13. 查看首页看板变化
14. 查看操作审计日志
```

只要这条链路稳定，你的项目就已经超过大部分普通 CRUD 管理系统。

## 25. 简历写法

项目名称：

```text
企业级设备运维与智能告警平台
```

简历描述：

```text
开发面向央国企设备运维场景的智能告警平台，支持设备资产台账、监控数据模拟采集、告警规则配置、故障工单流转、可视化看板与操作审计。

基于 Spring Boot、Vue3、MySQL、Redis 实现前后端分离系统，使用 Docker Compose 提供本地数据库与完整部署环境，避免本机数据库依赖。

设计 RBAC 权限模型和 JWT 登录认证，支持管理员、主管、运维人员、只读用户等多角色访问控制。

设计定时告警扫描任务，根据设备指标和阈值规则自动生成告警，并通过数据库状态校验避免重复告警。

实现工单状态机，支持派单、处理、审核、驳回和关闭，并记录完整流转日志，保证故障处理过程可追溯。
```

## 26. 新版结论

新版开发路线非常明确：

```text
不用本机装数据库
不用 SSH
本地写代码
Docker 跑 MySQL 和 Redis
Git 管理阶段版本
先完成主业务闭环
最后补部署、文档和演示数据
```

推荐你现在立刻从 `阶段 0` 开始：

```text
创建仓库 -> 写 docker-compose.db.yml -> 启动 MySQL/Redis -> 初始化前后端项目 -> 提交 v0.1.0
```

这样每一步都能看到成果，也不会陷入“设计很多但迟迟没开始写”的状态。
