# 企业级设备运维与智能告警平台

面向央国企设备运维场景,构建设备资产管理、监控数据接入、智能告警、故障工单流转、数据看板与操作审计一体化平台。

## 业务闭环

```
设备资产 -> 监控数据 -> 告警规则 -> 告警记录 -> 工单处理 -> 操作审计 -> 数据看板
```

## 技术栈

- **后端**:Java 17、Spring Boot 3.x、Spring Security、JWT、MyBatis-Plus、MySQL 8、Redis 7、Spring Scheduler、Knife4j
- **前端**:Vue 3、Vite、TypeScript、Element Plus、Pinia、Vue Router、Axios、ECharts
- **部署**:Docker、Docker Compose、Nginx

## 仓库结构

```
.
├── backend/ops-platform-backend      # Spring Boot 后端
├── frontend/ops-platform-frontend    # Vue3 前端
├── deploy
│   ├── docker-compose.db.yml         # 开发阶段:仅 MySQL + Redis
│   ├── docker-compose.full.yml       # 完整部署:前后端 + MySQL + Redis
│   ├── nginx.conf
│   └── mysql/init                    # 数据库初始化脚本
│       ├── 01-schema.sql
│       └── 02-data.sql
├── docs                              # 设计文档
├── scripts
├── .gitignore
├── .env.example
└── README.md
```

## 本地开发

### 1. 启动数据库

```bash
docker compose -f deploy/docker-compose.db.yml up -d
```

首次启动会自动执行 `deploy/mysql/init/` 下的建表与演示数据脚本。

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

访问 <http://localhost> 即可使用完整系统。

## 核心模块

| 模块 | 说明 |
| --- | --- |
| 登录与权限 | JWT + RBAC,4 角色,接口级权限控制 |
| 站点管理 | 机房/变电站/基站等站点台账 |
| 设备资产管理 | 设备 CRUD、分页筛选、逻辑删除、详情 |
| 监控数据 | 模拟采集 6 类指标,定时生成 |
| 告警规则 | 按设备类型 + 指标 + 阈值配置,支持启停 |
| 告警记录 | 自动扫描触发、去重、处理、关闭、设备状态恢复 |
| 工单流转 | 状态机校验,派单/处理/审核/驳回/取消,流转日志 |
| 首页看板 | ECharts,设备/告警/工单统计与趋势 |
| 操作审计 | AOP 注解 + 切面,敏感字段脱敏 |

## 关键设计

- **告警去重**:同一 `device_id + rule_id` 下存在未关闭告警时,不重复创建
- **设备状态恢复**:关闭告警后检查该设备是否还有未关闭告警,无则恢复 NORMAL
- **工单状态机**:所有状态变更集中在 Service 层校验,拒绝非法流转
- **幂等**:一个告警最多关联一个未关闭工单
- **审计脱敏**:对 password/token/phone 等字段脱敏后落库

详见 `docs/technical-design.md` 与 `docs/development-plan.md`。

## 文档

- [技术方案](docs/technical-design.md)
- [开发流程与版本规划](docs/development-plan.md)
- [数据库设计](docs/database-design.md)
- [接口设计](docs/api-design.md)

## 版本

当前版本:v0.2.0

### 变更记录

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
