# 接口设计

统一前缀 `/api`,统一返回结构:

```json
{ "code": 200, "message": "success", "data": {} }
```

分页:

```json
{ "records": [], "total": 100, "page": 1, "size": 10 }
```

错误码:`200` 成功 / `400` 参数错误 / `401` 未登录或 token 失效 / `403` 无权限 / `404` 数据不存在 / `409` 业务冲突 / `500` 系统异常。

## 认证

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | /api/auth/login | 登录,返回 token 与用户信息 |
| GET  | /api/auth/profile | 当前用户信息与权限 |
| POST | /api/auth/logout | 登出 |

## 用户与角色

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET    | /api/users | 用户分页 |
| GET    | /api/users/{id} | 用户详情 |
| POST   | /api/users | 新增用户 |
| PUT    | /api/users/{id} | 修改用户 |
| DELETE | /api/users/{id} | 删除用户 |
| PATCH  | /api/users/{id}/status | 启用/停用 |
| GET    | /api/roles | 角色列表 |

## 站点

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET    | /api/sites | 站点分页/列表 |
| GET    | /api/sites/{id} | 站点详情 |
| POST   | /api/sites | 新增 |
| PUT    | /api/sites/{id} | 修改 |
| DELETE | /api/sites/{id} | 删除 |
| PATCH  | /api/sites/{id}/status | 启用/停用 |

## 设备

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET    | /api/devices | 设备分页(按站点/类型/状态/关键字) |
| GET    | /api/devices/{id} | 设备详情 |
| POST   | /api/devices | 新增 |
| PUT    | /api/devices/{id} | 修改 |
| DELETE | /api/devices/{id} | 删除(逻辑) |
| GET    | /api/devices/{id}/metrics/latest | 最新指标 |
| GET    | /api/devices/{id}/alarms | 关联告警 |
| GET    | /api/devices/{id}/work-orders | 关联工单 |

## 监控数据

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET  | /api/metrics | 指标分页查询(设备/类型/时间) |
| POST | /api/metrics/generate | 手动触发一轮模拟采集 |

## 告警规则

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET    | /api/alarm/rules | 规则列表 |
| POST   | /api/alarm/rules | 新增 |
| PUT    | /api/alarm/rules/{id} | 修改 |
| PATCH  | /api/alarm/rules/{id}/enable | 启用/停用 |
| DELETE | /api/alarm/rules/{id} | 删除 |

## 告警记录

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET  | /api/alarm/records | 告警分页(等级/状态/设备/时间) |
| GET  | /api/alarm/records/{id} | 告警详情 |
| POST | /api/alarm/records/{id}/handle | 标记处理中 |
| POST | /api/alarm/records/{id}/close | 关闭告警(需 closeReason) |
| POST | /api/alarm/records/{id}/create-work-order | 从告警创建工单 |

## 工单

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET  | /api/work-orders | 工单分页 |
| GET  | /api/work-orders/{id} | 工单详情 |
| POST | /api/work-orders | 创建工单 |
| POST | /api/work-orders/{id}/assign | 派单 |
| POST | /api/work-orders/{id}/submit-result | 提交处理结果 |
| POST | /api/work-orders/{id}/review | 审核(通过/驳回) |
| POST | /api/work-orders/{id}/cancel | 取消 |
| GET  | /api/work-orders/{id}/logs | 流转日志 |

## 看板

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/dashboard/summary | 汇总卡片 |
| GET | /api/dashboard/alarm-trend | 近 7 日告警趋势 |
| GET | /api/dashboard/device-status | 设备状态分布 |
| GET | /api/dashboard/device-type | 设备类型分布 |
| GET | /api/dashboard/work-order-status | 工单状态分布 |
| GET | /api/dashboard/site-alarm-ranking | 站点告警排行 |

## 审计

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | /api/audit-logs | 操作日志分页(用户/模块/时间/结果) |

## 鉴权

除 `/api/auth/login` 与 `/api/health` 外,所有接口需请求头:

```
Authorization: Bearer <token>
```

token 失效返回 `401`,权限不足返回 `403`。
