USE `hoj`;

/*
* 2021.08.07 修改OI题目得分在OI排行榜新计分字段 分数计算为：OI题目总得分*0.1+2*题目难度
*/
DROP PROCEDURE
IF EXISTS judge_Add_oi_rank_score;
DELIMITER $$
 
CREATE PROCEDURE judge_Add_oi_rank_score ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'judge'
	AND column_name = 'oi_rank'
) THEN
	ALTER TABLE judge ADD COLUMN oi_rank INT(11) NULL COMMENT '该题在OI排行榜的分数';
END
IF ; END$$
 
DELIMITER ; 
CALL judge_Add_oi_rank_score ;

DROP PROCEDURE judge_Add_oi_rank_score;

/*
* 2021.08.08 增加vjudge_submit_id在vjudge判题获取提交id后存储，当等待结果超时，下次重判时可用该提交id直接获取结果。
			 同时vjudge_username、vjudge_password分别记录提交账号密码
*/
DROP PROCEDURE
IF EXISTS judge_Add_vjudge_submit_id;
DELIMITER $$
 
CREATE PROCEDURE judge_Add_vjudge_submit_id ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'judge'
	AND column_name = 'vjudge_submit_id'
) THEN
	ALTER TABLE judge ADD COLUMN vjudge_submit_id BIGINT UNSIGNED NULL  COMMENT 'vjudge判题在其它oj的提交id';
	ALTER TABLE judge ADD COLUMN vjudge_username VARCHAR(255) NULL  COMMENT 'vjudge判题在其它oj的提交用户名';
	ALTER TABLE judge ADD COLUMN vjudge_password VARCHAR(255) NULL  COMMENT 'vjudge判题在其它oj的提交账号密码';
END
IF ; END$$
 
DELIMITER ; 
CALL judge_Add_vjudge_submit_id ;

DROP PROCEDURE judge_Add_vjudge_submit_id;


/*
* 2021.09.21 比赛增加打印、账号限制的功能，增大真实姓名长度
*/

DROP PROCEDURE
IF EXISTS contest_Add_print_and_limit;
DELIMITER $$
 
CREATE PROCEDURE contest_Add_print_and_limit ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'contest'
	AND column_name = 'open_print'
) THEN
	ALTER TABLE contest ADD COLUMN open_print tinyint(1) DEFAULT '0' COMMENT '是否打开打印功能';
    ALTER TABLE contest ADD COLUMN open_account_limit tinyint(1) DEFAULT '0' COMMENT '是否开启账号限制';
    ALTER TABLE contest ADD COLUMN account_limit_rule mediumtext COMMENT '账号限制规则';
	ALTER TABLE `hoj`.`user_info` CHANGE `realname` `realname` VARCHAR(100) CHARSET utf8 COLLATE utf8_general_ci NULL  COMMENT '真实姓名';
END
IF ; END$$
 
DELIMITER ; 
CALL contest_Add_print_and_limit ;

DROP PROCEDURE contest_Add_print_and_limit;



DROP PROCEDURE
IF EXISTS Add_contest_print;
DELIMITER $$
 
CREATE PROCEDURE Add_contest_print ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'contest_print'
) THEN
	CREATE TABLE `contest_print` (
	  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
	  `username` varchar(100) DEFAULT NULL,
	  `realname` varchar(100) DEFAULT NULL,
	  `cid` bigint(20) unsigned DEFAULT NULL,
	  `content` longtext NOT NULL,
	  `status` int(11) DEFAULT '0',
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`),
	  KEY `cid` (`cid`),
	  KEY `username` (`username`),
	  CONSTRAINT `contest_print_ibfk_1` FOREIGN KEY (`cid`) REFERENCES `contest` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `contest_print_ibfk_2` FOREIGN KEY (`username`) REFERENCES `user_info` (`username`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;
END
IF ; END$$
 
DELIMITER ; 
CALL Add_contest_print ;

DROP PROCEDURE Add_contest_print;


/*
* 2021.10.04 增加站内消息系统，包括评论我的、收到的赞、回复我的、系统通知、我的消息五个模块
*/

DROP PROCEDURE
IF EXISTS Add_msg_table;
DELIMITER $$
 
CREATE PROCEDURE Add_msg_table ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'msg_remind'
) THEN
	CREATE TABLE `admin_sys_notice` (
	  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
	  `title` varchar(255) DEFAULT NULL COMMENT '标题',
	  `content` longtext COMMENT '内容',
	  `type` varchar(255) DEFAULT NULL COMMENT '发给哪些用户类型',
	  `state` tinyint(1) DEFAULT '0' COMMENT '是否已拉取给用户',
	  `recipient_id` varchar(32) DEFAULT NULL COMMENT '接受通知的用户id',
	  `admin_id` varchar(32) DEFAULT NULL COMMENT '发送通知的管理员id',
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
	  PRIMARY KEY (`id`),
	  KEY `recipient_id` (`recipient_id`),
	  KEY `admin_id` (`admin_id`),
	  CONSTRAINT `admin_sys_notice_ibfk_1` FOREIGN KEY (`recipient_id`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `admin_sys_notice_ibfk_2` FOREIGN KEY (`admin_id`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;
	
	CREATE TABLE `msg_remind` (
	  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
	  `action` varchar(255) NOT NULL COMMENT '动作类型，如点赞讨论帖Like_Post、点赞评论Like_Discuss、评论Discuss、回复Reply等',
	  `source_id` int(10) unsigned DEFAULT NULL COMMENT '消息来源id，讨论id或比赛id',
	  `source_type` varchar(255) DEFAULT NULL COMMENT '事件源类型：''Discussion''、''Contest''等',
	  `source_content` varchar(255) DEFAULT NULL COMMENT '事件源的内容，比如回复的内容，评论的帖子标题等等',
	  `quote_id` int(10) unsigned DEFAULT NULL COMMENT '事件引用上一级评论或回复id',
	  `quote_type` varchar(255) DEFAULT NULL COMMENT '事件引用上一级的类型：Comment、Reply',
	  `url` varchar(255) DEFAULT NULL COMMENT '事件所发生的地点链接 url',
	  `state` tinyint(1) DEFAULT '0' COMMENT '是否已读',
	  `sender_id` varchar(32) DEFAULT NULL COMMENT '操作者的id',
	  `recipient_id` varchar(32) DEFAULT NULL COMMENT '接受消息的用户id',
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
	  PRIMARY KEY (`id`),
	  KEY `sender_id` (`sender_id`),
	  KEY `recipient_id` (`recipient_id`),
	  CONSTRAINT `msg_remind_ibfk_1` FOREIGN KEY (`sender_id`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `msg_remind_ibfk_2` FOREIGN KEY (`recipient_id`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;
	
	CREATE TABLE `user_sys_notice` (
	  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT,
	  `sys_notice_id` bigint(20) unsigned DEFAULT NULL COMMENT '系统通知的id',
	  `recipient_id` varchar(32) DEFAULT NULL COMMENT '接受通知的用户id',
	  `type` varchar(255) DEFAULT NULL COMMENT '消息类型，系统通知sys、我的信息mine',
	  `state` tinyint(1) DEFAULT '0' COMMENT '是否已读',
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '读取时间',
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`),
	  KEY `sys_notice_id` (`sys_notice_id`),
	  KEY `recipient_id` (`recipient_id`),
	  CONSTRAINT `user_sys_notice_ibfk_1` FOREIGN KEY (`sys_notice_id`) REFERENCES `admin_sys_notice` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `user_sys_notice_ibfk_2` FOREIGN KEY (`recipient_id`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;
END
IF ; END$$
 
DELIMITER ; 
CALL Add_msg_table;

DROP PROCEDURE Add_msg_table;




/*
* 2021.10.06 user_info增加性别列gender 比赛榜单用户名称显示可选
			 
*/
DROP PROCEDURE
IF EXISTS user_info_Add_gender;
DELIMITER $$
 
CREATE PROCEDURE user_info_Add_gender ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'user_info'
	AND column_name = 'gender'
) THEN
	ALTER TABLE user_info ADD COLUMN gender varchar(20) DEFAULT 'secrecy'  NOT NULL COMMENT '性别';
END
IF ; END$$
 
DELIMITER ; 
CALL user_info_Add_gender ;

DROP PROCEDURE user_info_Add_gender;


DROP PROCEDURE
IF EXISTS contest_Add_rank_show_name;
DELIMITER $$
 
CREATE PROCEDURE contest_Add_rank_show_name ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'contest'
	AND column_name = 'rank_show_name'
) THEN
	ALTER TABLE contest ADD COLUMN rank_show_name varchar(20) DEFAULT 'username' COMMENT '排行榜显示（username、nickname、realname）';
END
IF ; END$$
 
DELIMITER ; 
CALL contest_Add_rank_show_name ;

DROP PROCEDURE contest_Add_rank_show_name;

/*
* 2021.10.08 user_info增加性别列gender 比赛榜单用户名称显示可选
			 
*/
DROP PROCEDURE
IF EXISTS contest_problem_Add_color;
DELIMITER $$
 
CREATE PROCEDURE contest_problem_Add_color ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'contest_problem'
	AND column_name = 'color'
) THEN
	ALTER TABLE contest_problem ADD COLUMN `color` VARCHAR(255) NULL   COMMENT '气球颜色';
	ALTER TABLE user_info ADD COLUMN `title_name` VARCHAR(255) NULL   COMMENT '头衔、称号';
	ALTER TABLE user_info ADD COLUMN `title_color` VARCHAR(255) NULL   COMMENT '头衔、称号的颜色';
END
IF ; END$$
 
DELIMITER ; 
CALL contest_problem_Add_color ;

DROP PROCEDURE contest_problem_Add_color;


/*
* 2021.11.17 judge_server增加cf_submittable控制单台判题机只能一个账号提交CF
			 
*/
DROP PROCEDURE
IF EXISTS judge_server_Add_cf_submittable;
DELIMITER $$
 
