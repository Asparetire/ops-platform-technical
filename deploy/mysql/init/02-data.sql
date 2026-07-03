-- ============================================================
-- 演示数据初始化
-- 用户账号由后端 DataInitializer 创建(Bcrypt 密码),ID 固定为 1-4
--   admin / manager / engineer / viewer,密码均为 123456
-- ============================================================
SET NAMES utf8mb4;

-- ---------- 角色 ----------
INSERT INTO sys_role (id, role_code, role_name, description, created_at, updated_at) VALUES
(1, 'ADMIN',    '系统管理员', '拥有所有权限',                 NOW(), NOW()),
(2, 'MANAGER',  '运维主管',   '管理设备/告警/工单/报表',      NOW(), NOW()),
(3, 'ENGINEER', '运维工程师', '处理告警与本人负责工单',       NOW(), NOW()),
(4, 'VIEWER',   '只读用户',   '仅查看数据',                   NOW(), NOW());

-- ---------- 权限 ----------
INSERT INTO sys_permission (id, permission_code, permission_name, type, parent_id, path, created_at) VALUES
(1,  'device:list',        '设备列表',   'API', NULL, '/devices',       NOW()),
(2,  'device:create',      '新增设备',   'API', NULL, '/devices',       NOW()),
(3,  'device:update',      '修改设备',   'API', NULL, '/devices',       NOW()),
(4,  'device:delete',      '删除设备',   'API', NULL, '/devices',       NOW()),
(5,  'site:list',          '站点列表',   'API', NULL, '/sites',         NOW()),
(6,  'site:create',        '新增站点',   'API', NULL, '/sites',         NOW()),
(7,  'site:update',        '修改站点',   'API', NULL, '/sites',         NOW()),
(8,  'site:delete',        '删除站点',   'API', NULL, '/sites',         NOW()),
(9,  'metric:list',        '监控查询',   'API', NULL, '/metrics',       NOW()),
(10, 'metric:generate',    '生成监控',   'API', NULL, '/metrics',       NOW()),
(11, 'alarm:rule:list',    '规则列表',   'API', NULL, '/alarm/rules',   NOW()),
(12, 'alarm:rule:manage',  '规则管理',   'API', NULL, '/alarm/rules',   NOW()),
(13, 'alarm:record:list',  '告警列表',   'API', NULL, '/alarm/records', NOW()),
(14, 'alarm:record:handle','告警处理',   'API', NULL, '/alarm/records', NOW()),
(15, 'workorder:list',     '工单列表',   'API', NULL, '/work-orders',   NOW()),
(16, 'workorder:create',   '创建工单',   'API', NULL, '/work-orders',   NOW()),
(17, 'workorder:assign',   '派单',       'API', NULL, '/work-orders',   NOW()),
(18, 'workorder:process',  '处理工单',   'API', NULL, '/work-orders',   NOW()),
(19, 'workorder:audit',    '审核工单',   'API', NULL, '/work-orders',   NOW()),
(20, 'dashboard:view',     '查看看板',   'API', NULL, '/dashboard',     NOW()),
(21, 'audit:view',         '审计查看',   'API', NULL, '/audit-logs',    NOW()),
(22, 'user:list',          '用户列表',   'API', NULL, '/users',          NOW()),
(23, 'user:manage',        '用户管理',   'API', NULL, '/users',          NOW()),
(24, 'role:manage',        '角色管理',   'API', NULL, '/users/roles',    NOW()),
(25, 'knowledge:manage',  '知识库管理', 'API', NULL, '/knowledge',      NOW()),
(26, 'knowledge:query',   '知识库查询', 'API', NULL, '/knowledge',      NOW());

-- ---------- 角色-权限 ----------
-- ADMIN: 全部
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT 1, id FROM sys_permission;

-- MANAGER
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
(2,1),(2,2),(2,3),(2,5),(2,6),(2,7),(2,9),(2,10),(2,11),(2,12),(2,13),(2,14),(2,15),(2,16),(2,17),(2,19),(2,20),(2,21),(2,25),(2,26);

-- ENGINEER
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
(3,1),(3,5),(3,9),(3,13),(3,14),(3,15),(3,18),(3,20),(3,25),(3,26);

-- VIEWER
INSERT INTO sys_role_permission (role_id, permission_id) VALUES
(4,1),(4,5),(4,9),(4,11),(4,13),(4,15),(4,20),(4,21),(4,26);

