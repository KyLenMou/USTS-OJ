-- =====================================================================
-- USTS-OJ Multi-Pass (ICPC / DOMjudge Multi-Pass) 数据库升级脚本
-- =====================================================================

-- 1. 为 problem 表新增 max_passes 字段（默认 2，范围 2-16）
ALTER TABLE `problem`
    ADD COLUMN `max_passes` int(11) DEFAULT 2 COMMENT 'multi-pass通信题最大运行轮数(2-16)' AFTER `judge_mode`;

-- 2. 更新 problem.judge_mode 字段注释，加入 multi-pass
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
