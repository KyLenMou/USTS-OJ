-- =====================================================================
-- USTS-OJ Multi-Pass + Interactive 数据库升级脚本
-- =====================================================================

-- 1. 为 problem 表新增 is_multi_pass_interactive 字段（仅 judge_mode='multi-pass' 时生效）
ALTER TABLE `problem`
    ADD COLUMN `is_multi_pass_interactive` tinyint(1) DEFAULT 0 COMMENT 'multi-pass通信题是否启用轮内交互(0否,1是)' AFTER `max_passes`;

-- =====================================================================
-- 回滚 SQL（如需回滚，请取消以下语句注释后执行）
-- =====================================================================
-- ALTER TABLE `problem`
--     DROP COLUMN `is_multi_pass_interactive`;
