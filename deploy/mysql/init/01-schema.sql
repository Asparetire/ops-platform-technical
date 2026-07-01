-- ============================================================
-- 企业级设备运维与智能告警平台 - 数据库表结构
-- 字符集: utf8mb4 / utf8mb4_unicode_ci
-- ============================================================

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ---------- 用户与权限 ----------
CREATE TABLE sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE COMMENT '登录账号',
    password VARCHAR(255) NOT NULL COMMENT 'BCrypt 加密密码',
    real_name VARCHAR(64) COMMENT '真实姓名',
    phone VARCHAR(32) COMMENT '手机号',
    email VARCHAR(128) COMMENT '邮箱',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    deleted TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户';

CREATE TABLE sys_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(64) NOT NULL UNIQUE COMMENT '角色编码',
    role_name VARCHAR(64) NOT NULL COMMENT '角色名称',
    description VARCHAR(255),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统角色';

CREATE TABLE sys_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    permission_code VARCHAR(128) NOT NULL UNIQUE COMMENT '权限编码',
    permission_name VARCHAR(128) NOT NULL COMMENT '权限名称',
    type VARCHAR(32) NOT NULL COMMENT 'MENU / BUTTON / API',
    parent_id BIGINT,
    path VARCHAR(255),
    created_at DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统权限';

CREATE TABLE sys_user_role (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户-角色关联';

CREATE TABLE sys_role_permission (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_id BIGINT NOT NULL,
    permission_id BIGINT NOT NULL,
    UNIQUE KEY uk_role_permission (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色-权限关联';

-- ---------- 站点 ----------
CREATE TABLE device_site (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    site_code VARCHAR(64) NOT NULL UNIQUE COMMENT '站点编号',
    site_name VARCHAR(128) NOT NULL COMMENT '站点名称',
    region VARCHAR(128) COMMENT '区域',
    address VARCHAR(255) COMMENT '详细地址',
    manager_name VARCHAR(64) COMMENT '负责人姓名',
    manager_phone VARCHAR(32) COMMENT '负责人电话',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE / INACTIVE',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_region_status (region, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备站点';

-- ---------- 设备资产 ----------
CREATE TABLE device_asset (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    device_code VARCHAR(64) NOT NULL UNIQUE COMMENT '设备编号',
    device_name VARCHAR(128) NOT NULL COMMENT '设备名称',
    device_type VARCHAR(32) NOT NULL COMMENT 'SERVER/SWITCH/SENSOR/POWER/NETWORK',
    site_id BIGINT NOT NULL COMMENT '所属站点',
    status VARCHAR(32) NOT NULL DEFAULT 'NORMAL' COMMENT 'NORMAL/ALARM/REPAIRING/DISABLED',
    manufacturer VARCHAR(128) COMMENT '厂商',
    model VARCHAR(128) COMMENT '型号',
    purchase_date DATE COMMENT '采购日期',
    responsible_user_id BIGINT COMMENT '责任人',
    deleted TINYINT NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_site_status (site_id, status),
    KEY idx_type_status (device_type, status),
    KEY idx_responsible_user (responsible_user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备资产';

-- ---------- 监控数据 ----------
CREATE TABLE device_metric (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    device_id BIGINT NOT NULL,
    metric_type VARCHAR(64) NOT NULL COMMENT 'cpu_usage/temperature/voltage/packet_loss/memory_usage/disk_usage',
    metric_value DECIMAL(10,2) NOT NULL,
    unit VARCHAR(32),
    collect_time DATETIME NOT NULL,
    created_at DATETIME NOT NULL,
    KEY idx_device_time (device_id, collect_time),
    KEY idx_metric_time (metric_type, collect_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='设备监控指标';

-- ---------- 告警规则 ----------
CREATE TABLE alarm_rule (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    rule_name VARCHAR(128) NOT NULL COMMENT '规则名称',
    device_type VARCHAR(32) NOT NULL COMMENT '适用设备类型',
    metric_type VARCHAR(64) NOT NULL COMMENT '指标类型',
    operator VARCHAR(8) NOT NULL COMMENT '>/>=/</<=/==/!=',
    threshold DECIMAL(10,2) NOT NULL COMMENT '阈值',
    alarm_level VARCHAR(32) NOT NULL COMMENT 'INFO/WARNING/CRITICAL',
    enabled TINYINT NOT NULL DEFAULT 1 COMMENT '是否启用',
    description VARCHAR(255),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_device_metric_enabled (device_type, metric_type, enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='告警规则';

-- ---------- 告警记录 ----------
CREATE TABLE alarm_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    alarm_no VARCHAR(64) NOT NULL UNIQUE COMMENT '告警编号',
    device_id BIGINT NOT NULL,
    rule_id BIGINT NOT NULL,
    alarm_level VARCHAR(32) NOT NULL COMMENT 'INFO/WARNING/CRITICAL',
    alarm_content VARCHAR(512) NOT NULL COMMENT '告警内容',
    metric_type VARCHAR(64) NOT NULL,
    metric_value DECIMAL(10,2) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'UNHANDLED' COMMENT 'UNHANDLED/PROCESSING/CLOSED',
    handled_by BIGINT,
    handled_at DATETIME,
    close_reason VARCHAR(512),
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_device_status (device_id, status),
    KEY idx_level_status_time (alarm_level, status, created_at),
    KEY idx_rule_device_status (rule_id, device_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='告警记录';

-- ---------- 工单 ----------
CREATE TABLE work_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL UNIQUE COMMENT '工单编号',
    alarm_id BIGINT COMMENT '关联告警',
    device_id BIGINT NOT NULL,
    title VARCHAR(128) NOT NULL,
    description TEXT,
    priority VARCHAR(32) NOT NULL DEFAULT 'MEDIUM' COMMENT 'LOW/MEDIUM/HIGH/URGENT',
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING_ASSIGN' COMMENT 'PENDING_ASSIGN/PROCESSING/PENDING_REVIEW/CLOSED/CANCELLED',
    creator_id BIGINT NOT NULL,
    assignee_id BIGINT COMMENT '处理人',
    review_user_id BIGINT COMMENT '审核人',
    process_result TEXT,
    finished_at DATETIME,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    KEY idx_status_priority (status, priority),
    KEY idx_assignee_status (assignee_id, status),
    KEY idx_alarm_id (alarm_id),
    KEY idx_device_id (device_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单';

CREATE TABLE work_order_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    work_order_id BIGINT NOT NULL,
    operator_id BIGINT NOT NULL,
    from_status VARCHAR(32),
    to_status VARCHAR(32) NOT NULL,
    operation VARCHAR(128) NOT NULL COMMENT '操作描述',
    remark VARCHAR(512),
    created_at DATETIME NOT NULL,
    KEY idx_order_time (work_order_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='工单流转日志';

-- ---------- 操作审计日志 ----------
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
    result_status VARCHAR(32) COMMENT 'SUCCESS / FAIL',
    error_message TEXT,
    created_at DATETIME NOT NULL,
    KEY idx_operator_time (operator_id, created_at),
    KEY idx_module_time (module_name, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作审计日志';

SET FOREIGN_KEY_CHECKS = 1;