CREATE PROCEDURE judge_serverm_Add_cf_submittable ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'judge_server'
	AND column_name = 'cf_submittable'
) THEN
	ALTER TABLE `hoj`.`judge_server`  ADD COLUMN `cf_submittable` BOOLEAN DEFAULT 1  NULL  COMMENT '是否可提交CF';
END
IF ; END$$
 
DELIMITER ; 
CALL judge_serverm_Add_cf_submittable ;

DROP PROCEDURE judge_serverm_Add_cf_submittable;



/*
* 2021.11.29 增加训练模块
*/

DROP PROCEDURE
IF EXISTS Add_training_table;
DELIMITER $$
 
CREATE PROCEDURE Add_training_table ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'training'
) THEN
	
	CREATE TABLE `training` (
	  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
	  `title` varchar(255) DEFAULT NULL COMMENT '训练题单名称',
	  `description` longtext COMMENT '训练题单简介',
	  `author` varchar(255) NOT NULL COMMENT '训练题单创建者用户名',
	  `auth` varchar(255) NOT NULL COMMENT '训练题单权限类型：Public、Private',
	  `private_pwd` varchar(255) DEFAULT NULL COMMENT '训练题单权限为Private时的密码',
	  `rank` int DEFAULT '0' COMMENT '编号，升序',
	  `status` tinyint(1) DEFAULT '1' COMMENT '是否可用',
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`)
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;


	CREATE TABLE `training_category` (
	  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
	  `name` varchar(255) DEFAULT NULL,
	  `color` varchar(255) DEFAULT NULL,
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`)
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;

	CREATE TABLE `training_problem` (
	  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
	  `tid` bigint unsigned NOT NULL COMMENT '训练id',
	  `pid` bigint unsigned NOT NULL COMMENT '题目id',
	  `rank` int DEFAULT '0',
	  `display_id` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL,
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`),
	  KEY `tid` (`tid`),
	  KEY `pid` (`pid`),
	  KEY `display_id` (`display_id`),
	  CONSTRAINT `training_problem_ibfk_1` FOREIGN KEY (`tid`) REFERENCES `training` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_problem_ibfk_2` FOREIGN KEY (`pid`) REFERENCES `problem` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_problem_ibfk_3` FOREIGN KEY (`display_id`) REFERENCES `problem` (`problem_id`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;

	CREATE TABLE `training_record` (
	  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
	  `tid` bigint unsigned NOT NULL,
	  `tpid` bigint unsigned NOT NULL,
	  `pid` bigint unsigned NOT NULL,
	  `uid` varchar(255) NOT NULL,
	  `submit_id` bigint unsigned NOT NULL,
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`),
	  KEY `tid` (`tid`),
	  KEY `tpid` (`tpid`),
	  KEY `pid` (`pid`),
	  KEY `uid` (`uid`),
	  KEY `submit_id` (`submit_id`),
	  CONSTRAINT `training_record_ibfk_1` FOREIGN KEY (`tid`) REFERENCES `training` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_record_ibfk_2` FOREIGN KEY (`tpid`) REFERENCES `training_problem` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_record_ibfk_3` FOREIGN KEY (`pid`) REFERENCES `problem` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_record_ibfk_4` FOREIGN KEY (`uid`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_record_ibfk_5` FOREIGN KEY (`submit_id`) REFERENCES `judge` (`submit_id`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;


	CREATE TABLE `training_register` (
	  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
	  `tid` bigint unsigned NOT NULL COMMENT '训练id',
	  `uid` varchar(255) NOT NULL COMMENT '用户id',
	  `status` tinyint(1) DEFAULT '1' COMMENT '是否可用',
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`),
	  KEY `tid` (`tid`),
	  KEY `uid` (`uid`),
	  CONSTRAINT `training_register_ibfk_1` FOREIGN KEY (`tid`) REFERENCES `training` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_register_ibfk_2` FOREIGN KEY (`uid`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;


	CREATE TABLE `mapping_training_category` (
	  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
	  `tid` bigint unsigned NOT NULL,
	  `cid` bigint unsigned NOT NULL,
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`),
	  KEY `tid` (`tid`),
	  KEY `cid` (`cid`),
	  CONSTRAINT `mapping_training_category_ibfk_1` FOREIGN KEY (`tid`) REFERENCES `training` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `mapping_training_category_ibfk_2` FOREIGN KEY (`cid`) REFERENCES `training_category` (`id`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;
	
	ALTER TABLE `hoj`.`judge` ADD COLUMN `tid` BIGINT UNSIGNED NULL AFTER `cpid`,
	ADD FOREIGN KEY (`tid`) REFERENCES `hoj`.`training`(`id`) ON UPDATE CASCADE ON DELETE CASCADE;
END
IF ; END$$
 
DELIMITER ; 
CALL Add_training_table;

DROP PROCEDURE Add_training_table;


/*
* 2021.12.05 contest增加auto_real_rank比赛结束是否自动解除封榜,自动转换成真实榜单
			 
*/
DROP PROCEDURE
IF EXISTS contest_Add_auto_real_rank;
DELIMITER $$
 
CREATE PROCEDURE contest_Add_auto_real_rank()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'contest'
	AND column_name = 'auto_real_rank'
) THEN
	ALTER TABLE `hoj`.`contest`  ADD COLUMN `auto_real_rank` BOOLEAN DEFAULT 1  NULL  COMMENT '比赛结束是否自动解除封榜,自动转换成真实榜单';
	DROP TABLE `hoj`.`training_problem`;
	DROP TABLE `hoj`.`training_record`;
	CREATE TABLE `training_problem` (
	  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
	  `tid` bigint unsigned NOT NULL COMMENT '训练id',
	  `pid` bigint unsigned NOT NULL COMMENT '题目id',
	  `rank` int DEFAULT '0',
	  `display_id` varchar(255) CHARACTER SET utf8 COLLATE utf8_general_ci NOT NULL,
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`),
	  KEY `tid` (`tid`),
	  KEY `pid` (`pid`),
	  KEY `display_id` (`display_id`),
	  CONSTRAINT `training_problem_ibfk_1` FOREIGN KEY (`tid`) REFERENCES `training` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_problem_ibfk_2` FOREIGN KEY (`pid`) REFERENCES `problem` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_problem_ibfk_3` FOREIGN KEY (`display_id`) REFERENCES `problem` (`problem_id`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;

	CREATE TABLE `training_record` (
	  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
	  `tid` bigint unsigned NOT NULL,
	  `tpid` bigint unsigned NOT NULL,
	  `pid` bigint unsigned NOT NULL,
	  `uid` varchar(255) NOT NULL,
	  `submit_id` bigint unsigned NOT NULL,
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`),
	  KEY `tid` (`tid`),
	  KEY `tpid` (`tpid`),
	  KEY `pid` (`pid`),
	  KEY `uid` (`uid`),
	  KEY `submit_id` (`submit_id`),
	  CONSTRAINT `training_record_ibfk_1` FOREIGN KEY (`tid`) REFERENCES `training` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_record_ibfk_2` FOREIGN KEY (`tpid`) REFERENCES `training_problem` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_record_ibfk_3` FOREIGN KEY (`pid`) REFERENCES `problem` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_record_ibfk_4` FOREIGN KEY (`uid`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `training_record_ibfk_5` FOREIGN KEY (`submit_id`) REFERENCES `judge` (`submit_id`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;
END
IF ; END$$
 
DELIMITER ; 
CALL contest_Add_auto_real_rank; 

DROP PROCEDURE contest_Add_auto_real_rank;




/*
* 2021.12.07 contest增加打星账号列表、是否开放榜单
			 
*/
DROP PROCEDURE
IF EXISTS contest_Add_star_account_And_open_rank;
DELIMITER $$
 
CREATE PROCEDURE contest_Add_star_account_And_open_rank ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'contest'
	AND column_name = 'star_account'
) THEN
	ALTER TABLE `hoj`.`contest`  ADD COLUMN `star_account` mediumtext COMMENT '打星用户列表';
	ALTER TABLE `hoj`.`contest`  ADD COLUMN `open_rank` BOOLEAN DEFAULT 0 NULL  COMMENT '是否开放赛外榜单';
END
IF ; END$$
 
DELIMITER ; 
CALL contest_Add_star_account_And_open_rank ;

DROP PROCEDURE contest_Add_star_account_And_open_rank;



/*
* 2021.12.19 judge表删除tid
			 
*/
DROP PROCEDURE
IF EXISTS judge_Delete_tid;
DELIMITER $$
 
CREATE PROCEDURE judge_Delete_tid ()
BEGIN
 
IF EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'judge'
	AND column_name = 'tid'
) THEN
	ALTER TABLE `hoj`.`judge` DROP foreign key `judge_ibfk_4`;
	ALTER TABLE `hoj`.`judge` DROP COLUMN `tid`;
END
IF ; END$$
 
DELIMITER ; 
CALL judge_Delete_tid ;

DROP PROCEDURE judge_Delete_tid;


/*
* 2022.01.03 problem表增加mode，user_extra_file，judge_extra_file用于区别普通判题、特殊判题、交互判题
			 
*/
DROP PROCEDURE
IF EXISTS problem_Add_judge_mode;
DELIMITER $$
 
CREATE PROCEDURE problem_Add_judge_mode ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'problem'
	AND column_name = 'judge_mode'
) THEN
	ALTER TABLE `hoj`.`problem`  ADD COLUMN `judge_mode` varchar(255) DEFAULT 'default' COMMENT '题目评测模式,default、spj、interactive';
	ALTER TABLE `hoj`.`problem`  ADD COLUMN `user_extra_file` mediumtext DEFAULT NULL COMMENT '题目评测时用户程序的额外额外文件 json key:name value:content';
	ALTER TABLE `hoj`.`problem`  ADD COLUMN `judge_extra_file` mediumtext DEFAULT NULL COMMENT '题目评测时交互或特殊程序的额外额外文件 json key:name value:content';
END
IF ; END$$
 
DELIMITER ; 
CALL problem_Add_judge_mode ;

DROP PROCEDURE problem_Add_judge_mode;


/*
* 2022.03.02 contest表增加oi_rank_score_type
			 
*/
DROP PROCEDURE
IF EXISTS contest_Add_oi_rank_score_type;
DELIMITER $$
 
CREATE PROCEDURE contest_Add_oi_rank_score_type ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'contest'
	AND column_name = 'oi_rank_score_type'
) THEN
	ALTER TABLE `hoj`.`contest`  ADD COLUMN `oi_rank_score_type` varchar(255) DEFAULT 'Recent' COMMENT 'oi排行榜得分方式，Recent、Highest';
END
IF ; END$$
 
DELIMITER ; 
CALL contest_Add_oi_rank_score_type ;

DROP PROCEDURE contest_Add_oi_rank_score_type;


/*
* 2022.03.28 增加团队模块
			 
*/
DROP PROCEDURE
IF EXISTS add_group;
DELIMITER $$
 
CREATE PROCEDURE add_group ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'group'
) THEN
	CREATE TABLE `group` (
	  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
	  `avatar` varchar(255) DEFAULT NULL COMMENT '头像地址',
	  `name` varchar(25) DEFAULT NULL COMMENT '团队名称',
	  `short_name` varchar(10) DEFAULT NULL COMMENT '团队简称，创建题目时题号自动添加的前缀',
	  `brief` varchar(50) COMMENT '团队简介',
	  `description` longtext COMMENT '团队介绍',
	  `owner` varchar(255) NOT NULL COMMENT '团队拥有者用户名',
	  `uid` varchar(32) NOT NULL COMMENT '团队拥有者用户id',
	  `auth` int(11) NOT NULL COMMENT '0为Public，1为Protected，2为Private',
	  `visible` tinyint(1) DEFAULT '1' COMMENT '是否可见',
	  `status` tinyint(1) DEFAULT '0' COMMENT '是否封禁',
	  `code` varchar(6) DEFAULT NULL COMMENT '邀请码',
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`),
	  UNIQUE KEY `NAME_UNIQUE` (`name`),
	  UNIQUE KEY `short_name` (`short_name`),
	  CONSTRAINT `group_ibfk_1` FOREIGN KEY (`uid`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB AUTO_INCREMENT=1000 DEFAULT CHARSET=utf8;

	CREATE TABLE `group_member` (
	  `id` bigint unsigned NOT NULL AUTO_INCREMENT,
	  `gid` bigint unsigned NOT NULL COMMENT '团队id',
	  `uid` varchar(32) NOT NULL COMMENT '用户id',
	  `auth` int(11) DEFAULT '1' COMMENT '1未审批，2拒绝，3普通成员，4团队管理员，5团队拥有者',
	  `reason` varchar(100) DEFAULT NULL COMMENT '申请理由',
	  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
	  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
	  PRIMARY KEY (`id`),
	  UNIQUE KEY `gid_uid_unique` (`gid`, `uid`),
	  KEY `gid` (`gid`),
	  KEY `uid` (`uid`),
	  CONSTRAINT `group_member_ibfk_1` FOREIGN KEY (`gid`) REFERENCES `group` (`id`) ON DELETE CASCADE ON UPDATE CASCADE,
	  CONSTRAINT `group_member_ibfk_2` FOREIGN KEY (`uid`) REFERENCES `user_info` (`uuid`) ON DELETE CASCADE ON UPDATE CASCADE
	) ENGINE=InnoDB DEFAULT CHARSET=utf8;
	
	ALTER TABLE `hoj`.`announcement`  ADD COLUMN `gid` bigint(20) unsigned DEFAULT NULL;
	ALTER TABLE `hoj`.`announcement` ADD CONSTRAINT `announcement_ibfk_2` FOREIGN KEY (`gid`) REFERENCES `group` (`id`) ON DELETE CASCADE ON UPDATE CASCADE;
	

	ALTER TABLE `hoj`.`contest`  ADD COLUMN `is_group` tinyint(1) DEFAULT '0';
	ALTER TABLE `hoj`.`contest`  ADD COLUMN `gid` bigint(20) unsigned DEFAULT NULL;
	ALTER TABLE `hoj`.`contest` ADD CONSTRAINT `contest_ibfk_2` FOREIGN KEY (`gid`) REFERENCES `group` (`id`) ON DELETE CASCADE ON UPDATE CASCADE;
	
	ALTER TABLE `hoj`.`judge`  ADD COLUMN `gid` bigint(20) unsigned DEFAULT NULL;
	ALTER TABLE `hoj`.`judge` ADD CONSTRAINT `judge_ibfk_4` FOREIGN KEY (`gid`) REFERENCES `group` (`id`) ON DELETE CASCADE ON UPDATE CASCADE;
	
	
	ALTER TABLE `hoj`.`discussion`  ADD COLUMN `gid` bigint(20) unsigned DEFAULT NULL;
	ALTER TABLE `hoj`.`discussion` ADD CONSTRAINT `discussion_ibfk_3` FOREIGN KEY (`gid`) REFERENCES `group` (`id`) ON DELETE CASCADE ON UPDATE CASCADE;
	
	ALTER TABLE `hoj`.`file`  ADD COLUMN `gid` bigint(20) unsigned DEFAULT NULL;
	ALTER TABLE `hoj`.`file` ADD  CONSTRAINT `file_ibfk_2` FOREIGN KEY (`gid`) REFERENCES `group` (`id`) ON DELETE SET NULL ON UPDATE CASCADE;
	
	ALTER TABLE `hoj`.`problem`  ADD COLUMN `is_group` tinyint(1) DEFAULT '0';
	ALTER TABLE `hoj`.`problem`  ADD COLUMN `gid` bigint(20) unsigned DEFAULT NULL;
	ALTER TABLE `hoj`.`problem` ADD CONSTRAINT `problem_ibfk_2` FOREIGN KEY (`gid`) REFERENCES `group` (`id`) ON DELETE CASCADE ON UPDATE CASCADE;

	ALTER TABLE `hoj`.`tag`  ADD COLUMN `gid` bigint(20) unsigned DEFAULT NULL;
	ALTER TABLE `hoj`.`tag` ADD CONSTRAINT `tag_ibfk_1` FOREIGN KEY (`gid`) REFERENCES `group` (`id`) ON DELETE CASCADE ON UPDATE CASCADE;
	

	ALTER TABLE `hoj`.`training`  ADD COLUMN `is_group` tinyint(1) DEFAULT '0';
	ALTER TABLE `hoj`.`training`  ADD COLUMN `gid` bigint(20) unsigned DEFAULT NULL;
	ALTER TABLE `hoj`.`training` ADD CONSTRAINT `training_ibfk_1` FOREIGN KEY (`gid`) REFERENCES `group` (`id`) ON DELETE CASCADE ON UPDATE CASCADE;
	
	ALTER TABLE `hoj`.`training_category`  ADD COLUMN `gid` bigint(20) unsigned DEFAULT NULL;
	ALTER TABLE `hoj`.`training_category` ADD CONSTRAINT `training_category_ibfk_1` FOREIGN KEY (`gid`) REFERENCES `group` (`id`) ON DELETE CASCADE ON UPDATE CASCADE;
	
	insert  into `auth`(`id`,`name`,`permission`,`status`,`gmt_create`,`gmt_modified`) values (13,'group','group_add',0,'2022-03-11 13:36:55','2022-03-11 13:36:55'),
	(14,'group','group_del',0,'2022-03-11 13:36:55','2022-03-11 13:36:55');
	
	insert  into `role_auth`(`auth_id`,`role_id`,`gmt_create`,`gmt_modified`) values (13,1000,'2021-06-12 23:16:58','2021-06-12 23:16:58'),(13,1001,'2021-06-12 23:16:58','2021-06-12 23:16:58'),
	(13,1002,'2021-06-12 23:16:58','2021-06-12 23:16:58'),(13,1008,'2021-06-12 23:16:58','2021-06-12 23:16:58'),(14,1000,'2021-06-12 23:16:58','2021-06-12 23:16:58'),
	(14,1001,'2021-06-12 23:16:58','2021-06-12 23:16:58'),(14,1002,'2021-06-12 23:16:58','2021-06-12 23:16:58'),(14,1008,'2021-06-12 23:16:58','2021-06-12 23:16:58');
	
END
IF ; END$$
 
DELIMITER ; 
CALL add_group ;

DROP PROCEDURE add_group;



/*
* 2022.04.13 problem表增加apply_public_progress
			 
*/
DROP PROCEDURE
IF EXISTS problem_Add_apply_public_progress;
DELIMITER $$
 
CREATE PROCEDURE problem_Add_apply_public_progress ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'problem'
	AND column_name = 'apply_public_progress'
) THEN
	ALTER TABLE `hoj`.`problem`  ADD COLUMN `apply_public_progress` int(11) DEFAULT NULL COMMENT '申请公开的进度：null为未申请，1为申请中，2为申请通过，3为申请拒绝';
END
IF ; END$$
 
DELIMITER ; 
CALL problem_Add_apply_public_progress ;

DROP PROCEDURE problem_Add_apply_public_progress;



/*
* 2022.06.26 给指定表的字段修改字符集为utf8mb4
			 
*/
DROP PROCEDURE
IF EXISTS table_Change_utf8mb4;
DELIMITER $$
 
CREATE PROCEDURE table_Change_utf8mb4 ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'announcement'
	AND column_name = 'title' AND CHARACTER_SET_NAME = 'utf8mb4'
) THEN
	ALTER TABLE hoj.announcement MODIFY COLUMN `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;	
	ALTER TABLE hoj.announcement MODIFY COLUMN `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.admin_sys_notice MODIFY COLUMN `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.admin_sys_notice MODIFY COLUMN `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.contest MODIFY COLUMN `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.contest MODIFY COLUMN `description` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.contest_explanation MODIFY COLUMN `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.contest_problem MODIFY COLUMN `display_title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.contest_print MODIFY COLUMN `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.discussion MODIFY COLUMN `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.discussion MODIFY COLUMN `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.discussion MODIFY COLUMN `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.discussion_report MODIFY COLUMN `content` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.group MODIFY COLUMN `description` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.group_member MODIFY COLUMN `reason` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.language MODIFY COLUMN `description` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.msg_remind MODIFY COLUMN `source_content` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.problem MODIFY COLUMN `source` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.problem MODIFY COLUMN `input` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.problem MODIFY COLUMN `output` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.problem MODIFY COLUMN `description` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.problem MODIFY COLUMN `hint` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.problem MODIFY COLUMN `spj_code` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.problem MODIFY COLUMN `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.reply MODIFY COLUMN `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.training MODIFY COLUMN `description` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.training MODIFY COLUMN `title` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.user_info MODIFY COLUMN `signature` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.judge MODIFY COLUMN `code` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
	ALTER TABLE hoj.comment MODIFY COLUMN `content` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

END
IF ; END$$
 
DELIMITER ; 
CALL table_Change_utf8mb4 ;

DROP PROCEDURE table_Change_utf8mb4;


/*
* 2022.08.05 题目标签添加分类
			 
*/
DROP PROCEDURE
IF EXISTS problem_tag_Add_classification;
DELIMITER $$
 
CREATE PROCEDURE problem_tag_Add_classification ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'tag'
	AND column_name = 'tcid'
) THEN
	CREATE TABLE `tag_classification`  (
	  `id` bigint UNSIGNED NOT NULL AUTO_INCREMENT,
	  `name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '标签分类名称',
	  `oj` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '标签分类所属oj',
	  `gmt_create` datetime NULL DEFAULT NULL,
	  `gmt_modified` datetime NULL DEFAULT NULL,
	  `rank` int(10) UNSIGNED ZEROFILL NULL DEFAULT NULL COMMENT '标签分类优先级 越小越高',
	  PRIMARY KEY (`id`) USING BTREE
	) ENGINE = InnoDB AUTO_INCREMENT = 1 CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci ROW_FORMAT = Dynamic;
	
	ALTER TABLE `hoj`.`tag`  ADD COLUMN `tcid` bigint(20) unsigned DEFAULT NULL;
	ALTER TABLE `hoj`.`tag` ADD CONSTRAINT `tag_ibfk_2` FOREIGN KEY (`tcid`) REFERENCES `tag_classification` (`id`) ON DELETE SET NULL ON UPDATE CASCADE;
	
END
IF ; END$$
 
DELIMITER ; 
CALL problem_tag_Add_classification ;

DROP PROCEDURE problem_tag_Add_classification;


/*
* 2022.08.21 提交评测增加人工评测标记
			 
*/
DROP PROCEDURE
IF EXISTS judge_tag_Add_is_manual;
DELIMITER $$
 
CREATE PROCEDURE judge_tag_Add_is_manual ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'judge'
	AND column_name = 'is_manual'
) THEN
	
	ALTER TABLE `hoj`.`judge`  ADD COLUMN `is_manual` tinyint(1) DEFAULT '0' COMMENT '是否为人工评测';
	
END
IF ; END$$
 
DELIMITER ; 
CALL judge_tag_Add_is_manual ;

DROP PROCEDURE judge_tag_Add_is_manual;

/*
* 2022.08.30 OI题目增加subtask
			 
*/
DROP PROCEDURE
IF EXISTS add_Problem_Subtask;
DELIMITER $$
 
CREATE PROCEDURE add_Problem_Subtask ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'problem'
	AND column_name = 'judge_case_mode'
) THEN
	
	ALTER TABLE `hoj`.`problem`  ADD COLUMN `judge_case_mode` varchar(255) DEFAULT 'default' COMMENT '题目样例评测模式,default,subtask_lowest,subtask_average';
	ALTER TABLE `hoj`.`problem_case`  ADD COLUMN `group_num` int(11) DEFAULT '1' COMMENT 'subtask分组的编号';
	ALTER TABLE `hoj`.`judge_case`  ADD COLUMN `group_num` int(11) DEFAULT NULL COMMENT 'subtask分组的组号';
	ALTER TABLE `hoj`.`judge_case`  ADD COLUMN `seq` int(11) DEFAULT NULL COMMENT '排序';
	ALTER TABLE `hoj`.`judge_case`  ADD COLUMN `mode` varchar(255) DEFAULT 'default' COMMENT 'default,subtask_lowest,subtask_average';
	
END
IF ; END$$
 
DELIMITER ; 
CALL add_Problem_Subtask ;

DROP PROCEDURE add_Problem_Subtask;



/*
* 2022.10.02  比赛增加奖项排名显示
			 
*/
DROP PROCEDURE
IF EXISTS add_Contest_Award;
DELIMITER $$
 
CREATE PROCEDURE add_Contest_Award ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'contest'
	AND column_name = 'award_type'
) THEN
	
	ALTER TABLE `hoj`.`contest`  ADD COLUMN `award_type` int(11) DEFAULT '0' COMMENT '奖项类型：0(不设置),1(设置占比),2(设置人数)';
	ALTER TABLE `hoj`.`contest`  ADD COLUMN `award_config` text DEFAULT NULL COMMENT '奖项配置 json';
	
END
IF ; END$$
 
DELIMITER ; 
CALL add_Contest_Award ;

DROP PROCEDURE add_Contest_Award;

/*
* 2022.11.23  调整增加C++语言
			 
*/
DROP PROCEDURE
IF EXISTS add_Language_Change;
DELIMITER $$
 
CREATE PROCEDURE add_Language_Change ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'language'
	AND column_name = 'seq'
) THEN
	
	ALTER TABLE `hoj`.`language`  ADD COLUMN `seq` int(11) DEFAULT '0' COMMENT '语言排序';
	UPDATE `language` set `seq` = 5, `description` = 'G++ 9.4.0' WHERE (`name` = 'C++ With O2' OR `name` = 'C++') AND `oj`='ME';
	UPDATE `language` set `seq` = 10, `description` = 'GCC 9.4.0' WHERE (`name` = 'C With O2' OR `name` = 'C') AND `oj`='ME';
	UPDATE `language` set `description` = 'Golang 1.19' WHERE `name`='Golang' AND `oj`='ME';
	INSERT INTO `language`(`content_type`,`description`,`name`,`compile_command`,`template`, `code_template`, `is_spj`, `oj`, `seq`) VALUES ('text/x-c++src', 'G++ 9.4.0', 'C++ 17', '/usr/bin/g++ -DONLINE_JUDGE -w -fmax-errors=1 -std=c++17 {src_path} -lm -o {exe_path}', '#include<iostream>\r\nusing namespace std;\r\nint main()\r\n{\r\n    int a,b;\r\n    cin >> a >> b;\r\n    cout << a + b;\r\n    return 0;\r\n}', '//PREPEND BEGIN\r\n#include <iostream>\r\nusing namespace std;\r\n//PREPEND END\r\n\r\n//TEMPLATE BEGIN\r\nint add(int a, int b) {\r\n  // Please fill this blank\r\n  return ___________;\r\n}\r\n//TEMPLATE END\r\n\r\n//APPEND BEGIN\r\nint main() {\r\n  cout << add(1, 2);\r\n  return 0;\r\n}\r\n//APPEND END', 0, 'ME', 5);
	INSERT INTO `language`(`content_type`,`description`,`name`,`compile_command`,`template`, `code_template`, `is_spj`, `oj`, `seq`) VALUES ('text/x-c++src', 'G++ 9.4.0', 'C++ 17 With O2', '/usr/bin/g++ -DONLINE_JUDGE -O2 -w -fmax-errors=1 -std=c++17 {src_path} -lm -o {exe_path}', '#include<iostream>\r\nusing namespace std;\r\nint main()\r\n{\r\n    int a,b;\r\n    cin >> a >> b;\r\n    cout << a + b;\r\n    return 0;\r\n}', '//PREPEND BEGIN\r\n#include <iostream>\r\nusing namespace std;\r\n//PREPEND END\r\n\r\n//TEMPLATE BEGIN\r\nint add(int a, int b) {\r\n  // Please fill this blank\r\n  return ___________;\r\n}\r\n//TEMPLATE END\r\n\r\n//APPEND BEGIN\r\nint main() {\r\n  cout << add(1, 2);\r\n  return 0;\r\n}\r\n//APPEND END', 0, 'ME', 5);
	INSERT INTO `language`(`content_type`,`description`,`name`,`compile_command`,`template`, `code_template`, `is_spj`, `oj`, `seq`) VALUES ('text/x-c++src', 'G++ 9.4.0', 'C++ 20', '/usr/bin/g++ -DONLINE_JUDGE -w -fmax-errors=1 -std=c++20 {src_path} -lm -o {exe_path}', '#include<iostream>\r\nusing namespace std;\r\nint main()\r\n{\r\n    int a,b;\r\n    cin >> a >> b;\r\n    cout << a + b;\r\n    return 0;\r\n}', '//PREPEND BEGIN\r\n#include <iostream>\r\nusing namespace std;\r\n//PREPEND END\r\n\r\n//TEMPLATE BEGIN\r\nint add(int a, int b) {\r\n  // Please fill this blank\r\n  return ___________;\r\n}\r\n//TEMPLATE END\r\n\r\n//APPEND BEGIN\r\nint main() {\r\n  cout << add(1, 2);\r\n  return 0;\r\n}\r\n//APPEND END', 0, 'ME', 5);
	INSERT INTO `language`(`content_type`,`description`,`name`,`compile_command`,`template`, `code_template`, `is_spj`, `oj`, `seq`) VALUES ('text/x-c++src', 'G++ 9.4.0', 'C++ 20 With O2', '/usr/bin/g++ -DONLINE_JUDGE -O2 -w -fmax-errors=1 -std=c++20 {src_path} -lm -o {exe_path}', '#include<iostream>\r\nusing namespace std;\r\nint main()\r\n{\r\n    int a,b;\r\n    cin >> a >> b;\r\n    cout << a + b;\r\n    return 0;\r\n}', '//PREPEND BEGIN\r\n#include <iostream>\r\nusing namespace std;\r\n//PREPEND END\r\n\r\n//TEMPLATE BEGIN\r\nint add(int a, int b) {\r\n  // Please fill this blank\r\n  return ___________;\r\n}\r\n//TEMPLATE END\r\n\r\n//APPEND BEGIN\r\nint main() {\r\n  cout << add(1, 2);\r\n  return 0;\r\n}\r\n//APPEND END', 0, 'ME', 5);
	
END
IF ; END$$
 
DELIMITER ; 
CALL add_Language_Change ;

DROP PROCEDURE add_Language_Change;


/*
* 2023.05.01  增加读写模式 支持文件IO
			 
*/
DROP PROCEDURE
IF EXISTS add_Problem_FileIO;
DELIMITER $$
 
CREATE PROCEDURE add_Problem_FileIO ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'problem'
	AND column_name = 'is_file_io'
) THEN
	
	ALTER TABLE `hoj`.`problem`  ADD COLUMN `is_file_io` tinyint(1) DEFAULT '0' COMMENT '是否是file io自定义输入输出文件模式';
	ALTER TABLE `hoj`.`problem`  ADD COLUMN `io_read_file_name` VARCHAR(255) NULL COMMENT '题目指定的file io输入文件的名称';
	ALTER TABLE `hoj`.`problem`  ADD COLUMN `io_write_file_name` VARCHAR(255) NULL COMMENT '题目指定的file io输出文件的名称';
END
IF ; END$$
 
DELIMITER ; 
CALL add_Problem_FileIO ;

DROP PROCEDURE add_Problem_FileIO;


/*
* 2023.06.10  增加允许比赛结束后进行交题的开关
			 
*/
DROP PROCEDURE
IF EXISTS add_Contest_allow_end_submit;
DELIMITER $$
 
CREATE PROCEDURE add_Contest_allow_end_submit ()
BEGIN
 
IF NOT EXISTS (
	SELECT
		1
	FROM
		information_schema.`COLUMNS`
	WHERE
		table_name = 'contest'
	AND column_name = 'allow_end_submit'
) THEN
	
	ALTER TABLE `hoj`.`contest`  ADD COLUMN `allow_end_submit` tinyint(1) DEFAULT '0' COMMENT '是否允许比赛结束后进行提交';
END
IF ; END$$
 
DELIMITER ; 
CALL add_Contest_allow_end_submit ;

DROP PROCEDURE add_Contest_allow_end_submit;

/* 2026.10.29 OI成绩达成时间排序与团队归档。升级应用前执行。 */
DROP PROCEDURE IF EXISTS add_Contest_ScoreTime_Group_Archive;
DELIMITER $$
CREATE PROCEDURE add_Contest_ScoreTime_Group_Archive ()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contest' AND COLUMN_NAME = 'oi_rank_score_time') THEN
        ALTER TABLE `contest` ADD COLUMN `oi_rank_score_time` tinyint(1) NOT NULL DEFAULT '0' COMMENT 'OI同分时按最高成绩最早达成时间排序';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'group' AND COLUMN_NAME = 'archived') THEN
        ALTER TABLE `group` ADD COLUMN `archived` tinyint(1) NOT NULL DEFAULT '0' COMMENT '是否归档';
    END IF;
END$$
DELIMITER ;
CALL add_Contest_ScoreTime_Group_Archive();
DROP PROCEDURE add_Contest_ScoreTime_Group_Archive;

/* 2026.12.24 学习引导路线图配置表（learning_stage / learning_node）。升级应用前执行。 */
SET NAMES utf8mb4;

CREATE TABLE IF NOT EXISTS `learning_stage` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `code` varchar(32) NOT NULL COMMENT '分支/阶段编号，例如 root/thinking/ds/graph/dp/math',
  `title` varchar(100) NOT NULL COMMENT '阶段标题',
  `subtitle` varchar(255) DEFAULT NULL COMMENT '阶段简介',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '排序，升序',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用',
  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_learning_stage_sort` (`sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OJ学习引导阶段/技能树分支表';

CREATE TABLE IF NOT EXISTS `learning_node` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `stage_id` bigint(20) unsigned NOT NULL COMMENT '所属阶段/分支ID',
  `title` varchar(100) NOT NULL COMMENT '节点标题',
  `brief` varchar(255) DEFAULT NULL COMMENT '卡片一句话简介或副标',
  `difficulty` varchar(32) DEFAULT '入门' COMMENT '难度展示文本',
  `est_hours` varchar(32) DEFAULT NULL COMMENT '建议学习耗时',
  `training_id` bigint(20) unsigned DEFAULT NULL COMMENT '绑定的公开训练题单ID',
  `problem_ids` varchar(1000) DEFAULT NULL COMMENT '逗号分隔的题目展示ID列表',
  `tag_ids` varchar(255) DEFAULT NULL COMMENT '逗号分隔的算法标签ID列表，用于全站过题折算与薄弱点提醒',
  `prerequisite_ids` varchar(255) DEFAULT NULL COMMENT '逗号分隔的前置节点ID列表',
  `objectives` text COMMENT '学习要点，按行分隔（以「避坑：」开头将在抽屉中以避坑提醒高亮）',
  `template_cpp` text COMMENT 'C++参考模板',
  `template_python` text COMMENT 'Python参考模板',
  `template_java` text COMMENT 'Java参考模板',
  `doc_links` text COMMENT '配套参考资料JSON数组',
  `pass_threshold` int(11) NOT NULL DEFAULT '75' COMMENT '节点通关百分比阈值(1-100)',
  `tag_mastery_target` int(11) NOT NULL DEFAULT '5' COMMENT '全站同标签AC达到该题数视为掌握(0表示关闭)',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '排序，升序',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用',
  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_learning_node_stage` (`stage_id`, `sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OJ学习引导知识节点表';

-- 仅当阶段表与节点表均为空（首次初始化）时写入默认 6 分支 25 节点算法技能树数据，重复执行安全且不覆盖后台已有配置
SET @should_seed_learning_guide := IF(
  (SELECT COUNT(1) FROM `learning_stage`) = 0 AND (SELECT COUNT(1) FROM `learning_node`) = 0,
  1,
  0
);

INSERT IGNORE INTO `learning_stage` (`id`, `code`, `title`, `subtitle`, `sort_order`, `status`)
SELECT * FROM (
  SELECT 1 AS `id`, 'root' AS `code`, '🌱 基础根基' AS `title`, '掌握标准 I/O、循环模拟、数组字符串与位运算，夯实算法编码基本功。' AS `subtitle`, 1 AS `sort_order`, 1 AS `status`
  UNION ALL SELECT 2, 'thinking', '⚡ 算法思维', '前缀和、双指针、二分答案与贪心构造，建立高效复杂度直觉。', 2, 1
  UNION ALL SELECT 3, 'ds', '🐛 数据结构', '栈队列、STL 容器、树状数组与线段树，掌控区间与动态维护。', 3, 1
  UNION ALL SELECT 4, 'graph', '🕸️ 图论专题', '并查集、BFS 拓扑、Dijkstra 最短路与最小生成树 LCA。', 4, 1
  UNION ALL SELECT 5, 'dp', '🧠 搜索与 DP', 'DFS 回溯、记忆化与线性 DP、背包专题与高阶动态规划。', 5, 1
  UNION ALL SELECT 6, 'math', '📐 数学与数论', '欧拉筛、快速幂逆元、组合容斥与扩展欧几里得博弈。', 6, 1
) AS `seed_stages`
WHERE @should_seed_learning_guide = 1;

INSERT IGNORE INTO `learning_node` (
  `id`, `stage_id`, `title`, `brief`, `difficulty`, `est_hours`, `prerequisite_ids`,
  `objectives`, `template_cpp`, `template_python`, `template_java`, `doc_links`,
  `pass_threshold`, `tag_mastery_target`, `sort_order`, `status`
)
SELECT * FROM (
  SELECT 1 AS `id`, 1 AS `stage_id`, '标准 I/O 与语法' AS `title`,
         '掌握标准输入输出、long long 范围与多组读入' AS `brief`, '入门' AS `difficulty`, '2 小时' AS `est_hours`,
         CAST(NULL AS CHAR(255)) AS `prerequisite_ids`,
         '严格按题目格式输出，区分单组、T 组与 EOF 三种读入方式\n区分 int 与 long long 数值范围，大数运算主动使用 long long\n避坑：不要输出 "Please input:" 等提示语；超过 2×10⁹ 务必使用 long long。' AS `objectives`,
         '#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    cin >> a >> b;\n    cout << a << '' '' << b << ''\\n'';\n    return 0;\n}' AS `template_cpp`,
         'a, b = map(int, input().split())\nprint(a, b)' AS `template_python`,
         'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        System.out.println(sc.nextLong() + " " + sc.nextLong());\n    }\n}' AS `template_java`,
         '[{"title":"OI Wiki - 复杂度与基础语法","tag":"外部百科","url":"https://oi-wiki.org/lang/"}]' AS `doc_links`,
         67 AS `pass_threshold`, 5 AS `tag_mastery_target`, 1 AS `sort_order`, 1 AS `status`
  UNION ALL
  SELECT 2, 1, '循环与基础模拟', '熟练嵌套循环、条件分支与边界模拟推演', '入门', '3 小时', '1',
         '熟练使用 for / while 循环与条件分支拆解过程模拟题\n养成先手算最小边界样例（n=0, n=1）再写代码的习惯\n避坑：模拟题先在草稿纸跑通最小边界样例（n=0, n=1），避免死循环。',
         '#include <bits/stdc++.h>\nusing namespace std;\nint main()\n{\n    int n, ans = 0;\n    cin >> n;\n    for (int i = 1; i <= n; i++) ans += i;\n    cout << ans << ''\\n'';\n    return 0;\n}',
         'n = int(input())\nprint(sum(range(1, n + 1)))',
         'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt(), ans = 0;\n        for (int i = 1; i <= n; i++) ans += i;\n        System.out.println(ans);\n    }\n}',
         '[{"title":"OI Wiki - 模拟","tag":"外部百科","url":"https://oi-wiki.org/basic/simulate/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 3, 1, '数组、字符串与排序', '全局大数组、getline 读行与结构体自定义排序', '入门', '4 小时', '1',
         '掌握全局大数组声明与下标边界检查\n熟练使用 string / getline 处理含空格文本与字符统计\n掌握 sort 自定义比较函数对结构体与多关键字排序\n避坑：大数组开在 main 函数外（全局区）；读取整行含空格字符串用 getline。',
         '#include <bits/stdc++.h>\nusing namespace std;\nint a[100005];\nint main()\n{\n    int n; cin >> n;\n    for (int i = 0; i < n; i++) cin >> a[i];\n    sort(a, a + n);\n    return 0;\n}',
         'n = int(input())\na = list(map(int, input().split()))\na.sort()',
         'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt();\n        int[] a = new int[n];\n        for (int i = 0; i < n; i++) a[i] = sc.nextInt();\n        Arrays.sort(a);\n    }\n}',
         '[{"title":"OI Wiki - 排序简介","tag":"外部百科","url":"https://oi-wiki.org/basic/sort-intro/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 4, 1, '二进制与位运算', 'lowbit、按位操作与二进制状态子集枚举', '基础', '4 小时', '1',
         '熟练运用按位与、或、异或、移位与 lowbit(x) = x & -x\n掌握二进制状态压缩枚举 n 个元素的全部子集\n避坑：位运算符优先级低于 == 与 +，请务必加括号如 ((x >> k) & 1)；左移超过 30 位必须用 1LL << k 防止 int 溢出。',
         '// 常用位运算技巧\nint lowbit(int x) { return x & -x; }          // 最低位 1\nbool hasBit(int x, int k) { return (x >> k) & 1; }\n// 枚举 n 个元素的全部子集\nfor (int mask = 0; mask < (1 << n); mask++) { /* ... */ }',
         'def lowbit(x):\n    return x & -x\n\nfor mask in range(1 << n):\n    pass',
         'int lowbit(int x) { return x & -x; }\nfor (int mask = 0; mask < (1 << n); mask++) { /* ... */ }',
         '[{"title":"OI Wiki - 位运算","tag":"外部百科","url":"https://oi-wiki.org/math/bit/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 5, 1, '字符串进阶', 'STL · KMP', '进阶', '6 小时', '3',
         '熟练使用 std::string 的 substr / find / to_string / stoll 等常用方法\n理解前缀函数 π 数组与 KMP 线性时间字符串匹配\n可继续拓展：Z 函数 · Manacher · AC 自动机 · 后缀数组\n避坑：std::string::find 未找到时返回 string::npos（无符号极大值），切勿直接与 -1 混用；KMP 务必统一 0-indexed 或 1-indexed 的前缀函数定义，防止回跳死循环。',
         '// 字符串 STL（substr / find / to_string / stoll）+ KMP 前缀函数\nvector<int> prefix_function(const string &s) {\n    int n = s.size();\n    vector<int> pi(n, 0);\n    for (int i = 1; i < n; i++) {\n        int j = pi[i - 1];\n        while (j > 0 && s[i] != s[j]) j = pi[j - 1];\n        if (s[i] == s[j]) j++;\n        pi[i] = j;\n    }\n    return pi;\n}',
         'def prefix_function(s: str):\n    pi = [0] * len(s)\n    for i in range(1, len(s)):\n        j = pi[i - 1]\n        while j > 0 and s[i] != s[j]:\n            j = pi[j - 1]\n        if s[i] == s[j]:\n            j += 1\n        pi[i] = j\n    return pi',
         'int[] prefixFunction(String s) {\n    int n = s.length();\n    int[] pi = new int[n];\n    for (int i = 1; i < n; i++) {\n        int j = pi[i - 1];\n        while (j > 0 && s.charAt(i) != s.charAt(j)) j = pi[j - 1];\n        if (s.charAt(i) == s.charAt(j)) j++;\n        pi[i] = j;\n    }\n    return pi;\n}',
         '[{"title":"OI Wiki - 前缀函数与 KMP 算法","tag":"外部百科","url":"https://oi-wiki.org/string/kmp/"}]',
         67, 5, 5, 1
  UNION ALL
  SELECT 6, 2, '前缀和与差分', '1-indexed 区间求和与 O(1) 区间批量修改', '基础', '4 小时', '2',
         '熟练编写 1-indexed 一维与二维前缀和查询区间和\n利用差分数组 O(1) 完成多次区间统一加减\n避坑：强烈建议使用 1-indexed（从下标 1 开始），彻底省去 l=0 的边界特判。',
         'vector<long long> pre(n + 1, 0);\nfor (int i = 1; i <= n; i++) pre[i] = pre[i - 1] + a[i];\n// 查询 [l, r]: pre[r] - pre[l - 1]',
         'pre = [0] * (n + 1)\nfor i in range(1, n + 1):\n    pre[i] = pre[i - 1] + a[i - 1]',
         'long[] pre = new long[n + 1];\nfor (int i = 1; i <= n; i++) pre[i] = pre[i - 1] + a[i];',
         '[{"title":"OI Wiki - 前缀和 & 差分","tag":"外部百科","url":"https://oi-wiki.org/basic/prefix-sum/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 7, 2, '双指针与滑动窗口', '单调区间线性扫描与去重子串维护', '进阶', '5 小时', '6',
         '利用左右指针单调移动，将 O(n²) 区间枚举降为 O(n)\n掌握相向双指针与不定长滑动窗口维护技巧\n避坑：滑动窗口要求区间状态具有单调性（如全正数数组），含负数时不可直接滑窗。',
         'for (int l = 1, r = 1; r <= n; r++) {\n    sum += a[r];\n    while (sum >= S) { ans = min(ans, r - l + 1); sum -= a[l++]; }\n}',
         'l = 0\nsum_val = 0\nfor r, x in enumerate(a):\n    sum_val += x\n    while sum_val >= S:\n        ans = min(ans, r - l + 1)\n        sum_val -= a[l]\n        l += 1',
         'for (int l = 1, r = 1; r <= n; r++) {\n    sum += a[r];\n    while (sum >= S) { ans = Math.min(ans, r - l + 1); sum -= a[l++]; }\n}',
         '[{"title":"OI Wiki - 双指针","tag":"外部百科","url":"https://oi-wiki.org/misc/two-pointer/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 8, 2, '二分查找与二分答案', '统一边界防死循环，将最值转为单调判定', '进阶', '6 小时', '7',
         '熟练使用统一防死循环二分模板与 lower_bound / upper_bound\n学会将「最大化最小值 / 最小化最大值」转化为单调 check(mid)\n掌握实数二分的固定迭代次数写法\n避坑：记住左闭右闭统一模板；二分答案先确认 check(mid) 是否严格单调。',
         'long long l = 0, r = 1e9;\nwhile (l < r) {\n    long long mid = l + (r - l) / 2;\n    if (check(mid)) r = mid;\n    else l = mid + 1;\n}',
         'l, r = 0, 10**9\nwhile l < r:\n    mid = (l + r) // 2\n    if check(mid):\n        r = mid\n    else:\n        l = mid + 1',
         'long l = 0, r = 1_000_000_000L;\nwhile (l < r) {\n    long mid = l + (r - l) / 2;\n    if (check(mid)) r = mid;\n    else l = mid + 1;\n}',
         '[{"title":"OI Wiki - 二分","tag":"外部百科","url":"https://oi-wiki.org/basic/binary/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 9, 2, '贪心与思维构造', '区间调度、邻项交换证明与构造思维', '提高', '8 小时', '8',
         '掌握经典区间调度、哈夫曼合并与排序不等式贪心模型\n学会使用邻项交换法与反例验证贪心策略与构造方案\n避坑：贪心不要凭直觉猜，尽量用「邻项交换法」或反例验证正确性。',
         NULL,
         NULL,
         NULL,
         '[{"title":"OI Wiki - 贪心","tag":"外部百科","url":"https://oi-wiki.org/basic/greedy/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 10, 3, '栈、队列与单调结构', '括号匹配、单调栈与滑动窗口最值', '基础', '5 小时', '3',
         '掌握栈、队列与双端队列的基础应用与表达式求值\n使用单调栈 O(n) 求两侧最近更大/更小元素，单调队列求滑动窗口极值\n避坑：pop / top 前务必检查 !st.empty()，否则触发 Runtime Error。',
         'deque<int> q;\nfor (int i = 1; i <= n; i++) {\n    while (!q.empty() && a[q.back()] <= a[i]) q.pop_back();\n    q.push_back(i);\n}',
         'from collections import deque\nq = deque()\nfor i in range(n):\n    while q and a[q[-1]] <= a[i]:\n        q.pop()\n    q.append(i)',
         'Deque<Integer> q = new ArrayDeque<>();\nfor (int i = 1; i <= n; i++) {\n    while (!q.isEmpty() && a[q.peekLast()] <= a[i]) q.pollLast();\n    q.offerLast(i);\n}',
         '[{"title":"OI Wiki - 单调栈 & 单调队列","tag":"外部百科","url":"https://oi-wiki.org/ds/monotonous-stack/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 11, 3, '优先队列与 STL 映射', '小根堆、对顶堆、map/set 与反悔贪心', '进阶', '6 小时', '10',
         '熟练使用 priority_queue（大根堆 / 小根堆）与对顶堆维护中位数\n掌握 set / map / multiset 有序操作与反悔贪心技巧\n避坑：unordered_map 在 Codeforces 易被卡哈希冲突，优先用 map 或手写哈希。',
         'priority_queue<long long, vector<long long>, greater<long long>> pq;',
         'import heapq\npq = []\nheapq.heappush(pq, x)',
         'PriorityQueue<Long> pq = new PriorityQueue<>();',
         '[{"title":"OI Wiki - C++ STL 容器","tag":"外部百科","url":"https://oi-wiki.org/lang/csl/container/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 12, 3, '树状数组 (BIT)', 'lowbit 单点修改区间查询与逆序对计数', '提高', '8 小时', '6,11',
         '利用 lowbit 写出 10 行树状数组支持单点修改与前缀和查询\n结合离散化求逆序对，结合差分支持区间修改单点查询\n避坑：树状数组下标必须从 1 开始，add(0, v) 会导致 x += x & -x 死循环 TLE！',
         'void add(int x, long long v) { for (; x <= n; x += x & -x) bit[x] += v; }\nlong long sum(int x) { long long r = 0; for (; x; x -= x & -x) r += bit[x]; return r; }',
         'def add(x, v):\n    while x <= n:\n        bit[x] += v\n        x += x & -x\n\ndef query(x):\n    r = 0\n    while x > 0:\n        r += bit[x]\n        x -= x & -x\n    return r',
         'void add(int x, long v) { for (; x <= n; x += x & -x) bit[x] += v; }\nlong sum(int x) { long r = 0; for (; x > 0; x -= x & -x) r += bit[x]; return r; }',
         '[{"title":"OI Wiki - 树状数组","tag":"外部百科","url":"https://oi-wiki.org/ds/fenwick/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 13, 3, '线段树与懒标记', '4 倍空间、区间修改 pushdown 与权值线段树', '困难', '12 小时', '12',
         '掌握线段树 build / pushup / pushdown / update / query 标准框架\n熟练处理加乘复合懒标记顺序与权值线段树查询第 k 小\n避坑：线段树数组务必开 4 倍 N 空间；区间修改下传懒标记后别忘了清零父节点 tag。',
         'void pushdown(int p, int l, int r) {\n    if (!tag[p]) return;\n    int mid = (l + r) >> 1;\n    apply(p<<1, l, mid, tag[p]);\n    apply(p<<1|1, mid+1, r, tag[p]);\n    tag[p] = 0;\n}',
         '# 线段树空间需开 4 * n，注意下传懒标记后清零父节点标记',
         'void pushdown(int p, int l, int r) {\n    if (tag[p] == 0) return;\n    int mid = (l + r) >> 1;\n    apply(p << 1, l, mid, tag[p]);\n    apply(p << 1 | 1, mid + 1, r, tag[p]);\n    tag[p] = 0;\n}',
         '[{"title":"OI Wiki - 线段树","tag":"外部百科","url":"https://oi-wiki.org/ds/seg/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 14, 4, '并查集与图存储', '邻接表建图、路径压缩与带权并查集', '进阶', '5 小时', '3',
         '熟练使用 vector 邻接表存储有向图、无向图与带权图\n掌握路径压缩与按秩合并并查集，了解扩展域/带权并查集\n避坑：并查集别忘了初始化 fa[i] = i，find 中加上路径压缩 fa[x] = find(fa[x])。',
         'int find(int x) { return fa[x] == x ? x : fa[x] = find(fa[x]); }',
         'def find(x):\n    while fa[x] != x:\n        fa[x] = fa[fa[x]]\n        x = fa[x]\n    return x',
         'int find(int x) { return fa[x] == x ? x : (fa[x] = find(fa[x])); }',
         '[{"title":"OI Wiki - 并查集","tag":"外部百科","url":"https://oi-wiki.org/ds/dsu/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 15, 4, 'BFS 与拓扑排序', '网格最短步数、Kahn 拓扑排序与 0-1 BFS', '进阶', '6 小时', '10,14',
         '掌握无权图与网格 BFS 最短路、多源 BFS 与 0-1 BFS\n利用入度队列（Kahn 算法）实现有向无环图拓扑排序与判环\n避坑：BFS 入队瞬间就要标记 visited，绝不要等到出队才标记（会导致 MLE/TLE）。',
         'queue<int> q;\nfor (int i = 1; i <= n; i++) if (deg[i] == 0) q.push(i);\nwhile (!q.empty()) { int u = q.front(); q.pop(); /* ... */ }',
         'from collections import deque\nq = deque(i for i in range(1, n + 1) if deg[i] == 0)\nwhile q:\n    u = q.popleft()',
         'Deque<Integer> q = new ArrayDeque<>();\nfor (int i = 1; i <= n; i++) if (deg[i] == 0) q.offer(i);\nwhile (!q.isEmpty()) { int u = q.poll(); }',
         '[{"title":"OI Wiki - 拓扑排序","tag":"外部百科","url":"https://oi-wiki.org/graph/topo/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 16, 4, '最短路 (Dijkstra)', '堆优化单源最短路、反图与分层图建模', '提高', '8 小时', '11,15',
         '掌握堆优化 Dijkstra O((n+m) log n) 求非负权图单源最短路\n了解 Floyd 全源最短路、反图建边与分层图最短路建模\n避坑：Dijkstra 仅适用于非负权边；弹出堆顶后必须判 if (d > dist[u]) continue;。',
         'priority_queue<pair<long long,int>, vector<pair<long long,int>>, greater<>> pq;\ndist[s] = 0; pq.push({0, s});\nwhile (!pq.empty()) {\n    auto [d, u] = pq.top(); pq.pop();\n    if (d > dist[u]) continue;\n    for (auto [v, w] : g[u])\n        if (dist[v] > d + w) pq.push({dist[v] = d + w, v});\n}',
         'import heapq\ndist[s] = 0\npq = [(0, s)]\nwhile pq:\n    d, u = heapq.heappop(pq)\n    if d > dist[u]: continue\n    for v, w in g[u]:\n        if dist[v] > d + w:\n            dist[v] = d + w\n            heapq.heappush(pq, (dist[v], v))',
         'PriorityQueue<long[]> pq = new PriorityQueue<>(Comparator.comparingLong(a -> a[0]));\ndist[s] = 0; pq.offer(new long[]{0, s});',
         '[{"title":"OI Wiki - 最短路","tag":"外部百科","url":"https://oi-wiki.org/graph/shortest-path/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 17, 4, '最小生成树与 LCA', 'Kruskal 生成树、倍增 LCA 与树上差分', '困难', '10 小时', '16',
         '结合排序与并查集编写 Kruskal 最小生成树\n掌握树上倍增最近公共祖先 (LCA) 与树上点/边差分\n避坑：倍增 LCA 预处理先枚举 k（步长）再枚举节点，注意根节点的深度设为 1。',
         'for (int k = 19; k >= 0; k--)\n    if (fa[u][k] != fa[v][k]) u = fa[u][k], v = fa[v][k];\nreturn fa[u][0];',
         'for k in range(19, -1, -1):\n    if fa[u][k] != fa[v][k]:\n        u, v = fa[u][k], fa[v][k]\nreturn fa[u][0]',
         'for (int k = 19; k >= 0; k--)\n    if (fa[u][k] != fa[v][k]) { u = fa[u][k]; v = fa[v][k]; }\nreturn fa[u][0];',
         '[{"title":"OI Wiki - 最近公共祖先","tag":"外部百科","url":"https://oi-wiki.org/graph/lca/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 18, 5, '递归与 DFS 回溯', '排列组合枚举、状态恢复与可行性剪枝', '进阶', '6 小时', '3,4',
         '熟练掌握全排列、组合枚举与棋盘类回溯框架\n善用可行性剪枝、最优性剪枝与搜索顺序优化减少状态数\n避坑：回溯递归返回前务必恢复现场（vis[x] = false），并尽早加上可行性剪枝。',
         'void dfs(int u) {\n    if (u == n) { /* 统计答案 */ return; }\n    for (int i = 1; i <= n; i++) if (!vis[i]) {\n        vis[i] = true; path.push_back(i);\n        dfs(u + 1);\n        path.pop_back(); vis[i] = false;\n    }\n}',
         'def dfs(u):\n    if u == n:\n        return\n    for i in range(1, n + 1):\n        if not vis[i]:\n            vis[i] = True; path.append(i)\n            dfs(u + 1)\n            path.pop(); vis[i] = False',
         'void dfs(int u) {\n    if (u == n) return;\n    for (int i = 1; i <= n; i++) if (!vis[i]) {\n        vis[i] = true; dfs(u + 1); vis[i] = false;\n    }\n}',
         '[{"title":"OI Wiki - 搜索概述","tag":"外部百科","url":"https://oi-wiki.org/search/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 19, 5, '记忆化与线性 DP', '记忆化搜索过渡 DP、LCS 与 O(n log n) LIS', '提高', '8 小时', '18',
         '借助记忆化搜索自然过渡到自底向上动态规划\n掌握数字三角形、LCS 与 O(n log n) 二分求 LIS\n避坑：先写清楚 dp[i] 的准确定义与边界初值（求最小值时初始化为 INF）。',
         '// 最长上升子序列 O(n log n)\nvector<int> tail;\nfor (int x : a) {\n    auto it = lower_bound(tail.begin(), tail.end(), x);\n    if (it == tail.end()) tail.push_back(x); else *it = x;\n}',
         'from bisect import bisect_left\ntail = []\nfor x in a:\n    i = bisect_left(tail, x)\n    if i == len(tail): tail.append(x)\n    else: tail[i] = x',
         '// 明确 dp[i] 状态定义、初始边界与转移方向',
         '[{"title":"OI Wiki - 动态规划基础","tag":"外部百科","url":"https://oi-wiki.org/dp/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 20, 5, '背包 DP 专题', '0-1 背包、完全背包与二进制拆分多重背包', '提高', '8 小时', '19',
         '彻底区分 0-1 背包、完全背包、多重背包与分组背包\n掌握二进制拆分将多重背包转化为 0-1 背包的技巧\n避坑：一维滚动数组：0-1 背包容量倒序枚举，完全背包容量正序枚举！',
         'for (int i = 1; i <= n; i++)\n    for (int j = W; j >= w[i]; j--)\n        dp[j] = max(dp[j], dp[j - w[i]] + v[i]);',
         'for w_i, v_i in items:\n    for j in range(W, w_i - 1, -1):\n        dp[j] = max(dp[j], dp[j - w_i] + v_i)',
         'for (int i = 1; i <= n; i++)\n    for (int j = W; j >= w[i]; j--)\n        dp[j] = Math.max(dp[j], dp[j - w[i]] + v[i]);',
         '[{"title":"OI Wiki - 背包 DP","tag":"外部百科","url":"https://oi-wiki.org/dp/knapsack/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 21, 5, '区间、树形与状压 DP', '石子合并、树上选点与位运算状态压缩', '困难', '12 小时', '20',
         '掌握区间 DP 枚举区间长度 + 断点的标准写法\n理解树形 DP 自底向上合并子树与状压 DP 位运算转移\n避坑：区间 DP 外层按区间长度从小到大枚举；状压 DP 通常限制 N ≤ 20 并用位运算转移。',
         'for (int len = 2; len <= n; len++)\n    for (int l = 1; l + len - 1 <= n; l++) {\n        int r = l + len - 1;\n        for (int k = l; k < r; k++) dp[l][r] = min(dp[l][r], dp[l][k] + dp[k+1][r] + cost(l,r));\n    }',
         'for length in range(2, n + 1):\n    for l in range(1, n - length + 2):\n        r = l + length - 1\n        for k in range(l, r):\n            dp[l][r] = min(dp[l][r], dp[l][k] + dp[k + 1][r] + cost(l, r))',
         'for (int len = 2; len <= n; len++)\n    for (int l = 1; l + len - 1 <= n; l++) {\n        int r = l + len - 1;\n        for (int k = l; k < r; k++) dp[l][r] = Math.min(dp[l][r], dp[l][k] + dp[k + 1][r] + cost(l, r));\n    }',
         '[{"title":"OI Wiki - 区间 DP","tag":"外部百科","url":"https://oi-wiki.org/dp/interval/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 22, 6, '最大公约数与素数筛', '辗转相除法、欧拉线性筛与质因数分解', '基础', '5 小时', '4',
         '掌握辗转相除法求 GCD / LCM 与唯一分解定理\n熟练编写 O(n) 欧拉线性筛筛选素数并维护最小质因子\n避坑：求 lcm 时先除后乘：a / __gcd(a, b) * b，防止 a * b 溢出 long long；欧拉筛每个合数只被最小质因子筛一次。',
         '// 线性筛（欧拉筛）\nvector<int> primes;\nvector<bool> vis(n + 1, false);\nfor (int i = 2; i <= n; i++) {\n    if (!vis[i]) primes.push_back(i);\n    for (int p : primes) {\n        if (1LL * i * p > n) break;\n        vis[i * p] = true;\n        if (i % p == 0) break;\n    }\n}',
         'primes = []\nvis = [False] * (n + 1)\nfor i in range(2, n + 1):\n    if not vis[i]: primes.append(i)\n    for p in primes:\n        if i * p > n: break\n        vis[i * p] = True\n        if i % p == 0: break',
         'List<Integer> primes = new ArrayList<>();\nboolean[] vis = new boolean[n + 1];\nfor (int i = 2; i <= n; i++) {\n    if (!vis[i]) primes.add(i);\n    for (int p : primes) {\n        if (1L * i * p > n) break;\n        vis[i * p] = true;\n        if (i % p == 0) break;\n    }\n}',
         '[{"title":"OI Wiki - 筛法","tag":"外部百科","url":"https://oi-wiki.org/math/number-theory/sieve/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 23, 6, '快速幂与模运算逆元', '二进制快速幂、费马小定理与矩阵快速幂', '进阶', '6 小时', '22',
         '熟练编写二进制快速幂与矩阵快速幂加速线性递推\n掌握费马小定理与线性递推求模意义下的乘法逆元\n避坑：减法取模务必写 ((a - b) % mod + mod) % mod 避免负数；费马小定理求逆元要求 mod 为质数且 gcd(a, mod) = 1。',
         'long long qpow(long long a, long long b, long long mod) {\n    long long res = 1 % mod;\n    for (a %= mod; b; b >>= 1, a = a * a % mod)\n        if (b & 1) res = res * a % mod;\n    return res;\n}\n// mod 为质数时，a 的逆元为 qpow(a, mod - 2, mod)',
         '# Python 内置 pow(a, b, mod) 与模逆元 pow(a, -1, mod)\nres = pow(a, b, mod)\ninv_a = pow(a, mod - 2, mod)',
         'long qpow(long a, long b, long mod) {\n    long res = 1 % mod;\n    for (a %= mod; b > 0; b >>= 1, a = a * a % mod)\n        if ((b & 1) == 1) res = res * a % mod;\n    return res;\n}',
         '[{"title":"OI Wiki - 快速幂 & 乘法逆元","tag":"外部百科","url":"https://oi-wiki.org/math/binary-exponentiation/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 24, 6, '组合计数与容斥原理', '阶乘逆元预处理、容斥计数与卡特兰数', '提高', '8 小时', '23',
         'O(n) 预处理阶乘与逆元阶乘，O(1) 计算组合数 C(n, m)\n掌握容斥原理、卡特兰数与 Lucas 定理解决计数问题\n避坑：预处理阶乘 fac[i] 与逆元阶乘 inv[i] 后，单次查询 C(n, m) 仅需 O(1)；别忘了特判 m < 0 || m > n 返回 0。',
         'long long C(int n, int m) {\n    if (m < 0 || m > n) return 0;\n    return fac[n] * inv[m] % MOD * inv[n - m] % MOD;\n}',
         'def C(n, m):\n    if m < 0 or m > n: return 0\n    return fac[n] * inv[m] % MOD * inv[n - m] % MOD',
         'long C(int n, int m) {\n    if (m < 0 || m > n) return 0;\n    return fac[n] * inv[m] % MOD * inv[n - m] % MOD;\n}',
         '[{"title":"OI Wiki - 组合数学","tag":"外部百科","url":"https://oi-wiki.org/math/combinatorics/combination/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 25, 6, '扩欧、同余与博弈', '扩展欧几里得、CRT 同余与 Nim/SG 博弈', '困难', '10 小时', '24',
         '熟练运用扩展欧几里得求解线性同余方程与一般模逆元\n掌握中国剩余定理 (CRT / exCRT) 与 Nim 博弈 / SG 函数\n避坑：线性同余方程 ax ≡ b (mod m) 有解当且仅当 gcd(a, m) | b；Nim 博弈先手必胜当且仅当异或和不为 0。',
         'long long exgcd(long long a, long long b, long long &x, long long &y) {\n    if (!b) { x = 1; y = 0; return a; }\n    long long d = exgcd(b, a % b, y, x);\n    y -= a / b * x;\n    return d;\n}',
         'def exgcd(a, b):\n    if b == 0: return a, 1, 0\n    d, y, x = exgcd(b, a % b)\n    return d, x, y - (a // b) * x',
         'long[] exgcd(long a, long b) {\n    if (b == 0) return new long[]{a, 1, 0};\n    long[] r = exgcd(b, a % b);\n    return new long[]{r[0], r[2], r[1] - (a / b) * r[2]};\n}',
         '[{"title":"OI Wiki - 扩展欧几里得算法","tag":"外部百科","url":"https://oi-wiki.org/math/number-theory/gcd/"}]',
         67, 5, 4, 1
) AS `seed_nodes`
WHERE @should_seed_learning_guide = 1;


/* 2026.12.27 比赛虚拟参赛（Contest Virtual Participation / VP）表结构与字段升级 */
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

SET @has_contest_allow_vp := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contest' AND COLUMN_NAME = 'allow_vp'
);
SET @sql_add_contest_allow_vp := IF(
  @has_contest_allow_vp = 0,
  'ALTER TABLE `contest` ADD COLUMN `allow_vp` tinyint(1) NOT NULL DEFAULT ''1'' COMMENT ''是否允许赛后虚拟参赛(VP)'' AFTER `allow_end_submit`',
  'SELECT ''contest.allow_vp already exists, skipped'' AS migration_info'
);
PREPARE stmt_add_contest_allow_vp FROM @sql_add_contest_allow_vp;
EXECUTE stmt_add_contest_allow_vp;
DEALLOCATE PREPARE stmt_add_contest_allow_vp;

SET @has_record_vp_id := (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contest_record' AND COLUMN_NAME = 'vp_id'
);
SET @sql_add_record_vp_id := IF(
  @has_record_vp_id = 0,
  'ALTER TABLE `contest_record` ADD COLUMN `vp_id` bigint(20) unsigned DEFAULT NULL COMMENT ''关联VP场次ID，正式赛与普通赛后提交为NULL'' AFTER `checked`',
  'SELECT ''contest_record.vp_id already exists, skipped'' AS migration_info'
);
PREPARE stmt_add_record_vp_id FROM @sql_add_record_vp_id;
EXECUTE stmt_add_record_vp_id;
DEALLOCATE PREPARE stmt_add_record_vp_id;

SET @has_idx_record_vp := (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'contest_record' AND INDEX_NAME = 'idx_contest_record_vp_id'
);
SET @sql_add_idx_record_vp := IF(
  @has_idx_record_vp = 0,
  'ALTER TABLE `contest_record` ADD KEY `idx_contest_record_vp_id` (`cid`, `vp_id`)',
  'SELECT ''idx_contest_record_vp_id already exists, skipped'' AS migration_info'
);
PREPARE stmt_add_idx_record_vp FROM @sql_add_idx_record_vp;
EXECUTE stmt_add_idx_record_vp;
DEALLOCATE PREPARE stmt_add_idx_record_vp;