-- ---------- 站点(10) ----------
INSERT INTO device_site (id, site_code, site_name, region, address, manager_name, manager_phone, status, created_at, updated_at) VALUES
(1,  'SITE-BJ-01', '北京亦庄数据中心', '华北', '北京市亦庄经济开发区科谷路1号',   '张志强', '13800000001', 'ACTIVE',   NOW(), NOW()),
(2,  'SITE-SH-01', '上海张江机房',     '华东', '上海市浦东新区张江路200号',       '李伟',   '13800000002', 'ACTIVE',   NOW(), NOW()),
(3,  'SITE-GZ-01', '广州天河枢纽',     '华南', '广州市天河区天润路33号',          '陈海',   '13800000003', 'ACTIVE',   NOW(), NOW()),
(4,  'SITE-CD-01', '成都天府信息港',   '西南', '成都市天府新区天府大道南段',      '王磊',   '13800000004', 'ACTIVE',   NOW(), NOW()),
(5,  'SITE-XA-01', '西安高新基地',     '西北', '西安市高新区科技路38号',         '刘洋',   '13800000005', 'ACTIVE',   NOW(), NOW()),
(6,  'SITE-WH-01', '武汉光谷中心',     '华中', '武汉市东湖高新区光谷大道',        '赵峰',   '13800000006', 'ACTIVE',   NOW(), NOW()),
(7,  'SITE-HZ-01', '杭州云栖机房',     '华东', '杭州市西湖区云栖小镇',            '孙明',   '13800000007', 'ACTIVE',   NOW(), NOW()),
(8,  'SITE-NJ-01', '南京江宁变电站',   '华东', '南京市江宁区将军大道',            '周强',   '13800000008', 'ACTIVE',   NOW(), NOW()),
(9,  'SITE-TJ-01', '天津滨海基站群',   '华北', '天津市滨海新区第二大街',          '吴军',   '13800000009', 'INACTIVE', NOW(), NOW()),
(10, 'SITE-CQ-01', '重庆两江制造园',   '西南', '重庆市渝北区两江新区龙兴',        '郑勇',   '13800000010', 'ACTIVE',   NOW(), NOW());

