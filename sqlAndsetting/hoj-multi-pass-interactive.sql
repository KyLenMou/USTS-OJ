-- =====================================================================
-- USTS-OJ Multi-Pass + Interactive 数据库增量升级脚本（幂等）
-- 适用环境：MySQL 8.0（兼容 log_bin=ON 且 log_bin_trust_function_creators=OFF）
-- =====================================================================

-- 1. 条件新增 problem.is_multi_pass_interactive 字段（仅 judge_mode='multi-pass' 时生效）
SET @has_mp_interactive := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'problem'
      AND COLUMN_NAME = 'is_multi_pass_interactive'
);
SET @has_max_passes := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'problem'
      AND COLUMN_NAME = 'max_passes'
);
SET @sql_add_mp_interactive := IF(
    @has_mp_interactive = 0,
    IF(
        @has_max_passes > 0,
        'ALTER TABLE `problem` ADD COLUMN `is_multi_pass_interactive` tinyint(1) DEFAULT 0 COMMENT ''multi-pass通信题是否启用轮内交互(0否,1是)'' AFTER `max_passes`',
        'ALTER TABLE `problem` ADD COLUMN `is_multi_pass_interactive` tinyint(1) DEFAULT 0 COMMENT ''multi-pass通信题是否启用轮内交互(0否,1是)'''
    ),
    'SELECT ''problem.is_multi_pass_interactive already exists, skipped'' AS migration_info'
);
PREPARE stmt_add_mp_interactive FROM @sql_add_mp_interactive;
EXECUTE stmt_add_mp_interactive;
DEALLOCATE PREPARE stmt_add_mp_interactive;

-- =====================================================================
-- 回滚 SQL（如需回滚，请取消以下语句注释后执行）
-- =====================================================================
-- ALTER TABLE `problem`
--     DROP COLUMN `is_multi_pass_interactive`;
