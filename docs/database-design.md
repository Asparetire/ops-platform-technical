# 数据库设计

字符集统一 `utf8mb4 / utf8mb4_unicode_ci`,存储引擎 InnoDB。建表脚本见 `deploy/mysql/init/01-schema.sql`,演示数据见 `deploy/mysql/init/02-data.sql`。

## 表清单

| 表 | 说明 |
| --- | --- |
| sys_user | 系统用户 |
| sys_role | 系统角色 |
| sys_permission | 系统权限 |
| sys_user_role | 用户-角色 |
| sys_role_permission | 角色-权限 |
| device_site | 站点 |
| device_asset | 设备资产 |
| device_metric | 监控指标 |
| alarm_rule | 告警规则 |
| alarm_record | 告警记录 |
| work_order | 工单 |
| work_order_log | 工单流转日志 |
| sys_operation_log | 操作审计日志 |

## 公共字段约定

- `id BIGINT AUTO_INCREMENT` 主键
- `created_at DATETIME NOT NULL` 创建时间(MyBatis-Plus 自动填充)
- `updated_at DATETIME NOT NULL` 更新时间(MyBatis-Plus 自动填充)
- `deleted TINYINT NOT NULL DEFAULT 0` 逻辑删除(用户/站点/设备表)

## 关键字段与状态枚举

### sys_user.status

- 1 启用 / 0 停用

### device_site.status

- ACTIVE / INACTIVE

### device_asset.status

- NORMAL 正常
- ALARM 告警
- REPAIRING 维修中
- DISABLED 停用

### device_asset.device_type

- SERVER / SWITCH / SENSOR / POWER / NETWORK

### device_metric.metric_type

- cpu_usage / temperature / voltage / packet_loss / memory_usage / disk_usage

### alarm_rule.operator

- `>` `>=` `<` `<=` `==` `!=`

### alarm_rule.alarm_level / alarm_record.alarm_level

- INFO / WARNING / CRITICAL

### alarm_record.status

- UNHANDLED 未处理
- PROCESSING 处理中
- CLOSED 已关闭

### work_order.priority

- LOW / MEDIUM / HIGH / URGENT

### work_order.status(状态机)

- PENDING_ASSIGN 待派单
- PROCESSING 处理中
- PENDING_REVIEW 待审核
- CLOSED 已关闭
- CANCELLED 已取消

合法流转:

```
PENDING_ASSIGN -> PROCESSING       派单
PROCESSING     -> PENDING_REVIEW   提交处理结果
PENDING_REVIEW -> CLOSED           审核通过
PENDING_REVIEW -> PROCESSING       审核驳回
PENDING_ASSIGN -> CANCELLED        取消
PROCESSING     -> CANCELLED        取消
```

## 关键索引

| 表 | 索引 | 用途 |
| --- | --- | --- |
| device_metric | (device_id, collect_time) | 设备时间线查询 |
| device_metric | (metric_type, collect_time) | 指标趋势查询 |
| device_asset | (site_id, status) | 站点设备筛选 |
| device_asset | (device_type, status) | 类型状态筛选 |
| alarm_record | (device_id, status) | 告警去重判断 |
| alarm_record | (alarm_level, status, created_at) | 列表筛选排序 |
| alarm_record | (rule_id, device_id, status) | 规则去重 |
| work_order | (status, priority) | 工单列表 |
| work_order | (assignee_id, status) | 我的工单 |
| sys_operation_log | (operator_id, created_at) | 按操作人查询 |
| sys_operation_log | (module_name, created_at) | 按模块查询 |

## 告警去重 SQL 示意

```sql
SELECT COUNT(1) FROM alarm_record
WHERE device_id = ? AND rule_id = ?
  AND status IN ('UNHANDLED','PROCESSING');
-- 若 > 0 则不再创建新告警
```

## 设备状态恢复

关闭告警后:

```sql
SELECT COUNT(1) FROM alarm_record
WHERE device_id = ? AND status IN ('UNHANDLED','PROCESSING');
-- 若 = 0 且设备状态为 ALARM,则更新为 NORMAL
```