-- ---------- 设备(30 台,覆盖各类型与站点) ----------
INSERT INTO device_asset (id, device_code, device_name, device_type, site_id, status, manufacturer, model, purchase_date, responsible_user_id, created_at, updated_at) VALUES
(1,  'SRV-BJ-001', '业务服务器-01', 'SERVER',  1, 'NORMAL', 'Dell',      'PowerEdge R750',  '2022-03-01', 3, NOW(), NOW()),
(2,  'SRV-BJ-002', '业务服务器-02', 'SERVER',  1, 'NORMAL', 'Dell',      'PowerEdge R750',  '2022-03-01', 3, NOW(), NOW()),
(3,  'SRV-BJ-003', '数据库服务器',  'SERVER',  1, 'ALARM',  'Huawei',    'TaiShan 2280',    '2022-06-15', 3, NOW(), NOW()),
(4,  'SW-BJ-001',  '核心交换机-BJ', 'SWITCH',  1, 'NORMAL', 'Huawei',    'CE6856',          '2022-01-10', 3, NOW(), NOW()),
(5,  'PWR-BJ-001', 'UPS电源-BJ',    'POWER',   1, 'NORMAL', 'APC',       'Symmetra LX',     '2021-12-01', 3, NOW(), NOW()),
(6,  'SRV-SH-001', '业务服务器-SH1', 'SERVER',  2, 'NORMAL', 'Lenovo',    'SR650',           '2022-04-01', 3, NOW(), NOW()),
(7,  'SRV-SH-002', '缓存服务器-SH', 'SERVER',  2, 'NORMAL', 'Lenovo',    'SR650',           '2022-04-01', 3, NOW(), NOW()),
(8,  'SW-SH-001',  '汇聚交换机-SH', 'SWITCH',  2, 'NORMAL', 'H3C',       'S6520',           '2022-02-01', 3, NOW(), NOW()),
(9,  'NET-SH-001', '路由器-SH',     'NETWORK', 2, 'NORMAL', 'Cisco',     'ASR 1000',        '2022-01-20', 3, NOW(), NOW()),
(10, 'SEN-SH-001', '温湿度传感-SH', 'SENSOR',  2, 'NORMAL', 'Unknown',   'TH-200',          '2023-01-01', 3, NOW(), NOW()),
(11, 'SRV-GZ-001', '应用服务器-GZ', 'SERVER',  3, 'ALARM',  'Huawei',    '2288H V5',        '2022-05-01', 3, NOW(), NOW()),
(12, 'SW-GZ-001',  '接入交换机-GZ', 'SWITCH',  3, 'NORMAL', 'H3C',       'S5120',           '2022-03-01', 3, NOW(), NOW()),
(13, 'PWR-GZ-001', '配电柜-GZ',     'POWER',   3, 'NORMAL', 'ABB',       'MNS',             '2021-11-01', 3, NOW(), NOW()),
(14, 'SRV-CD-001', '分析服务器-CD', 'SERVER',  4, 'NORMAL', 'Inspur',    'NF5280',          '2022-07-01', 3, NOW(), NOW()),
(15, 'SW-CD-001',  '核心交换机-CD', 'SWITCH',  4, 'NORMAL', 'Huawei',    'CE12800',         '2022-06-01', 3, NOW(), NOW()),
(16, 'PWR-CD-001', 'UPS电源-CD',    'POWER',   4, 'NORMAL', 'APC',       'Smart-UPS',       '2022-08-01', 3, NOW(), NOW()),
(17, 'SRV-XA-001', '日志服务器-XA', 'SERVER',  5, 'NORMAL', 'Dell',      'R740',            '2022-09-01', 3, NOW(), NOW()),
(18, 'SW-XA-001',  '汇聚交换机-XA', 'SWITCH',  5, 'NORMAL', 'H3C',       'S5560',           '2022-09-01', 3, NOW(), NOW()),
(19, 'SEN-XA-001', '电压传感-XA',   'SENSOR',  5, 'NORMAL', 'Unknown',   'VT-100',          '2023-01-01', 3, NOW(), NOW()),
(20, 'SRV-WH-001', '业务服务器-WH', 'SERVER',  6, 'NORMAL', 'Lenovo',    'SR650',           '2022-10-01', 3, NOW(), NOW()),
(21, 'SW-WH-001',  '接入交换机-WH', 'SWITCH',  6, 'NORMAL', 'H3C',       'S5130',           '2022-10-01', 3, NOW(), NOW()),
(22, 'NET-WH-001', '路由器-WH',     'NETWORK', 6, 'NORMAL', 'Cisco',     'ISR 4000',        '2022-10-01', 3, NOW(), NOW()),
(23, 'SRV-HZ-001', '云节点服务器-HZ','SERVER', 7, 'NORMAL', 'Alibaba',   'ECS-物理机',      '2023-01-01', 3, NOW(), NOW()),
(24, 'SW-HZ-001',  '核心交换机-HZ', 'SWITCH',  7, 'NORMAL', 'Huawei',    'CE6800',          '2023-01-01', 3, NOW(), NOW()),
(25, 'PWR-NJ-001', '主变压器-NJ',   'POWER',   8, 'NORMAL', 'ABB',       'TRS-500',         '2021-06-01', 3, NOW(), NOW()),
(26, 'SEN-NJ-001', '电流传感-NJ',   'SENSOR',  8, 'NORMAL', 'Unknown',   'CT-300',          '2023-01-01', 3, NOW(), NOW()),
(27, 'PWR-CQ-001', '配电柜-CQ',     'POWER',   10, 'NORMAL', 'ABB',      'MNS2',            '2021-09-01', 3, NOW(), NOW()),
(28, 'SEN-CQ-001', '温度传感-CQ',   'SENSOR',  10, 'NORMAL', 'Unknown',  'TT-150',          '2023-01-01', 3, NOW(), NOW()),
(29, 'SRV-CQ-001', '制造系统服务器','SERVER',  10, 'NORMAL', 'Inspur',   'NF5270',          '2022-11-01', 3, NOW(), NOW()),
(30, 'SW-CQ-001',  '工业交换机-CQ', 'SWITCH',  10, 'NORMAL', 'Moxa',     'EDS-510',         '2022-11-01', 3, NOW(), NOW());

-- ---------- 告警规则(6) ----------
INSERT INTO alarm_rule (id, rule_name, device_type, metric_type, operator, threshold, alarm_level, enabled, description, created_at, updated_at) VALUES
(1, '服务器CPU使用率过高', 'SERVER',  'cpu_usage',    '>', 85,  'WARNING',  1, 'CPU 持续高位触发警告', NOW(), NOW()),
(2, '服务器温度过高',       'SERVER',  'temperature',  '>', 75,  'CRITICAL', 1, '机房温度异常需立即处理', NOW(), NOW()),
(3, '交换机丢包率过高',     'SWITCH',  'packet_loss',  '>', 5,   'WARNING',  1, '网络丢包影响业务',     NOW(), NOW()),
(4, '设备电压异常',         'POWER',   'voltage',      '<', 190, 'CRITICAL', 1, '电压低于安全阈值',     NOW(), NOW()),
(5, '内存使用率过高',       'SERVER',  'memory_usage', '>', 90,  'WARNING',  1, '内存压力告警',         NOW(), NOW()),
(6, '磁盘使用率过高',       'SERVER',  'disk_usage',   '>', 88,  'WARNING',  1, '磁盘空间紧张',         NOW(), NOW());

