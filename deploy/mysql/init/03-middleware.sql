-- Redis / Kafka / MinIO middleware integration schema (v0.4.0)
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS event_outbox (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id VARCHAR(64) NOT NULL UNIQUE COMMENT '领域事件唯一标识',
    event_type VARCHAR(128) NOT NULL,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id VARCHAR(64) NOT NULL,
    payload JSON NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/RETRY/SENT/DEAD',
    retry_count INT NOT NULL DEFAULT 0,
    next_retry_at DATETIME,
    last_error VARCHAR(1000),
    sent_at DATETIME,
    created_at DATETIME NOT NULL,
    KEY idx_outbox_relay (status, next_retry_at, id),
    KEY idx_outbox_aggregate (aggregate_type, aggregate_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='Kafka 事务 Outbox';

CREATE TABLE IF NOT EXISTS knowledge_document (
    doc_id VARCHAR(64) PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(32) NOT NULL,
    object_name VARCHAR(512) NOT NULL UNIQUE COMMENT 'MinIO 对象键',
    file_size BIGINT NOT NULL,
    chunk_count INT NOT NULL,
    uploaded_by BIGINT,
    created_at DATETIME NOT NULL,
    KEY idx_knowledge_created (created_at),
    KEY idx_knowledge_uploader (uploaded_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='知识库文档元数据';

-- 数据库唯一约束作为 Redis 分布式锁之外的最终并发防线。
SET @alarm_dedup_column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'alarm_record'
      AND COLUMN_NAME = 'active_dedup_key'
);
SET @alarm_dedup_sql = IF(
    @alarm_dedup_column_exists = 0,
    'ALTER TABLE alarm_record ADD COLUMN active_dedup_key VARCHAR(128) GENERATED ALWAYS AS (CASE WHEN status IN (''UNHANDLED'', ''PROCESSING'') THEN CONCAT(device_id, '':'', rule_id) ELSE NULL END) STORED, ADD UNIQUE KEY uk_alarm_active_dedup (active_dedup_key)',
    'SELECT 1'
);
PREPARE alarm_dedup_stmt FROM @alarm_dedup_sql;
EXECUTE alarm_dedup_stmt;
DEALLOCATE PREPARE alarm_dedup_stmt;

SET @work_order_active_column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'work_order'
      AND COLUMN_NAME = 'active_alarm_id'
);
SET @work_order_active_sql = IF(
    @work_order_active_column_exists = 0,
    'ALTER TABLE work_order ADD COLUMN active_alarm_id BIGINT GENERATED ALWAYS AS (CASE WHEN alarm_id IS NOT NULL AND status IN (''PENDING_ASSIGN'', ''PROCESSING'', ''PENDING_REVIEW'') THEN alarm_id ELSE NULL END) STORED, ADD UNIQUE KEY uk_work_order_active_alarm (active_alarm_id)',
    'SELECT 1'
);
PREPARE work_order_active_stmt FROM @work_order_active_sql;
EXECUTE work_order_active_stmt;
DEALLOCATE PREPARE work_order_active_stmt;
