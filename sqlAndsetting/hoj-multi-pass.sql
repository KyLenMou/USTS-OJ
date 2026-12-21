-- =====================================================================
-- USTS-OJ Multi-Pass (ICPC / DOMjudge Multi-Pass) 数据库增量升级脚本（幂等）
-- 适用环境：MySQL 8.0（兼容 log_bin=ON 且 log_bin_trust_function_creators=OFF）
-- =====================================================================

-- 1. 条件新增 problem.max_passes 字段（默认 2，范围 2-16）
SET @has_max_passes := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'problem'
      AND COLUMN_NAME = 'max_passes'
);
SET @sql_add_max_passes := IF(
    @has_max_passes = 0,
    'ALTER TABLE `problem` ADD COLUMN `max_passes` int(11) DEFAULT 2 COMMENT ''multi-pass通信题最大运行轮数(2-16)'' AFTER `judge_mode`',
    'SELECT ''problem.max_passes already exists, skipped'' AS migration_info'
);
PREPARE stmt_add_max_passes FROM @sql_add_max_passes;
EXECUTE stmt_add_max_passes;
DEALLOCATE PREPARE stmt_add_max_passes;

-- 2. 更新 problem.judge_mode 字段注释，加入 multi-pass（天然幂等）
ALTER TABLE `problem`
    MODIFY COLUMN `judge_mode` varchar(255) DEFAULT 'default' COMMENT '题目评测模式,default、spj、interactive、multi-pass';

-- =====================================================================
-- 回滚 SQL（如需回滚，请取消以下语句注释后执行）
-- =====================================================================
-- ALTER TABLE `problem`
--     DROP COLUMN `max_passes`;
--
-- ALTER TABLE `problem`
--     MODIFY COLUMN `judge_mode` varchar(255) DEFAULT 'default' COMMENT '题目评测模式,default、spj、interactive';