-- ---------- 监控数据(用存储过程批量生成约 3000 条) ----------
DROP PROCEDURE IF EXISTS gen_metrics;
DELIMITER $$
CREATE PROCEDURE gen_metrics()
BEGIN
  DECLARE i INT DEFAULT 0;
  DECLARE d INT;
  DECLARE m INT;
  DECLARE v DECIMAL(10,2);
  DECLARE t DATETIME;
  WHILE i < 3000 DO
    SET d = 1 + FLOOR(RAND() * 30);
    SET m = 1 + FLOOR(RAND() * 6);
    SET t = DATE_SUB(NOW(), INTERVAL FLOOR(RAND()*72) HOUR);
    CASE m
      WHEN 1 THEN SET v = ROUND(20 + RAND()*70, 2);
      WHEN 2 THEN SET v = ROUND(30 + RAND()*55, 2);
      WHEN 3 THEN SET v = ROUND(220 + RAND()*30 - RAND()*60, 2);
      WHEN 4 THEN SET v = ROUND(RAND()*8, 2);
      WHEN 5 THEN SET v = ROUND(30 + RAND()*65, 2);
      WHEN 6 THEN SET v = ROUND(30 + RAND()*65, 2);
      ELSE SET v = 0;
    END CASE;
    INSERT INTO device_metric (device_id, metric_type, metric_value, unit, collect_time, created_at) VALUES
      (d, ELT(m,'cpu_usage','temperature','voltage','packet_loss','memory_usage','disk_usage'),
       v, ELT(m,'%','C','V','%','%','%'), t, NOW());
    SET i = i + 1;
  END WHILE;
END$$
DELIMITER ;
CALL gen_metrics();
DROP PROCEDURE gen_metrics;

-- ---------- 告警记录(8 条,部分已关闭) ----------
INSERT INTO alarm_record (id, alarm_no, device_id, rule_id, alarm_level, alarm_content, metric_type, metric_value, status, handled_by, handled_at, close_reason, created_at, updated_at) VALUES
(1, 'ALM-20260620-001', 3,  1, 'WARNING',  '设备 SRV-BJ-003 CPU 使用率 92.3% 超阈值 85%',       'cpu_usage',    92.30, 'PROCESSING', 3, NOW(), NULL,                                  NOW(), NOW()),
(2, 'ALM-20260620-002', 3,  2, 'CRITICAL', '设备 SRV-BJ-003 温度 78.5C 超阈值 75C',              'temperature',  78.50, 'UNHANDLED',  NULL, NULL, NULL,                                 NOW(), NOW()),
(3, 'ALM-20260621-001', 11, 1, 'WARNING',  '设备 SRV-GZ-001 CPU 使用率 88.1% 超阈值 85%',        'cpu_usage',    88.10, 'PROCESSING', 3, NOW(), NULL,                                  NOW(), NOW()),
(4, 'ALM-20260621-002', 11, 5, 'WARNING',  '设备 SRV-GZ-001 内存使用率 93.2% 超阈值 90%',        'memory_usage', 93.20, 'UNHANDLED',  NULL, NULL, NULL,                                 NOW(), NOW()),
(5, 'ALM-20260618-001', 25, 4, 'CRITICAL', '设备 PWR-NJ-001 电压 185V 低于阈值 190V',             'voltage',     185.00, 'CLOSED',     2, DATE_SUB(NOW(), INTERVAL 2 DAY), '检修完成,电压恢复', DATE_SUB(NOW(), INTERVAL 2 DAY), NOW()),
(6, 'ALM-20260615-001', 1,  6, 'WARNING',  '设备 SRV-BJ-001 磁盘使用率 90.5% 超阈值 88%',        'disk_usage',   90.50, 'CLOSED',     2, DATE_SUB(NOW(), INTERVAL 5 DAY), '扩容后清理日志',     DATE_SUB(NOW(), INTERVAL 5 DAY), NOW()),
(7, 'ALM-20260622-001', 1,  1, 'WARNING',  '设备 SRV-BJ-001 CPU 使用率 86.7% 超阈值 85%',        'cpu_usage',    86.70, 'CLOSED',     2, DATE_SUB(NOW(), INTERVAL 1 DAY), '业务峰值正常回落',   DATE_SUB(NOW(), INTERVAL 1 DAY), NOW()),
(8, 'ALM-20260623-001', 11, 2, 'CRITICAL', '设备 SRV-GZ-001 温度 76.8C 超阈值 75C',              'temperature',  76.80, 'UNHANDLED',  NULL, NULL, NULL,                                 NOW(), NOW());

