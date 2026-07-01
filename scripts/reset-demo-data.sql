-- 重置演示数据:清空业务表(保留用户/角色/权限结构),便于重新生成
SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE device_metric;
TRUNCATE TABLE work_order_log;
TRUNCATE TABLE work_order;
TRUNCATE TABLE alarm_record;
TRUNCATE TABLE device_asset;
TRUNCATE TABLE device_site;
TRUNCATE TABLE alarm_rule;
SET FOREIGN_KEY_CHECKS = 1;
-- 重新执行 deploy/mysql/init/02-data.sql 即可恢复演示数据
