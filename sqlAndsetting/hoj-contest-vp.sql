-- =====================================================================
-- USTS-OJ 比赛虚拟参赛（Contest Virtual Participation / VP）增量升级脚本（幂等）
-- 适用环境：MySQL 5.7 / 8.0（无存储过程，兼容 log_bin=ON 且 log_bin_trust_function_creators=OFF）
-- =====================================================================

SET NAMES utf8mb4;

-- 1. 创建比赛虚拟参赛场次表 contest_vp
CREATE TABLE IF NOT EXISTS `contest_vp` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT 'VP场次主键ID',
  `cid` bigint(20) unsigned NOT NULL COMMENT '比赛ID',
  `uid` varchar(32) NOT NULL COMMENT '用户UUID',
  `start_time` datetime NOT NULL COMMENT 'VP开始时间（支持立即开始或预约未来时间）',
  `end_time` datetime NOT NULL COMMENT 'VP计划结束时间（start_time + contest.duration）',
  `status` tinyint(4) NOT NULL DEFAULT '0' COMMENT '0:正常(待开赛/进行中/自然结束), 1:手动提前结束, 2:重开归档, 3:未开赛取消预约',
  `actual_end_time` datetime DEFAULT NULL COMMENT '手动提前结束时的实际结束时间',
  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_contest_vp_cid_uid` (`cid`, `uid`, `id`),
  KEY `idx_contest_vp_cid_status` (`cid`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='比赛虚拟参赛(VP)场次记录表';

-- 2. 条件新增 contest.allow_vp 字段（默认 1 开启，后台支持按场次单独开关）
SET @has_contest_allow_vp := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'contest'
    AND COLUMN_NAME = 'allow_vp'
);
SET @sql_add_contest_allow_vp := IF(
  @has_contest_allow_vp = 0,
  'ALTER TABLE `contest` ADD COLUMN `allow_vp` tinyint(1) NOT NULL DEFAULT ''1'' COMMENT ''是否允许赛后虚拟参赛(VP)'' AFTER `allow_end_submit`',
  'SELECT ''contest.allow_vp already exists, skipped'' AS migration_info'
);
PREPARE stmt_add_contest_allow_vp FROM @sql_add_contest_allow_vp;
EXECUTE stmt_add_contest_allow_vp;
DEALLOCATE PREPARE stmt_add_contest_allow_vp;

-- 3. 条件新增 contest_record.vp_id 字段（隔离正式赛榜单、一血与奖项，避免数据污染）
SET @has_record_vp_id := (
  SELECT COUNT(*)
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'contest_record'
    AND COLUMN_NAME = 'vp_id'
);
SET @sql_add_record_vp_id := IF(
  @has_record_vp_id = 0,
  'ALTER TABLE `contest_record` ADD COLUMN `vp_id` bigint(20) unsigned DEFAULT NULL COMMENT ''关联VP场次ID，正式赛与普通赛后提交为NULL'' AFTER `checked`',
  'SELECT ''contest_record.vp_id already exists, skipped'' AS migration_info'
);
PREPARE stmt_add_record_vp_id FROM @sql_add_record_vp_id;
EXECUTE stmt_add_record_vp_id;
DEALLOCATE PREPARE stmt_add_record_vp_id;

-- 4. 条件新增 contest_record (cid, vp_id) 联合索引
SET @has_idx_record_vp := (
  SELECT COUNT(*)
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'contest_record'
    AND INDEX_NAME = 'idx_contest_record_vp_id'
);
SET @sql_add_idx_record_vp := IF(
  @has_idx_record_vp = 0,
  'ALTER TABLE `contest_record` ADD KEY `idx_contest_record_vp_id` (`cid`, `vp_id`)',
  'SELECT ''idx_contest_record_vp_id already exists, skipped'' AS migration_info'
);
PREPARE stmt_add_idx_record_vp FROM @sql_add_idx_record_vp;
EXECUTE stmt_add_idx_record_vp;
DEALLOCATE PREPARE stmt_add_idx_record_vp;

-- =====================================================================
-- 回滚 SQL（如需回滚，请取消以下语句注释后执行）
-- DROP INDEX `idx_contest_record_vp_id` ON `contest_record`;
-- ALTER TABLE `contest_record` DROP COLUMN `vp_id`;
-- ALTER TABLE `contest` DROP COLUMN `allow_vp`;
-- DROP TABLE IF EXISTS `contest_vp`;
-- =====================================================================