-- ---------- 工单(5 条) ----------
INSERT INTO work_order (id, order_no, alarm_id, device_id, title, description, priority, status, creator_id, assignee_id, review_user_id, process_result, finished_at, created_at, updated_at) VALUES
(1, 'WO-20260620-001', 1, 3,  '处理SRV-BJ-003 CPU过高',     'CPU 持续 92%,需排查进程',         'HIGH',     'PROCESSING',      2, 3, NULL, NULL, NULL,                                            NOW(), NOW()),
(2, 'WO-20260621-001', 3, 11, '处理SRV-GZ-001 CPU过高',     'CPU 88%,排查业务负载',            'HIGH',     'PENDING_REVIEW',  2, 3, 2,    '定位到定时任务堆积,已优化限流', NOW(),                                           NOW(), NOW()),
(3, 'WO-20260618-001', 5, 25, '检修PWR-NJ-001 电压异常',    '电压 185V,需现场检修',            'URGENT',   'CLOSED',          2, 3, 2,    '更换稳压模块,电压恢复 220V',   DATE_SUB(NOW(), INTERVAL 2 DAY),                  NOW(), NOW()),
(4, 'WO-20260615-001', 6, 1,  '清理SRV-BJ-001 磁盘空间',    '磁盘 90%,清理日志与临时文件',     'MEDIUM',   'CLOSED',          1, 3, 2,    '清理日志 30G,磁盘降至 62%',     DATE_SUB(NOW(), INTERVAL 5 DAY),                  NOW(), NOW()),
(5, 'WO-20260622-001', 7, 1,  '复核SRV-BJ-001 CPU波动',     '业务峰值CPU短暂超阈值',          'LOW',      'CLOSED',          2, 3, 2,    '确认业务正常,无异常',          DATE_SUB(NOW(), INTERVAL 1 DAY),                  NOW(), NOW());

-- ---------- 工单流转日志 ----------
INSERT INTO work_order_log (work_order_id, operator_id, from_status, to_status, operation, remark, created_at) VALUES
(1, 2, 'PENDING_ASSIGN', 'PROCESSING',     '派单',   '指派给运维工程师',       NOW()),
(2, 2, 'PENDING_ASSIGN', 'PROCESSING',     '派单',   '指派给运维工程师',       NOW()),
(2, 3, 'PROCESSING',     'PENDING_REVIEW', '提交结果','已优化定时任务限流',     NOW()),
(3, 2, 'PENDING_ASSIGN', 'PROCESSING',     '派单',   '紧急检修',               DATE_SUB(NOW(), INTERVAL 3 DAY)),
(3, 3, 'PROCESSING',     'PENDING_REVIEW', '提交结果','更换稳压模块',           DATE_SUB(NOW(), INTERVAL 2 DAY)),
(3, 2, 'PENDING_REVIEW','CLOSED',          '审核通过','电压恢复正常',          DATE_SUB(NOW(), INTERVAL 2 DAY)),
(4, 1, 'PENDING_ASSIGN', 'PROCESSING',     '派单',   '清理磁盘',               DATE_SUB(NOW(), INTERVAL 6 DAY)),
(4, 3, 'PROCESSING',     'PENDING_REVIEW', '提交结果','清理日志30G',           DATE_SUB(NOW(), INTERVAL 5 DAY)),
(4, 2, 'PENDING_REVIEW','CLOSED',          '审核通过','磁盘降至62%',           DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5, 2, 'PENDING_ASSIGN', 'PROCESSING',     '派单',   '复核',                   DATE_SUB(NOW(), INTERVAL 2 DAY)),
(5, 3, 'PROCESSING',     'PENDING_REVIEW', '提交结果','业务正常',             DATE_SUB(NOW(), INTERVAL 1 DAY)),
(5, 2, 'PENDING_REVIEW','CLOSED',          '审核通过','确认无异常',           DATE_SUB(NOW(), INTERVAL 1 DAY));
