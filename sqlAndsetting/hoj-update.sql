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
  `code` varchar(32) NOT NULL COMMENT '分支/阶段编号，例如 basics/thinking/ds/graph/dp/math/string',
  `title` varchar(100) NOT NULL COMMENT '阶段标题',
  `subtitle` varchar(255) DEFAULT NULL COMMENT '阶段简介',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '排序，升序',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用',
  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_learning_stage_code` (`code`),
  KEY `idx_learning_stage_sort` (`sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OJ学习引导阶段/技能树分支表';

-- 幂等补齐 learning_stage.code 唯一索引
SET @should_add_uk_learning_stage_code := IF(
  (SELECT COUNT(1) FROM information_schema.STATISTICS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'learning_stage' AND INDEX_NAME = 'uk_learning_stage_code') = 0
  AND (SELECT COUNT(1) - COUNT(DISTINCT LOWER(TRIM(`code`))) FROM `learning_stage`) = 0,
  1,
  0
);
SET @sql_uk_learning_stage_code := IF(
  @should_add_uk_learning_stage_code = 1,
  'ALTER TABLE `learning_stage` ADD UNIQUE KEY `uk_learning_stage_code` (`code`)',
  'SET @learning_guide_noop := 0'
);
PREPARE stmt_uk_learning_stage_code FROM @sql_uk_learning_stage_code;
EXECUTE stmt_uk_learning_stage_code;
DEALLOCATE PREPARE stmt_uk_learning_stage_code;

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
  `min_done_nodes` int(11) NOT NULL DEFAULT '0' COMMENT '解锁所需已完成节点总数(0表示不限制)',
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

-- 幂等补齐 learning_node.min_done_nodes 字段（兼容早期已建表环境）
SET @should_add_min_done_nodes := IF(
  (SELECT COUNT(1) FROM information_schema.COLUMNS
   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'learning_node' AND COLUMN_NAME = 'min_done_nodes') = 0,
  1,
  0
);
SET @sql_add_min_done_nodes := IF(
  @should_add_min_done_nodes = 1,
  'ALTER TABLE `learning_node` ADD COLUMN `min_done_nodes` int(11) NOT NULL DEFAULT ''0'' COMMENT ''解锁所需已完成节点总数(0表示不限制)'' AFTER `prerequisite_ids`',
  'SET @learning_guide_noop := 0'
);
PREPARE stmt_add_min_done_nodes FROM @sql_add_min_done_nodes;
EXECUTE stmt_add_min_done_nodes;
DEALLOCATE PREPARE stmt_add_min_done_nodes;

-- 仅当阶段表与节点表均为空（首次初始化）时写入默认 7 分支 52 节点原子化技能树，重复执行安全且不覆盖后台已有配置
SET @should_seed_learning_guide := IF(
  (SELECT COUNT(1) FROM `learning_stage`) = 0 AND (SELECT COUNT(1) FROM `learning_node`) = 0,
  1,
  0
);

INSERT IGNORE INTO `learning_stage` (`id`, `code`, `title`, `subtitle`, `sort_order`, `status`)
SELECT * FROM (
  SELECT 1 AS `id`, 'basics' AS `code`, '🌱 编程根基' AS `title`, '标准 I/O、循环模拟、数组排序、递归思维与位运算，打牢竞赛编程底座。' AS `subtitle`, 1 AS `sort_order`, 1 AS `status`
  UNION ALL SELECT 2, 'thinking', '⚡ 算法思维', '前缀和差分、双指针、二分与离散化、贪心与思维构造，建立复杂度直觉。', 2, 1
  UNION ALL SELECT 3, 'ds', '📦 数据结构', '栈队列、单调结构、堆与集合、并查集、ST 表、树状数组、线段树与分块。', 3, 1
  UNION ALL SELECT 4, 'graph', '🕸️ 图论专题', '图存储遍历、BFS、拓扑排序、单源与全源最短路、最小生成树与倍增 LCA。', 4, 1
  UNION ALL SELECT 5, 'dp', '🧠 搜索与 DP', 'DFS 回溯剪枝、记忆化搜索、线性/背包/区间/树形/状压 DP 与折半搜索。', 5, 1
  UNION ALL SELECT 6, 'math', '📐 数学与数论', '取模、快速幂、逆元、计数原理、组合数学、容斥、素数筛、扩欧与博弈论。', 6, 1
  UNION ALL SELECT 7, 'string', '🔤 字符串专题', '字符串基础操作、进制哈希、前缀函数 KMP 与字典树 Trie。', 7, 1
) AS `seed_stages`
WHERE @should_seed_learning_guide = 1;

INSERT IGNORE INTO `learning_node` (
  `id`, `stage_id`, `title`, `brief`, `difficulty`, `est_hours`, `prerequisite_ids`, `min_done_nodes`,
  `objectives`, `template_cpp`, `template_python`, `template_java`, `doc_links`,
  `pass_threshold`, `tag_mastery_target`, `sort_order`, `status`
)
SELECT * FROM (
  SELECT 1 AS `id`, 1 AS `stage_id`, '标准 I/O 与数据类型' AS `title`,
         '标准读写、多组/EOF 读入与 long long 范围' AS `brief`, '入门' AS `difficulty`, '2 小时' AS `est_hours`,
         CAST(NULL AS CHAR(255)) AS `prerequisite_ids`, 0 AS `min_done_nodes`,
         '严格按题目格式输出，掌握单组、T 组与 EOF 三种读入方式\n区分 int 与 long long 范围，关闭同步流加速大输入输出\n避坑：不要输出 "Please input:" 等提示语；超过 2×10⁹ 务必改用 long long，并避免混用 scanf 与关闭同步后的 cin。' AS `objectives`,
         '#include <bits/stdc++.h>\nusing namespace std;\nint main() {\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    long long a, b;\n    while (cin >> a >> b) cout << a + b << ''\\n'';\n    return 0;\n}' AS `template_cpp`,
         'import sys\nfor line in sys.stdin:\n    if not line.strip(): continue\n    a, b = map(int, line.split())\n    print(a + b)' AS `template_python`,
         'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        while (sc.hasNextLong()) System.out.println(sc.nextLong() + sc.nextLong());\n    }\n}' AS `template_java`,
         '[{"title":"OI Wiki - 复杂度与基础语法","tag":"外部百科","url":"https://oi-wiki.org/lang/"}]' AS `doc_links`,
         67 AS `pass_threshold`, 5 AS `tag_mastery_target`, 1 AS `sort_order`, 1 AS `status`
  UNION ALL
  SELECT 2, 1, '分支、循环与模拟', '条件分支、嵌套循环与过程模拟推演', '入门', '3 小时', '1', 0,
         '熟练使用 if/else、for/while 循环拆解题意规则并准确模拟\n养成先手算最小边界样例（n=0, n=1）再编码的习惯\n避坑：模拟题务必在草稿纸验证边界条件与循环终止条件，防止死循环或漏判边界。',
         '#include <bits/stdc++.h>\nusing namespace std;\nint main() {\n    int n; long long ans = 0;\n    cin >> n;\n    for (int i = 1; i <= n; i++) ans += i;\n    cout << ans << ''\\n'';\n    return 0;\n}',
         'n = int(input())\nprint(sum(range(1, n + 1)))',
         'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int n = sc.nextInt(); long ans = 0;\n        for (int i = 1; i <= n; i++) ans += i;\n        System.out.println(ans);\n    }\n}',
         '[{"title":"OI Wiki - 模拟","tag":"外部百科","url":"https://oi-wiki.org/basic/simulate/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 3, 1, '一维与二维数组', '全局大数组、vector 与矩阵网格遍历', '入门', '3 小时', '2', 0,
         '熟练使用静态全局数组与 vector 存储序列和二维网格\n掌握方向数组 dx/dy 遍历网格四邻域与越界检查\n避坑：大数组必须开在全局区或使用 vector（局部栈数组超几 MB 会直接 RE 爆栈）。',
         'const int dx[4] = {-1, 1, 0, 0}, dy[4] = {0, 0, -1, 1};\n// 遍历 (x, y) 的四邻域并判界\nfor (int d = 0; d < 4; d++) {\n    int nx = x + dx[d], ny = y + dy[d];\n    if (nx >= 0 && nx < n && ny >= 0 && ny < m) { /* ... */ }\n}',
         'DIRS = [(-1, 0), (1, 0), (0, -1), (0, 1)]\nfor dx, dy in DIRS:\n    nx, ny = x + dx, y + dy\n    if 0 <= nx < n and 0 <= ny < m:\n        pass',
         'int[] dx = {-1, 1, 0, 0}, dy = {0, 0, -1, 1};\nfor (int d = 0; d < 4; d++) {\n    int nx = x + dx[d], ny = y + dy[d];\n    if (nx >= 0 && nx < n && ny >= 0 && ny < m) { /* ... */ }\n}',
         '[{"title":"OI Wiki - 数组与容器基础","tag":"外部百科","url":"https://oi-wiki.org/lang/csl/sequence-container/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 4, 1, '排序与自定义比较', 'sort 排序、结构体与多关键字比较器', '入门', '3 小时', '3', 0,
         '掌握 O(n log n) 排序与结构体多关键字自定义比较函数\n理解稳定排序 stable_sort 与排序去重（sort + unique）\n避坑：C++ sort 比较函数必须满足严格弱序（相等时必须返回 false，绝不能写 <= 导致越界崩溃）。',
         'struct Item { int a, b; };\nsort(v.begin(), v.end(), [](const Item &x, const Item &y) {\n    return x.a != y.a ? x.a < y.a : x.b > y.b;\n});',
         'items.sort(key=lambda x: (x[0], -x[1]))',
         'Arrays.sort(items, (x, y) -> x.a != y.a ? Integer.compare(x.a, y.a) : Integer.compare(y.b, x.b));',
         '[{"title":"OI Wiki - 排序简介","tag":"外部百科","url":"https://oi-wiki.org/basic/sort-intro/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 5, 1, '函数与递归思维', '问题拆解、递归边界与调用栈分析', '基础', '3 小时', '2', 0,
         '学会用函数封装子逻辑，用「基准条件 + 规模缩小」设计递归\n理解递归调用栈深度与时间复杂度的递推分析\n避坑：递归前先写清晰终止条件；Python 默认递归栈深 1000，深递归需 sys.setrecursionlimit(10**6)。',
         'long long fact(int n) {\n    if (n <= 1) return 1;\n    return n * fact(n - 1);\n}',
         'import sys\nsys.setrecursionlimit(10**6)\ndef fact(n):\n    return 1 if n <= 1 else n * fact(n - 1)',
         'long fact(int n) {\n    return n <= 1 ? 1L : n * fact(n - 1);\n}',
         '[{"title":"OI Wiki - 递归与分治","tag":"外部百科","url":"https://oi-wiki.org/basic/divide-and-conquer/"}]',
         67, 5, 5, 1
  UNION ALL
  SELECT 6, 1, '二进制与位运算', '按位操作、lowbit 与二进制子集枚举', '基础', '4 小时', '2', 0,
         '熟练掌握与(&)、或(|)、异或(^)、移位(<< / >>)及 lowbit(x) = x & -x\n掌握用整数掩码 mask 枚举 n 个元素的全部子集及子集的子集\n避坑：位运算符优先级低于 == 与 +，务必加括号 ((x >> k) & 1)；左移超过 30 位必须用 1LL << k 防止溢出。',
         'int lowbit(int x) { return x & -x; }\nbool hasBit(long long x, int k) { return (x >> k) & 1LL; }\nfor (int mask = 0; mask < (1 << n); mask++) { /* 枚举子集 */ }',
         'def lowbit(x): return x & -x\nfor mask in range(1 << n):\n    pass',
         'int lowbit(int x) { return x & -x; }\nfor (int mask = 0; mask < (1 << n); mask++) { /* ... */ }',
         '[{"title":"OI Wiki - 位运算","tag":"外部百科","url":"https://oi-wiki.org/math/bit/"}]',
         67, 5, 6, 1
  UNION ALL
  SELECT 7, 2, '前缀和与差分', '1-indexed 一维/二维前缀和与 O(1) 区间差分', '基础', '4 小时', '3', 0,
         '熟练编写 1-indexed 一维与二维前缀和，O(1) 查询任意子区间/子矩阵和\n利用差分数组将多次区间加减压缩为 O(1) 修改 + O(n) 还原\n避坑：统一使用 1-indexed（下标从 1 开始），可彻底避免 l=0 的边界特判；前缀和数组记得开 long long。',
         'vector<long long> pre(n + 1, 0);\nfor (int i = 1; i <= n; i++) pre[i] = pre[i - 1] + a[i];\n// 区间 [l, r] 和: pre[r] - pre[l - 1]',
         'pre = [0] * (n + 1)\nfor i in range(1, n + 1):\n    pre[i] = pre[i - 1] + a[i - 1]',
         'long[] pre = new long[n + 1];\nfor (int i = 1; i <= n; i++) pre[i] = pre[i - 1] + a[i];',
         '[{"title":"OI Wiki - 前缀和 & 差分","tag":"外部百科","url":"https://oi-wiki.org/basic/prefix-sum/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 8, 2, '枚举与双指针', '单调窗口扫描、相向双指针与子串维护', '基础', '4 小时', '3', 0,
         '利用左右指针单调不回退的性质，将 O(n²) 暴力区间枚举优化到 O(n)\n熟练处理最短/最长满足条件的连续子数组与相向夹逼问题\n避坑：滑动窗口依赖区间单调性（如全正数数组），若数组含负数则窗口扩张/收缩不再单调，不可直接滑窗。',
         'long long sum = 0;\nint ans = n + 1;\nfor (int l = 1, r = 1; r <= n; r++) {\n    sum += a[r];\n    while (sum >= S) { ans = min(ans, r - l + 1); sum -= a[l++]; }\n}',
         'l = 0; s = 0; ans = n + 1\nfor r, x in enumerate(a):\n    s += x\n    while s >= S:\n        ans = min(ans, r - l + 1)\n        s -= a[l]; l += 1',
         'long sum = 0; int ans = n + 1;\nfor (int l = 1, r = 1; r <= n; r++) {\n    sum += a[r];\n    while (sum >= S) { ans = Math.min(ans, r - l + 1); sum -= a[l++]; }\n}',
         '[{"title":"OI Wiki - 双指针","tag":"外部百科","url":"https://oi-wiki.org/misc/two-pointer/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 9, 2, '二分查找', '有序序列查找与 lower_bound / upper_bound', '基础', '4 小时', '4', 0,
         '掌握有序数组上找首个 ≥x 与首个 >x 位置的统一无死循环模板\n熟练调用 C++ lower_bound/upper_bound 或 Python bisect\n避坑：用 l + (r - l) / 2 防相加溢出；找最大合法值时 mid 必须向上取整 l + (r - l + 1) / 2，否则当 r = l + 1 会死循环。',
         'int l = 0, r = n; // 返回首个 >= target 的下标\nwhile (l < r) {\n    int mid = l + (r - l) / 2;\n    if (a[mid] >= target) r = mid;\n    else l = mid + 1;\n}',
         'from bisect import bisect_left, bisect_right\npos = bisect_left(a, target)',
         'int l = 0, r = n;\nwhile (l < r) {\n    int mid = l + (r - l) / 2;\n    if (a[mid] >= target) r = mid; else l = mid + 1;\n}',
         '[{"title":"OI Wiki - 二分","tag":"外部百科","url":"https://oi-wiki.org/basic/binary/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 10, 2, '离散化', '保序坐标压缩：排序、去重与二分映射', '进阶', '3 小时', '9', 0,
         '将值域极大（如 ±10⁹）但数量有限（n ≤ 2×10⁵）的坐标压缩到 1..m\n熟练组合 sort + unique + lower_bound 完成离散化与反向还原\n避坑：若涉及区间 [l, r] 覆盖或差分离散化，记得同时加入端点 r+1 避免相邻不连续区间被误合并。',
         'vector<long long> vals = orig;\nsort(vals.begin(), vals.end());\nvals.erase(unique(vals.begin(), vals.end()), vals.end());\nauto getId = [&](long long x) {\n    return (int)(lower_bound(vals.begin(), vals.end(), x) - vals.begin()) + 1;\n};',
         'vals = sorted(set(orig))\nfrom bisect import bisect_left\nget_id = lambda x: bisect_left(vals, x) + 1',
         'long[] vals = Arrays.stream(orig).distinct().sorted().toArray();\n// Arrays.binarySearch(vals, x) + 1',
         '[{"title":"OI Wiki - 离散化","tag":"外部百科","url":"https://oi-wiki.org/misc/discrete/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 11, 2, '二分答案', '最大化最小值 / 最小化最大值与实数二分', '进阶', '5 小时', '9', 4,
         '识别单调判定结构，将最优化求解转化为更容易编写的 check(mid)\n掌握实数二分固定迭代 80~100 次避免精度死循环的写法\n避坑：务必先证明 check(mid) 关于 mid 严格单调，且搜索上下界 [l, r] 完整覆盖真实答案区间。',
         'long long l = 0, r = 1e12;\nwhile (l < r) {\n    long long mid = l + (r - l) / 2;\n    if (check(mid)) r = mid;\n    else l = mid + 1;\n}',
         'l, r = 0, 10**12\nwhile l < r:\n    mid = (l + r) // 2\n    if check(mid): r = mid\n    else: l = mid + 1',
         'long l = 0, r = 1_000_000_000_000L;\nwhile (l < r) {\n    long mid = l + (r - l) / 2;\n    if (check(mid)) r = mid; else l = mid + 1;\n}',
         '[{"title":"OI Wiki - 二分答案","tag":"外部百科","url":"https://oi-wiki.org/basic/binary/"}]',
         67, 5, 5, 1
  UNION ALL
  SELECT 12, 2, '贪心策略', '区间调度、排序不等式与邻项交换证明', '进阶', '6 小时', '4', 5,
         '掌握经典区间选点/不相交区间、哈夫曼合并与排序不等式模型\n学会用「邻项交换法」与「调整法」严格推导排序关键字\n避坑：贪心最忌凭直觉猜策略，写代码前至少构造 2 组反例或用邻项交换法验证局部最优能导出全局最优。',
         '// 经典区间调度：按右端点升序贪心选取\nsort(segs.begin(), segs.end(), [](auto &x, auto &y){ return x.second < y.second; });\nint cnt = 0, lastR = INT_MIN;\nfor (auto &[l, r] : segs) if (l >= lastR) { cnt++; lastR = r; }',
         'segs.sort(key=lambda x: x[1])\ncnt, last_r = 0, -10**18\nfor l, r in segs:\n    if l >= last_r:\n        cnt += 1; last_r = r',
         'Arrays.sort(segs, Comparator.comparingInt(s -> s[1]));\nint cnt = 0, lastR = Integer.MIN_VALUE;\nfor (int[] s : segs) if (s[0] >= lastR) { cnt++; lastR = s[1]; }',
         '[{"title":"OI Wiki - 贪心","tag":"外部百科","url":"https://oi-wiki.org/basic/greedy/"}]',
         67, 5, 6, 1
  UNION ALL
  SELECT 13, 2, '思维构造与不变量', '奇偶性、守恒量、归纳构造与极端原理', '提高', '8 小时', NULL, 12,
         '通过打表找规律、分析操作下的不变量（奇偶性/模余/逆序对奇偶）判断无解\n掌握分奇偶讨论、逐步归约与对称配对等常见构造手法\n避坑：构造题先验证小规模 n=1,2,3,4 的边界特判，写完构造方案后务必手写 Checker 核验所有约束。',
         NULL,
         NULL,
         NULL,
         '[{"title":"OI Wiki - 构造","tag":"外部百科","url":"https://oi-wiki.org/basic/constructive/"}]',
         67, 5, 7, 1
  UNION ALL
  SELECT 14, 3, '栈与队列', 'stack / queue / deque 与括号表达式求值', '基础', '4 小时', '3', 0,
         '掌握后进先出（栈）、先进先出（队列）与双端队列基础操作\n熟练实现括号匹配、逆波兰表达式与双端队列模拟\n避坑：调用 top() / front() / pop() 前必须判 !empty()，否则触发未定义行为或 RE。',
         'stack<char> st;\nfor (char c : s) {\n    if (c == ''('') st.push(c);\n    else if (!st.empty()) st.pop();\n}',
         'st = []\nfor c in s:\n    if c == "(": st.append(c)\n    elif st: st.pop()',
         'Deque<Character> st = new ArrayDeque<>();\nfor (char c : s.toCharArray()) {\n    if (c == ''('') st.push(c); else if (!st.isEmpty()) st.pop();\n}',
         '[{"title":"OI Wiki - 栈与队列","tag":"外部百科","url":"https://oi-wiki.org/ds/stack/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 15, 3, '单调栈与单调队列', 'O(n) 两侧最近极值与滑动窗口最值', '进阶', '5 小时', '14', 0,
         '使用单调栈线性求每个元素左侧/右侧首个更大或更小元素（直方图最大矩形）\n使用单调队列维护定长滑动窗口内的最大值与最小值\n避坑：队列中通常存下标而非数值，每次先弹队头过期下标，再从队尾弹出破坏单调性的元素。',
         'deque<int> q;\nfor (int i = 1; i <= n; i++) {\n    while (!q.empty() && q.front() <= i - k) q.pop_front();\n    while (!q.empty() && a[q.back()] <= a[i]) q.pop_back();\n    q.push_back(i);\n    if (i >= k) ans.push_back(a[q.front()]);\n}',
         'from collections import deque\nq = deque()\nfor i in range(n):\n    while q and q[0] <= i - k: q.popleft()\n    while q and a[q[-1]] <= a[i]: q.pop()\n    q.append(i)',
         'Deque<Integer> q = new ArrayDeque<>();\nfor (int i = 1; i <= n; i++) {\n    while (!q.isEmpty() && q.peekFirst() <= i - k) q.pollFirst();\n    while (!q.isEmpty() && a[q.peekLast()] <= a[i]) q.pollLast();\n    q.offerLast(i);\n}',
         '[{"title":"OI Wiki - 单调栈 & 单调队列","tag":"外部百科","url":"https://oi-wiki.org/ds/monotonous-stack/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 16, 3, '哈希表与有序集合', 'map / set / multiset 动态维护与前驱后继', '基础', '4 小时', '3', 0,
         '熟练使用 map/set 统计频次、去重，以及利用 lower_bound 查询前驱后继\n区分 multiset.erase(val)（删全部）与 multiset.erase(it)（只删一个）\n避坑：Codeforces 存在针对 unordered_map 的卡哈希构造，竞赛优先用 map 或自定义随机盐哈希。',
         'multiset<int> ms;\nms.insert(x);\nauto it = ms.find(x);\nif (it != ms.end()) ms.erase(it); // 仅删除一个 x',
         'from collections import Counter\ncnt = Counter(a)',
         'TreeMap<Integer, Integer> cnt = new TreeMap<>();\ncnt.merge(x, 1, Integer::sum);',
         '[{"title":"OI Wiki - 关联式容器","tag":"外部百科","url":"https://oi-wiki.org/lang/csl/associative-container/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 17, 3, '优先队列（堆）', '大小根堆、对顶堆维护中位数与反悔贪心', '进阶', '4 小时', '14', 0,
         '熟练使用大根堆与小根堆在 O(log n) 内插入元素并提取当前极值\n掌握对顶堆动态维护第 k 大/中位数以及堆驱动的反悔贪心\n避坑：C++ priority_queue 默认是大根堆，小根堆需传 greater<T>；自定义结构体比较方向与 sort 相反。',
         'priority_queue<long long, vector<long long>, greater<long long>> minHeap;\nminHeap.push(x);\nlong long top = minHeap.top(); minHeap.pop();',
         'import heapq\nh = []\nheapq.heappush(h, x)\ntop = heapq.heappop(h)',
         'PriorityQueue<Long> minHeap = new PriorityQueue<>();\nminHeap.offer(x);\nlong top = minHeap.poll();',
         '[{"title":"OI Wiki - 二叉堆与优先队列","tag":"外部百科","url":"https://oi-wiki.org/ds/binary-heap/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 18, 3, '并查集 (DSU)', '路径压缩、按秩合并与带权/扩展域并查集', '进阶', '5 小时', '3,5', 0,
         '熟练编写路径压缩 + 按大小/秩合并的并查集维护动态连通分量\n了解带权并查集与扩展域（种类）并查集处理相对关系约束\n避坑：务必先初始化 fa[i] = i；合并时必须合并根节点 unite(find(x), find(y))，切勿直接改 fa[x] = y。',
         'struct DSU {\n    vector<int> fa, sz;\n    DSU(int n): fa(n + 1), sz(n + 1, 1) { iota(fa.begin(), fa.end(), 0); }\n    int find(int x) { return fa[x] == x ? x : fa[x] = find(fa[x]); }\n    bool unite(int a, int b) {\n        a = find(a); b = find(b); if (a == b) return false;\n        if (sz[a] < sz[b]) swap(a, b);\n        fa[b] = a; sz[a] += sz[b]; return true;\n    }\n};',
         'def find(x):\n    while fa[x] != x:\n        fa[x] = fa[fa[x]]\n        x = fa[x]\n    return x',
         'int find(int x) { return fa[x] == x ? x : (fa[x] = find(fa[x])); }',
         '[{"title":"OI Wiki - 并查集","tag":"外部百科","url":"https://oi-wiki.org/ds/dsu/"}]',
         67, 5, 5, 1
  UNION ALL
  SELECT 19, 3, '倍增与 ST 表', '二进制倍增思想与静态 RMQ O(1) 查询', '提高', '6 小时', '6,7', 8,
         '理解「按 2^k 步长预处理」的倍增思想，打通树上 LCA 等高阶算法\n熟练编写 O(n log n) 预处理、O(1) 查询静态区间最值/GCD 的 ST 表\n避坑：ST 表仅适用于满足可重复贡献（幂等性，如 max/min/gcd）的静态区间查询，不能直接用于区间求和。',
         'for (int i = 1; i <= n; i++) st[0][i] = a[i];\nfor (int k = 1; (1 << k) <= n; k++)\n    for (int i = 1; i + (1 << k) - 1 <= n; i++)\n        st[k][i] = max(st[k - 1][i], st[k - 1][i + (1 << (k - 1))]);\n// 查询 [l, r]: int k = __lg(r - l + 1); max(st[k][l], st[k][r - (1 << k) + 1]);',
         'import math\nk = (r - l + 1).bit_length() - 1\nans = max(st[k][l], st[k][r - (1 << k) + 1])',
         'int k = 31 - Integer.numberOfLeadingZeros(r - l + 1);\nint ans = Math.max(st[k][l], st[k][r - (1 << k) + 1]);',
         '[{"title":"OI Wiki - ST 表与倍增","tag":"外部百科","url":"https://oi-wiki.org/ds/sparse-table/"}]',
         67, 5, 6, 1
  UNION ALL
  SELECT 20, 3, '树状数组 (BIT)', 'lowbit 单点修改前缀查询与逆序对计数', '提高', '6 小时', '6,7', 8,
         '利用 lowbit 写出 10 行树状数组支持 O(log n) 单点修改与前缀和查询\n结合离散化求逆序对，结合差分支持区间修改单点查询\n避坑：树状数组下标必须从 1 开始，调用 add(0, v) 会导致 x += x & -x 死循环 TLE！',
         'void add(int x, long long v) { for (; x <= n; x += x & -x) bit[x] += v; }\nlong long sum(int x) { long long r = 0; for (; x > 0; x -= x & -x) r += bit[x]; return r; }',
         'def add(x, v):\n    while x <= n: bit[x] += v; x += x & -x\ndef query(x):\n    r = 0\n    while x > 0: r += bit[x]; x -= x & -x\n    return r',
         'void add(int x, long v) { for (; x <= n; x += x & -x) bit[x] += v; }\nlong sum(int x) { long r = 0; for (; x > 0; x -= x & -x) r += bit[x]; return r; }',
         '[{"title":"OI Wiki - 树状数组","tag":"外部百科","url":"https://oi-wiki.org/ds/fenwick/"}]',
         67, 5, 7, 1
  UNION ALL
  SELECT 21, 3, '线段树与懒标记', '4 倍空间、区间修改 pushdown 与权值线段树', '困难', '10 小时', '5,20', 14,
         '掌握 build / pushup / pushdown / update / query 完整线段树框架\n熟练处理加乘复合懒标记顺序、线段树二分与权值线段树\n避坑：线段树数组务必开 4 * N 空间；下传懒标记后别忘了清零父节点 tag 并正确乘以区间长度。',
         'void pushdown(int p, int l, int r) {\n    if (!tag[p]) return;\n    int mid = (l + r) >> 1;\n    apply(p << 1, l, mid, tag[p]);\n    apply(p << 1 | 1, mid + 1, r, tag[p]);\n    tag[p] = 0;\n}',
         '# 线段树数组开 4 * n，下传懒标记后务必清零父节点标记',
         'void pushdown(int p, int l, int r) {\n    if (tag[p] == 0) return;\n    int mid = (l + r) >> 1;\n    apply(p << 1, l, mid, tag[p]);\n    apply(p << 1 | 1, mid + 1, r, tag[p]);\n    tag[p] = 0;\n}',
         '[{"title":"OI Wiki - 线段树","tag":"外部百科","url":"https://oi-wiki.org/ds/seg/"}]',
         67, 5, 8, 1
  UNION ALL
  SELECT 22, 3, '分块与根号思想', '优雅暴力分块：整块打标记、散块暴力重构', '困难', '8 小时', '7', 18,
         '以块长 B ≈ √n 划分序列，平衡单次修改与查询的复杂度至 O(√n)\n解决线段树难以直接合并的区间众数、区间开方、区间排名等问题\n避坑：当查询左右端点落在同一块内时务必走单块暴力分支，不要重复遍历导致重复计算。',
         'int B = max(1, (int)sqrt(n));\n// bel[i] = (i - 1) / B + 1，整块维护块标记，散块暴力更新后同步块信息',
         'import math\nB = max(1, int(math.isqrt(n)))',
         'int B = Math.max(1, (int) Math.sqrt(n));',
         '[{"title":"OI Wiki - 分块思想","tag":"外部百科","url":"https://oi-wiki.org/ds/decompose/"}]',
         67, 5, 9, 1
  UNION ALL
  SELECT 23, 4, '图的存储与遍历', '邻接表建图、DFS 连通块与树上遍历', '基础', '4 小时', '3,5', 0,
         '熟练使用 vector 邻接表存储有向图、无向图、带权图与树结构\n掌握图上 DFS 判连通分量、二分图染色以及树的深度/子树大小统计\n避坑：无向图加边需双向添加且数组/边数空间开 2 倍；树上 DFS 传父节点 fa 即可防回头，无需额外 vis。',
         'vector<vector<int>> g(n + 1);\nvoid dfs(int u, int fa) {\n    sz[u] = 1;\n    for (int v : g[u]) if (v != fa) { dfs(v, u); sz[u] += sz[v]; }\n}',
         'def dfs(u, fa):\n    sz[u] = 1\n    for v in g[u]:\n        if v != fa:\n            dfs(v, u); sz[u] += sz[v]',
         'void dfs(int u, int fa) {\n    sz[u] = 1;\n    for (int v : g[u]) if (v != fa) { dfs(v, u); sz[u] += sz[v]; }\n}',
         '[{"title":"OI Wiki - 图的存储","tag":"外部百科","url":"https://oi-wiki.org/graph/save/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 24, 4, '广度优先搜索 (BFS)', '无权图/网格最短路、多源 BFS 与 0-1 BFS', '进阶', '5 小时', '14,23', 0,
         '掌握队列按层扩展求无权图与迷宫最短步数、多源 BFS 同步扩散\n掌握边权仅为 0/1 时的双端队列 0-1 BFS O(V+E) 求最短路\n避坑：BFS 入队瞬间就要标记 dist/vis，绝不可等到出队才标记，否则节点重复入队导致 MLE/TLE！',
         'vector<int> dist(n + 1, -1);\nqueue<int> q; dist[s] = 0; q.push(s);\nwhile (!q.empty()) {\n    int u = q.front(); q.pop();\n    for (int v : g[u]) if (dist[v] == -1) { dist[v] = dist[u] + 1; q.push(v); }\n}',
         'from collections import deque\ndist = [-1] * (n + 1); dist[s] = 0; q = deque([s])\nwhile q:\n    u = q.popleft()\n    for v in g[u]:\n        if dist[v] == -1: dist[v] = dist[u] + 1; q.append(v)',
         'int[] dist = new int[n + 1]; Arrays.fill(dist, -1);\nDeque<Integer> q = new ArrayDeque<>(); dist[s] = 0; q.offer(s);\nwhile (!q.isEmpty()) {\n    int u = q.poll();\n    for (int v : g[u]) if (dist[v] == -1) { dist[v] = dist[u] + 1; q.offer(v); }\n}',
         '[{"title":"OI Wiki - BFS（图论）","tag":"外部百科","url":"https://oi-wiki.org/graph/bfs/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 25, 4, '拓扑排序', 'Kahn 入度队列、DAG 判环与字典序拓扑', '进阶', '4 小时', '24', 0,
         '利用入度队列（Kahn 算法）在 O(V+E) 内生成有向无环图拓扑序\n通过出队节点数是否等于 n 判定有向图是否存在环，支持 DAG 上递推\n避坑：要求最小字典序拓扑序时只需把普通队列换成小根堆 priority_queue。',
         'queue<int> q;\nfor (int i = 1; i <= n; i++) if (deg[i] == 0) q.push(i);\nvector<int> order;\nwhile (!q.empty()) {\n    int u = q.front(); q.pop(); order.push_back(u);\n    for (int v : g[u]) if (--deg[v] == 0) q.push(v);\n}',
         'from collections import deque\nq = deque(i for i in range(1, n + 1) if deg[i] == 0)\norder = []\nwhile q:\n    u = q.popleft(); order.append(u)\n    for v in g[u]:\n        deg[v] -= 1\n        if deg[v] == 0: q.append(v)',
         'Deque<Integer> q = new ArrayDeque<>();\nfor (int i = 1; i <= n; i++) if (deg[i] == 0) q.offer(i);\nwhile (!q.isEmpty()) {\n    int u = q.poll();\n    for (int v : g[u]) if (--deg[v] == 0) q.offer(v);\n}',
         '[{"title":"OI Wiki - 拓扑排序","tag":"外部百科","url":"https://oi-wiki.org/graph/topo/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 26, 4, '单源最短路 (Dijkstra)', '堆优化 Dijkstra、反图与分层图建模', '提高', '6 小时', '17,24', 0,
         '熟练编写堆优化 Dijkstra O((V+E) log V) 求解非负权图单源最短路\n掌握建反图求多源到单汇最短路、以及分层图处理免费券/状态切换\n避坑：Dijkstra 仅适用于非负权边！弹出堆顶后必须判 if (d > dist[u]) continue; 否则退化为指数/平方复杂度。',
         'priority_queue<pair<long long,int>, vector<pair<long long,int>>, greater<>> pq;\ndist[s] = 0; pq.push({0, s});\nwhile (!pq.empty()) {\n    auto [d, u] = pq.top(); pq.pop();\n    if (d > dist[u]) continue;\n    for (auto [v, w] : g[u])\n        if (dist[v] > d + w) pq.push({dist[v] = d + w, v});\n}',
         'import heapq\ndist[s] = 0; pq = [(0, s)]\nwhile pq:\n    d, u = heapq.heappop(pq)\n    if d > dist[u]: continue\n    for v, w in g[u]:\n        if dist[v] > d + w:\n            dist[v] = d + w; heapq.heappush(pq, (dist[v], v))',
         'PriorityQueue<long[]> pq = new PriorityQueue<>(Comparator.comparingLong(a -> a[0]));\ndist[s] = 0; pq.offer(new long[]{0, s});',
         '[{"title":"OI Wiki - 最短路","tag":"外部百科","url":"https://oi-wiki.org/graph/shortest-path/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 27, 4, '负权与全源最短路', 'Bellman-Ford / SPFA 判负环与 Floyd 算法', '提高', '6 小时', '23', 12,
         '掌握 Floyd 三重循环 O(n³) 求全源最短路、传递闭包与最小环\n掌握 Bellman-Ford / SPFA 处理负权边并检测图中是否存在负环\n避坑：Floyd 最外层循环必须是中转点 k！若把 k 放最内层答案完全错误；SPFA 在网格/菊花图易被卡，非负权请用 Dijkstra。',
         'for (int k = 1; k <= n; k++)\n    for (int i = 1; i <= n; i++)\n        for (int j = 1; j <= n; j++)\n            d[i][j] = min(d[i][j], d[i][k] + d[k][j]);',
         'for k in range(1, n + 1):\n    for i in range(1, n + 1):\n        for j in range(1, n + 1):\n            if d[i][k] + d[k][j] < d[i][j]:\n                d[i][j] = d[i][k] + d[k][j]',
         'for (int k = 1; k <= n; k++)\n    for (int i = 1; i <= n; i++)\n        for (int j = 1; j <= n; j++)\n            d[i][j] = Math.min(d[i][j], d[i][k] + d[k][j]);',
         '[{"title":"OI Wiki - Floyd 与 Bellman-Ford","tag":"外部百科","url":"https://oi-wiki.org/graph/shortest-path/"}]',
         67, 5, 5, 1
  UNION ALL
  SELECT 28, 4, '最小生成树 (MST)', 'Kruskal（排序 + 并查集）与稠密图 Prim', '提高', '6 小时', '4,18,23', 0,
         '结合边权排序与并查集编写 Kruskal O(m log m) 求最小生成树\n理解稠密图 O(n²) Prim 算法与「最小瓶颈路在 MST 上」的重要性质\n避坑：图不连通时不存在生成树，结束时务必检查已选边数是否等于 n - 1。',
         'sort(edges.begin(), edges.end(), [](auto &a, auto &b){ return a.w < b.w; });\nlong long total = 0; int used = 0;\nfor (auto &e : edges) if (dsu.unite(e.u, e.v)) { total += e.w; used++; }',
         'edges.sort(key=lambda e: e[2])\ntotal = used = 0\nfor u, v, w in edges:\n    if unite(u, v): total += w; used += 1',
         'edges.sort(Comparator.comparingInt(e -> e.w));\nlong total = 0; int used = 0;\nfor (Edge e : edges) if (unite(e.u, e.v)) { total += e.w; used++; }',
         '[{"title":"OI Wiki - 最小生成树","tag":"外部百科","url":"https://oi-wiki.org/graph/mst/"}]',
         67, 5, 6, 1
  UNION ALL
  SELECT 29, 4, '树上基础与 LCA', '树的直径重心、倍增最近公共祖先与树上差分', '困难', '8 小时', '19,23', 14,
         '掌握两次 DFS/BFS 求树直径、DFS 求树重心与欧拉序/DFS 序\n熟练编写倍增 LCA 在 O(log n) 内求任意两点最近公共祖先与树上距离\n避坑：倍增 LCA 预处理先枚举 k 再枚举节点，根节点深度 dep[root] 设为 1（0 留作虚拟空节点哨兵）。',
         'int lca(int u, int v) {\n    if (dep[u] < dep[v]) swap(u, v);\n    for (int k = 19; k >= 0; k--) if (dep[fa[u][k]] >= dep[v]) u = fa[u][k];\n    if (u == v) return u;\n    for (int k = 19; k >= 0; k--) if (fa[u][k] != fa[v][k]) u = fa[u][k], v = fa[v][k];\n    return fa[u][0];\n}',
         'def lca(u, v):\n    if dep[u] < dep[v]: u, v = v, u\n    for k in range(19, -1, -1):\n        if dep[fa[u][k]] >= dep[v]: u = fa[u][k]\n    if u == v: return u\n    for k in range(19, -1, -1):\n        if fa[u][k] != fa[v][k]: u, v = fa[u][k], fa[v][k]\n    return fa[u][0]',
         'int lca(int u, int v) {\n    if (dep[u] < dep[v]) { int t = u; u = v; v = t; }\n    for (int k = 19; k >= 0; k--) if (dep[fa[u][k]] >= dep[v]) u = fa[u][k];\n    if (u == v) return u;\n    for (int k = 19; k >= 0; k--) if (fa[u][k] != fa[v][k]) { u = fa[u][k]; v = fa[v][k]; }\n    return fa[u][0];\n}',
         '[{"title":"OI Wiki - 最近公共祖先","tag":"外部百科","url":"https://oi-wiki.org/graph/lca/"}]',
         67, 5, 7, 1
  UNION ALL
  SELECT 30, 5, 'DFS 回溯与剪枝', '排列组合枚举、现场恢复与可行性/最优性剪枝', '进阶', '6 小时', '5', 0,
         '熟练编写全排列、组合、子集与棋盘 N 皇后类 DFS 回溯框架\n善用可行性剪枝、最优性剪枝、去重剪枝与搜索顺序优化减少状态数\n避坑：回溯返回前务必严格恢复现场（vis[x] = false / pop_back），否则后续分支读到脏状态。',
         'void dfs(int u) {\n    if (u == n) { /* 统计答案 */ return; }\n    for (int i = 1; i <= n; i++) if (!vis[i]) {\n        vis[i] = true; path.push_back(i);\n        dfs(u + 1);\n        path.pop_back(); vis[i] = false;\n    }\n}',
         'def dfs(u):\n    if u == n: return\n    for i in range(1, n + 1):\n        if not vis[i]:\n            vis[i] = True; path.append(i)\n            dfs(u + 1)\n            path.pop(); vis[i] = False',
         'void dfs(int u) {\n    if (u == n) return;\n    for (int i = 1; i <= n; i++) if (!vis[i]) {\n        vis[i] = true; dfs(u + 1); vis[i] = false;\n    }\n}',
         '[{"title":"OI Wiki - 搜索与剪枝","tag":"外部百科","url":"https://oi-wiki.org/search/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 31, 5, '记忆化搜索', '重叠子问题缓存：从 DFS 自然过渡到 DP', '进阶', '5 小时', '30', 0,
         '识别无后效性的重叠子问题，用 memo 数组缓存已计算状态避免重复递归\n学会先用记忆化搜索验证状态定义与转移正确性，再按需改为递推\n避坑：记忆化初值不能与合法答案冲突（例如答案可能为 0 或负数时，改用单独 vis 数组或特殊哨兵值）。',
         'long long solve(int i, int j) {\n    if (i == n) return 0;\n    if (vis[i][j]) return memo[i][j];\n    vis[i][j] = true;\n    return memo[i][j] = max(solve(i + 1, j), solve(i + 1, j + 1)) + a[i][j];\n}',
         'from functools import lru_cache\n@lru_cache(maxsize=None)\ndef solve(i, j):\n    if i == n: return 0\n    return max(solve(i + 1, j), solve(i + 1, j + 1)) + a[i][j]',
         'long solve(int i, int j) {\n    if (i == n) return 0;\n    if (vis[i][j]) return memo[i][j];\n    vis[i][j] = true;\n    return memo[i][j] = Math.max(solve(i + 1, j), solve(i + 1, j + 1)) + a[i][j];\n}',
         '[{"title":"OI Wiki - 记忆化搜索","tag":"外部百科","url":"https://oi-wiki.org/dp/memo/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 32, 5, '线性 DP', '状态定义、递推转移、LCS 与 O(n log n) LIS', '提高', '6 小时', '31', 0,
         '熟练提炼「前 i 个元素 / 以 i 结尾」的状态定义与转移方程\n掌握最大子段和、最长公共子序列 (LCS) 与二分优化最长上升子序列 (LIS)\n避坑：写转移前先明确边界初值——求最小值时非法状态初始化为极大值 INF，求方案数时初始化为 0 并设 dp[0] = 1。',
         'vector<int> tail;\nfor (int x : a) {\n    auto it = lower_bound(tail.begin(), tail.end(), x);\n    if (it == tail.end()) tail.push_back(x); else *it = x;\n}\n// LIS 长度为 tail.size()',
         'from bisect import bisect_left\ntail = []\nfor x in a:\n    i = bisect_left(tail, x)\n    if i == len(tail): tail.append(x)\n    else: tail[i] = x',
         '// 明确 dp[i] 定义、边界初值与转移方向；LIS 可用二分维护 tail 数组',
         '[{"title":"OI Wiki - 动态规划基础","tag":"外部百科","url":"https://oi-wiki.org/dp/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 33, 5, '背包 DP 专题', '0-1 背包、完全背包、多重背包二进制拆分与分组背包', '提高', '7 小时', '32', 0,
         '彻底掌握 0-1、完全、多重、分组四类背包模型及滚动数组优化\n掌握二进制拆分将多重背包复杂度降为 O(W · Σ log c_i)\n避坑：一维滚动数组：0-1 背包容量必须倒序枚举，完全背包容量必须正序枚举！恰好装满时 dp[1..W] 初始化为 -INF。',
         'for (int i = 1; i <= n; i++)\n    for (int j = W; j >= w[i]; j--)\n        dp[j] = max(dp[j], dp[j - w[i]] + v[i]);',
         'for wi, vi in items:\n    for j in range(W, wi - 1, -1):\n        dp[j] = max(dp[j], dp[j - wi] + vi)',
         'for (int i = 1; i <= n; i++)\n    for (int j = W; j >= w[i]; j--)\n        dp[j] = Math.max(dp[j], dp[j - w[i]] + v[i]);',
         '[{"title":"OI Wiki - 背包 DP","tag":"外部百科","url":"https://oi-wiki.org/dp/knapsack/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 34, 5, '区间 DP', '按区间长度转移、断点枚举与环形破环成链', '困难', '7 小时', '32', 12,
         '掌握「外层枚举区间长度 len、中层枚举左端点 l、内层枚举断点 k」标准模板\n掌握将环形合并问题倍长数组为 2n 的破环成链技巧\n避坑：区间 DP 必须按区间长度从小到大转移，切勿直接从 l=1..n、r=l..n 正序枚举导致子区间尚未计算！',
         'for (int len = 2; len <= n; len++)\n    for (int l = 1; l + len - 1 <= n; l++) {\n        int r = l + len - 1;\n        for (int k = l; k < r; k++)\n            dp[l][r] = min(dp[l][r], dp[l][k] + dp[k + 1][r] + cost(l, r));\n    }',
         'for length in range(2, n + 1):\n    for l in range(1, n - length + 2):\n        r = l + length - 1\n        for k in range(l, r):\n            dp[l][r] = min(dp[l][r], dp[l][k] + dp[k + 1][r] + cost(l, r))',
         'for (int len = 2; len <= n; len++)\n    for (int l = 1; l + len - 1 <= n; l++) {\n        int r = l + len - 1;\n        for (int k = l; k < r; k++)\n            dp[l][r] = Math.min(dp[l][r], dp[l][k] + dp[k + 1][r] + cost(l, r));\n    }',
         '[{"title":"OI Wiki - 区间 DP","tag":"外部百科","url":"https://oi-wiki.org/dp/interval/"}]',
         67, 5, 5, 1
  UNION ALL
  SELECT 35, 5, '树形 DP', '自底向上子树合并、最大独立集与换根 DP', '困难', '8 小时', '23,32', 14,
         '在树上 DFS 后序遍历中将各子树状态合并到父节点（如没有上司的舞会）\n掌握树上背包与二次扫描换根 DP 求解每个节点作为根时的答案\n避坑：树形背包枚举体积上下界应卡紧当前子树大小 sz[u] 与 sz[v]，可将复杂度从 O(n³) 降至 O(n²)。',
         'void dfs(int u, int fa) {\n    dp[u][0] = 0; dp[u][1] = val[u];\n    for (int v : g[u]) if (v != fa) {\n        dfs(v, u);\n        dp[u][0] += max(dp[v][0], dp[v][1]);\n        dp[u][1] += dp[v][0];\n    }\n}',
         'def dfs(u, fa):\n    dp[u][0], dp[u][1] = 0, val[u]\n    for v in g[u]:\n        if v != fa:\n            dfs(v, u)\n            dp[u][0] += max(dp[v][0], dp[v][1])\n            dp[u][1] += dp[v][0]',
         'void dfs(int u, int fa) {\n    dp[u][0] = 0; dp[u][1] = val[u];\n    for (int v : g[u]) if (v != fa) {\n        dfs(v, u);\n        dp[u][0] += Math.max(dp[v][0], dp[v][1]);\n        dp[u][1] += dp[v][0];\n    }\n}',
         '[{"title":"OI Wiki - 树形 DP","tag":"外部百科","url":"https://oi-wiki.org/dp/tree/"}]',
         67, 5, 6, 1
  UNION ALL
  SELECT 36, 5, '状态压缩 DP', '二进制掩码表示集合状态与子集转移', '困难', '8 小时', '6,32', 16,
         '利用二进制位掩码压缩小规模集合（通常 n ≤ 20）的状态，解决 TSP/棋盘覆盖问题\n熟练运用枚举子集的子集技巧 for (int sub = mask; sub; sub = (sub - 1) & mask) 实现 O(3^n)\n避坑：开数组前先算空间：1 << 20 约 10⁶，若再乘第二维 n=20 则约 80MB，注意控制数据类型与空间上限。',
         'for (int mask = 0; mask < (1 << n); mask++)\n    for (int sub = mask; sub > 0; sub = (sub - 1) & mask) {\n        /* 枚举 mask 的所有非空子集 sub，总计 O(3^n) */\n    }',
         'for mask in range(1 << n):\n    sub = mask\n    while sub:\n        sub = (sub - 1) & mask',
         'for (int mask = 0; mask < (1 << n); mask++)\n    for (int sub = mask; sub > 0; sub = (sub - 1) & mask) { /* ... */ }',
         '[{"title":"OI Wiki - 状压 DP","tag":"外部百科","url":"https://oi-wiki.org/dp/state/"}]',
         67, 5, 7, 1
  UNION ALL
  SELECT 37, 5, '折半搜索与启发式搜索', 'Meet-in-the-Middle 折半合并与 A* / IDA*', '困难', '8 小时', '9,30', 18,
         '用折半搜索将 n ≈ 40 的 2^n 枚举拆成两段 2^(n/2)，再借排序/二分/哈希合并\n理解双向 BFS 与估价函数满足可行性（不大于真实剩余代价）的 A* / IDA*\n避坑：折半搜索合并阶段要防止漏算全不选（空集 0）情况，排序后用 upper_bound/双指针精准配对。',
         '// Meet-in-the-Middle: 分别 DFS 前半与后半得到集合 L、R，排序 R 后对每个 x∈L 二分查找',
         '# 将原序列切半分别枚举全部子集和，排序右侧后用 bisect 统计满足条件的组合',
         '// 将 n 个元素拆成前后两半分别搜索，再排序二分合并结果',
         '[{"title":"OI Wiki - 折半搜索 & 启发式搜索","tag":"外部百科","url":"https://oi-wiki.org/search/bidirectional/"}]',
         67, 5, 8, 1
  UNION ALL
  SELECT 38, 6, '取模运算与同余基础', '加减乘取模性质、负数取模与中间溢出防护', '基础', '3 小时', '2', 0,
         '掌握同余记号 a ≡ b (mod m) 及加、减、乘运算的取模分配律（除法不能直接取模！）\n熟练处理 C++/Java 负数取模问题与大数乘法的溢出防护\n避坑：减法取模务必写 ((a - b) % MOD + MOD) % MOD；两数相乘前先各自 % MOD 且转 long long，模数达 10¹⁸ 时使用 __int128 或龟速乘。',
         'const long long MOD = 1000000007;\nlong long addMod(long long a, long long b) { return (a % MOD + b % MOD) % MOD; }\nlong long subMod(long long a, long long b) { return ((a - b) % MOD + MOD) % MOD; }\nlong long mulMod(long long a, long long b) { return (a % MOD) * (b % MOD) % MOD; }',
         'MOD = 10**9 + 7\n# Python % 运算结果天然非负，直接 (a - b) % MOD 即可',
         'static final long MOD = 1_000_000_007L;\nlong subMod(long a, long b) { return ((a - b) % MOD + MOD) % MOD; }',
         '[{"title":"OI Wiki - 同余基础","tag":"外部百科","url":"https://oi-wiki.org/math/number-theory/basic/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 39, 6, '快速幂', '二进制拆分 O(log b) 模幂运算与矩阵快速幂入门', '进阶', '3 小时', '6,38', 0,
         '通过指数的二进制拆分在 O(log b) 时间内计算 a^b mod m\n理解将整数乘法替换为矩阵乘法即可推广至矩阵快速幂加速线性递推\n避坑：res 初值必须写 1 % mod（防止 mod=1 时 b=0 错误返回 1）；底数先做 a %= mod 避免首轮 a*a 溢出。',
         'long long qpow(long long a, long long b, long long mod) {\n    long long res = 1 % mod;\n    for (a %= mod; b > 0; b >>= 1, a = a * a % mod)\n        if (b & 1) res = res * a % mod;\n    return res;\n}',
         'res = pow(a, b, mod)',
         'long qpow(long a, long b, long mod) {\n    long res = 1 % mod;\n    for (a %= mod; b > 0; b >>= 1, a = a * a % mod)\n        if ((b & 1) == 1) res = res * a % mod;\n    return res;\n}',
         '[{"title":"OI Wiki - 快速幂","tag":"外部百科","url":"https://oi-wiki.org/math/binary-exponentiation/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 40, 6, '最大公约数与素数判定', '辗转相除法 GCD/LCM、试除法素性判定与质因数分解', '基础', '3 小时', '2', 0,
         '掌握欧几里得辗转相除法求 GCD/LCM 及算术基本定理（唯一质因数分解）\n熟练编写 O(√n) 试除法判断素数与分解质因数\n避坑：求 lcm 务必先除后乘：a / gcd(a, b) * b，防止 a * b 溢出 long long；试除法循环条件写 i <= n / i 防止 i * i 溢出。',
         'long long gcd(long long a, long long b) { return b ? gcd(b, a % b) : a; }\nlong long lcm(long long a, long long b) { return a / gcd(a, b) * b; }',
         'import math\ng = math.gcd(a, b)\nl = a // g * b',
         'long gcd(long a, long b) { return b == 0 ? a : gcd(b, a % b); }\nlong lcm(long a, long b) { return a / gcd(a, b) * b; }',
         '[{"title":"OI Wiki - 最大公约数与素数","tag":"外部百科","url":"https://oi-wiki.org/math/number-theory/prime/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 41, 6, '素数筛法（埃氏 / 欧拉筛）', 'O(n) 欧拉线性筛筛选素数与最小质因子预处理', '进阶', '4 小时', '3,40', 0,
         '掌握埃拉托斯特尼筛法与 O(n) 欧拉线性筛批量求出 1..n 全部素数\n利用线性筛顺带预处理每个数的最小质因子 minp[i]，实现 O(log n) 极速质因数分解\n避坑：欧拉筛核心语句 if (i % p == 0) break; 确保每个合数仅被其最小质因子筛一次；判断 1LL * i * p > n 防止 int 溢出。',
         'vector<int> primes;\nvector<bool> vis(n + 1, false);\nfor (int i = 2; i <= n; i++) {\n    if (!vis[i]) primes.push_back(i);\n    for (int p : primes) {\n        if (1LL * i * p > n) break;\n        vis[i * p] = true;\n        if (i % p == 0) break;\n    }\n}',
         'primes = []\nvis = [False] * (n + 1)\nfor i in range(2, n + 1):\n    if not vis[i]: primes.append(i)\n    for p in primes:\n        if i * p > n: break\n        vis[i * p] = True\n        if i % p == 0: break',
         'List<Integer> primes = new ArrayList<>();\nboolean[] vis = new boolean[n + 1];\nfor (int i = 2; i <= n; i++) {\n    if (!vis[i]) primes.add(i);\n    for (int p : primes) {\n        if (1L * i * p > n) break;\n        vis[i * p] = true;\n        if (i % p == 0) break;\n    }\n}',
         '[{"title":"OI Wiki - 筛法","tag":"外部百科","url":"https://oi-wiki.org/math/number-theory/sieve/"}]',
         67, 5, 4, 1
  UNION ALL
  SELECT 42, 6, '乘法逆元', '模意义下的除法：费马小定理与 O(n) 线性递推逆元', '进阶', '4 小时', '39', 0,
         '理解乘法逆元定义 a · a⁻¹ ≡ 1 (mod p)，将模意义下的除法转化为乘逆元\n熟练使用费马小定理 qpow(a, p - 2, p) 求单点逆元，及线性递推 O(n) 预处理 1..n 逆元\n避坑：费马小定理求逆元要求模数 p 必须是质数且 a 不是 p 的倍数（p 非质数时需用扩展欧几里得）。',
         '// 1) 质数模数单点逆元: qpow(a, MOD - 2, MOD)\n// 2) O(n) 线性递推 1..n 的逆元\ninv[1] = 1;\nfor (int i = 2; i <= n; i++)\n    inv[i] = (MOD - MOD / i) * inv[MOD % i] % MOD;',
         '# 单点逆元 (Python 3.8+): pow(a, -1, MOD)\ninv = [0] * (n + 1); inv[1] = 1\nfor i in range(2, n + 1):\n    inv[i] = (MOD - MOD // i) * inv[MOD % i] % MOD',
         'inv[1] = 1;\nfor (int i = 2; i <= n; i++)\n    inv[i] = (MOD - MOD / i) * inv[(int)(MOD % i)] % MOD;',
         '[{"title":"OI Wiki - 乘法逆元","tag":"外部百科","url":"https://oi-wiki.org/math/number-theory/inverse/"}]',
         67, 5, 5, 1
  UNION ALL
  SELECT 43, 6, '计数原理与排列组合基础', '加法/乘法原理、排列数、杨辉三角与鸽巢原理', '基础', '4 小时', '2', 0,
         '明确分类相加（加法原理）与分步相乘（乘法原理），做到不重不漏\n掌握排列数 A(n,m)、组合数递推 C(n,m)=C(n-1,m)+C(n-1,m-1)（杨辉三角）与插空/捆绑/隔板法\n避坑：当模数非质数且 n ≤ 5000 时，直接用杨辉三角 O(n²) 递推求组合数，无需逆元！',
         '// 杨辉三角 O(n^2) 预处理组合数，不要求模数为质数\nfor (int i = 0; i <= n; i++) {\n    C[i][0] = 1;\n    for (int j = 1; j <= i; j++)\n        C[i][j] = (C[i - 1][j - 1] + C[i - 1][j]) % MOD;\n}',
         'C = [[0] * (n + 1) for _ in range(n + 1)]\nfor i in range(n + 1):\n    C[i][0] = 1\n    for j in range(1, i + 1):\n        C[i][j] = (C[i - 1][j - 1] + C[i - 1][j]) % MOD',
         'for (int i = 0; i <= n; i++) {\n    C[i][0] = 1;\n    for (int j = 1; j <= i; j++)\n        C[i][j] = (C[i - 1][j - 1] + C[i - 1][j]) % MOD;\n}',
         '[{"title":"OI Wiki - 排列组合","tag":"外部百科","url":"https://oi-wiki.org/math/combinatorics/combination/"}]',
         67, 5, 6, 1
  UNION ALL
  SELECT 44, 6, '组合数学与组合数', '阶乘逆元 O(1) 求 C(n,m)、二项式定理与卡特兰数', '提高', '6 小时', '42,43', 0,
         '结合逆元 O(n) 预处理阶乘 fac[i] 与逆元阶乘 invFac[i]，实现 O(1) 查询大范围组合数 C(n,m)\n掌握二项式定理、卡特兰数（括号序列/出栈序/二叉树计数）与 Lucas 定理\n避坑：逆序递推 invFac[i-1] = invFac[i] * i % MOD 仅需一次快速幂！查询 C(n,m) 务必先特判 m < 0 || m > n 返回 0。',
         'fac[0] = 1;\nfor (int i = 1; i <= N; i++) fac[i] = fac[i - 1] * i % MOD;\ninvFac[N] = qpow(fac[N], MOD - 2, MOD);\nfor (int i = N; i >= 1; i--) invFac[i - 1] = invFac[i] * i % MOD;\nlong long C(int n, int m) {\n    if (m < 0 || m > n) return 0;\n    return fac[n] * invFac[m] % MOD * invFac[n - m] % MOD;\n}',
         'def C(n, m):\n    if m < 0 or m > n: return 0\n    return fac[n] * invFac[m] % MOD * invFac[n - m] % MOD',
         'long C(int n, int m) {\n    if (m < 0 || m > n) return 0;\n    return fac[n] * invFac[m] % MOD * invFac[n - m] % MOD;\n}',
         '[{"title":"OI Wiki - 组合数学","tag":"外部百科","url":"https://oi-wiki.org/math/combinatorics/catalan/"}]',
         67, 5, 7, 1
  UNION ALL
  SELECT 45, 6, '容斥原理', '集合并交容斥、二进制枚举容斥与错排问题', '困难', '6 小时', '6,43', 14,
         '运用「奇加偶减」容斥公式将多约束计数转化为更简单的至少满足若干条件计数\n结合位运算枚举子集完成小规模条件（k ≤ 20）的容斥计数与错排公式\n避坑：容斥交替加减极易出现负数，每次加减后务必加 MOD 再取模。',
         'long long ans = 0;\nfor (int mask = 1; mask < (1 << k); mask++) {\n    long long term = calcIntersection(mask);\n    if (__builtin_popcount(mask) & 1) ans = (ans + term) % MOD;\n    else ans = (ans - term % MOD + MOD) % MOD;\n}',
         'ans = 0\nfor mask in range(1, 1 << k):\n    term = calc_intersection(mask)\n    if mask.bit_count() & 1: ans = (ans + term) % MOD\n    else: ans = (ans - term) % MOD',
         'long ans = 0;\nfor (int mask = 1; mask < (1 << k); mask++) {\n    long term = calcIntersection(mask);\n    if ((Integer.bitCount(mask) & 1) == 1) ans = (ans + term) % MOD;\n    else ans = (ans - term % MOD + MOD) % MOD;\n}',
         '[{"title":"OI Wiki - 容斥原理","tag":"外部百科","url":"https://oi-wiki.org/math/combinatorics/inclusion-exclusion-principle/"}]',
         67, 5, 8, 1
  UNION ALL
  SELECT 46, 6, '扩展欧几里得与同余方程', 'exgcd 解丢番图方程、一般模逆元与 CRT', '困难', '7 小时', '38,40', 14,
         '熟练编写 exgcd 求解不定方程 ax + by = gcd(a, b) 与模数非质数时的逆元\n掌握线性同余方程 ax ≡ b (mod m) 解的存在条件与中国剩余定理 (CRT / exCRT)\n避坑：ax ≡ b (mod m) 有解当且仅当 gcd(a, m) | b；求最小非负特解时按步长 m / gcd(a, m) 取正余。',
         'long long exgcd(long long a, long long b, long long &x, long long &y) {\n    if (!b) { x = 1; y = 0; return a; }\n    long long d = exgcd(b, a % b, y, x);\n    y -= a / b * x;\n    return d;\n}',
         'def exgcd(a, b):\n    if b == 0: return a, 1, 0\n    d, y, x = exgcd(b, a % b)\n    return d, x, y - (a // b) * x',
         'long[] exgcd(long a, long b) {\n    if (b == 0) return new long[]{a, 1, 0};\n    long[] r = exgcd(b, a % b);\n    return new long[]{r[0], r[2], r[1] - (a / b) * r[2]};\n}',
         '[{"title":"OI Wiki - 扩展欧几里得算法","tag":"外部百科","url":"https://oi-wiki.org/math/number-theory/gcd/"}]',
         67, 5, 9, 1
  UNION ALL
  SELECT 47, 6, '博弈论基础 (Nim / SG)', '必胜必败态、Nim 异或定理与 SG 函数', '困难', '7 小时', '6', 16,
         '掌握公平组合游戏的 P/N 态递推、巴什博弈与 Nim 游戏异或和判定定理\n熟练计算有向无环图博弈的 Sprague-Grundy (SG) 函数与 mex 运算\n避坑：Nim 和 SG 定理适用于「最后不能操作者判负」的正常规则；反常博弈（最后操作者判负）需额外特判全为 1 的局面。',
         'int xorSum = 0;\nfor (int x : piles) xorSum ^= x;\ncout << (xorSum ? "First" : "Second") << ''\\n'';',
         'xor_sum = 0\nfor x in piles: xor_sum ^= x\nprint("First" if xor_sum else "Second")',
         'int xorSum = 0;\nfor (int x : piles) xorSum ^= x;\nSystem.out.println(xorSum != 0 ? "First" : "Second");',
         '[{"title":"OI Wiki - 博弈论","tag":"外部百科","url":"https://oi-wiki.org/math/game-theory/impartial-game/"}]',
         67, 5, 10, 1
  UNION ALL
  SELECT 48, 7, '字符串基础与常用操作', 'string、getline 读行、ASCII 统计与常用 STL', '入门', '3 小时', '3', 0,
         '熟练使用 string / getline 处理含空格行输入与字符频次统计\n掌握 substr、find、to_string、stoll 与字符大小写转换\n避坑：cin >> n 后紧跟 getline 务必先消耗残留换行符；string::find 未找到时返回 string::npos（无符号极大值），切勿与 -1 混用。',
         'string s;\ngetline(cin >> ws, s); // 自动跳过前导空白与换行\nsize_t pos = s.find("abc");\nif (pos != string::npos) { /* 找到位置 pos */ }',
         's = input()\npos = s.find("abc")\nif pos != -1: pass',
         'String s = sc.nextLine();\nint pos = s.indexOf("abc");',
         '[{"title":"OI Wiki - 字符串基础","tag":"外部百科","url":"https://oi-wiki.org/string/basic/"}]',
         67, 5, 1, 1
  UNION ALL
  SELECT 49, 7, '字符串哈希', '进制滚动哈希、O(1) 子串判等与双哈希防冲突', '进阶', '4 小时', '38,48', 0,
         '利用多项式前缀哈希预处理，在 O(1) 内比较任意两个子串是否相等\n结合二分哈希求最长公共前缀 (LCP) 与回文子串判断\n避坑：单模自然溢出易被构造 Thue-Morse 串卡冲突，正式赛务必使用双哈希（两组质数模数如 10⁹+7 与 10⁹+9）。',
         'const long long B = 131, M = 1000000007;\n// h[i] = (h[i-1]*B + s[i]) % M; p[i] = p[i-1]*B % M;\nauto getHash = [&](int l, int r) {\n    return (h[r] - h[l - 1] * p[r - l + 1] % M + M) % M;\n};',
         'B, M = 131, 10**9 + 7\ndef get_hash(l, r):\n    return (h[r] - h[l - 1] * p[r - l + 1]) % M',
         'long getHash(int l, int r) {\n    return (h[r] - h[l - 1] * p[r - l + 1] % M + M) % M;\n}',
         '[{"title":"OI Wiki - 字符串哈希","tag":"外部百科","url":"https://oi-wiki.org/string/hash/"}]',
         67, 5, 2, 1
  UNION ALL
  SELECT 50, 7, '前缀函数与 KMP', 'π 数组定义、O(n+m) 线性匹配与字符串周期', '提高', '6 小时', '48', 12,
         '深刻理解前缀函数 π[i]（最长真前后缀长度）的增量回跳原理\n熟练运用 KMP 在线性时间内完成模式串匹配并求字符串最小循环节 n - π[n-1]\n避坑：务必统一 0-indexed 或 1-indexed 的 π 数组定义，切勿混写导致回跳死循环。',
         'vector<int> prefix_function(const string &s) {\n    int n = s.size();\n    vector<int> pi(n, 0);\n    for (int i = 1; i < n; i++) {\n        int j = pi[i - 1];\n        while (j > 0 && s[i] != s[j]) j = pi[j - 1];\n        if (s[i] == s[j]) j++;\n        pi[i] = j;\n    }\n    return pi;\n}',
         'def prefix_function(s: str):\n    pi = [0] * len(s)\n    for i in range(1, len(s)):\n        j = pi[i - 1]\n        while j > 0 and s[i] != s[j]: j = pi[j - 1]\n        if s[i] == s[j]: j += 1\n        pi[i] = j\n    return pi',
         'int[] prefixFunction(String s) {\n    int n = s.length(); int[] pi = new int[n];\n    for (int i = 1; i < n; i++) {\n        int j = pi[i - 1];\n        while (j > 0 && s.charAt(i) != s.charAt(j)) j = pi[j - 1];\n        if (s.charAt(i) == s.charAt(j)) j++;\n        pi[i] = j;\n    }\n    return pi;\n}',
         '[{"title":"OI Wiki - 前缀函数与 KMP","tag":"外部百科","url":"https://oi-wiki.org/string/kmp/"}]',
         67, 5, 3, 1
  UNION ALL
  SELECT 51, 7, '字典树 (Trie)', '字符前缀树检索与 0-1 Trie 最大异或对', '提高', '6 小时', '48', 12,
         '使用数组静态实现字典树，在 O(|S|) 内完成多模式串插入、查询与前缀计数\n了解将整数按二进制高位到低位插入的 0-1 Trie 求最大异或和\n避坑：Trie 节点总数上限为所有字符串总长度 + 1，多组数据切勿 memset 整个大数组，只需清理 0..idx。',
         'int tr[MAXN][26], cnt[MAXN], idx = 0;\nvoid insert(const string &s) {\n    int p = 0;\n    for (char c : s) {\n        int u = c - ''a'';\n        if (!tr[p][u]) tr[p][u] = ++idx;\n        p = tr[p][u];\n    }\n    cnt[p]++;\n}',
         'trie = [{}]; cnt = [0]\ndef insert(s):\n    p = 0\n    for c in s:\n        if c not in trie[p]:\n            trie[p][c] = len(trie); trie.append({}); cnt.append(0)\n        p = trie[p][c]\n    cnt[p] += 1',
         'void insert(String s) {\n    int p = 0;\n    for (int i = 0; i < s.length(); i++) {\n        int u = s.charAt(i) - ''a'';\n        if (tr[p][u] == 0) tr[p][u] = ++idx;\n        p = tr[p][u];\n    }\n    cnt[p]++;\n}',
         '[{"title":"OI Wiki - 字典树 (Trie)","tag":"外部百科","url":"https://oi-wiki.org/string/trie/"}]',
         67, 5, 4, 1
) AS `seed_nodes`
WHERE @should_seed_learning_guide = 1;

-- 兼容已安装的 51 节点默认模板。保留自定义节点和已占用的 ID。
INSERT INTO learning_node
  (id, stage_id, title, brief, difficulty, est_hours, prerequisite_ids, min_done_nodes,
   objectives, template_cpp, template_python, template_java, doc_links, pass_threshold, tag_mastery_target, sort_order, status)
SELECT 52, 5, '矩阵快速幂与 DP 加速', '用转移矩阵将线性递推加速到对数步', '提高', '6 小时', '32,39', 0,
       '将线性递推写成状态向量与转移矩阵的乘积，明确初始状态和转移次数。\n用二进制快速幂计算转移矩阵的幂，时间复杂度为 O(k³ log n)。\n避坑：零次幂应返回单位矩阵，注意向量方向、下标偏移和乘加取模。',
       '// mul 为矩阵乘法，ans 初始化为单位矩阵\nwhile (n > 0) {\n    if (n & 1) ans = mul(ans, a);\n    a = mul(a, a);\n    n >>= 1;\n}',
       '# mul 为矩阵乘法，ans 初始化为单位矩阵\nwhile n > 0:\n    if n & 1: ans = mul(ans, a)\n    a = mul(a, a)\n    n >>= 1',
       '// mul 为矩阵乘法，ans 初始化为单位矩阵\nwhile (n > 0) {\n    if ((n & 1) != 0) ans = mul(ans, a);\n    a = mul(a, a);\n    n >>= 1;\n}',
       '[{"title":"OI Wiki - 矩阵","tag":"外部百科","url":"https://oi-wiki.org/math/linear-algebra/matrix/"}]',
       67, 5, 9, 1
FROM learning_stage s
JOIN learning_node dp ON dp.id = 32 AND dp.stage_id = s.id AND dp.title = '线性 DP'
JOIN learning_node power ON power.id = 39 AND power.stage_id = 6 AND power.title = '快速幂'
LEFT JOIN learning_node existing ON existing.id = 52 OR existing.title = '矩阵快速幂与 DP 加速'
WHERE s.id = 5 AND s.code = 'dp' AND existing.id IS NULL
  AND (SELECT COUNT(*) FROM learning_node WHERE id BETWEEN 1 AND 51) = 51;

-- 为未配置的默认节点绑定公开题目，并升级完整匹配旧版题单的 #39 和 #52。
-- 后台保存过的空题单使用空字符串，保留管理员主动清空的配置。
UPDATE learning_node n
JOIN learning_stage s ON s.id = n.stage_id
JOIN (
  SELECT m.node_id, m.stage_code, m.node_title, m.threshold, m.target, m.ids AS expected_ids,
         GROUP_CONCAT(DISTINCT p.problem_id ORDER BY FIND_IN_SET(BINARY p.problem_id, BINARY m.ids)) AS ids
  FROM (
    SELECT 1 AS node_id, 'basics' AS stage_code, '标准 I/O 与数据类型' AS node_title, 70 AS threshold, 8 AS target, 'LGB2002,LGP1001,LGB2005,LGB2013,NC22165,LGP5705,LGP5706' AS ids
    UNION ALL SELECT 2, 'basics', '分支、循环与模拟', 70, 8, 'CF4A,LGP1425,LGP5707,LGP1067,ABC085C,LGP1042,LGP1563'
    UNION ALL SELECT 3, 'basics', '一维与二维数组', 70, 8, 'LGP1428,LGP1427,LGP1047,CF158A,CF263A,LGP2670,LGP2615'
    UNION ALL SELECT 4, 'basics', '排序与自定义比较', 70, 8, 'LGP1177,LGP1059,LGP1093,LGP1104,LGP1068,CF492B,LGP1012'
    UNION ALL SELECT 5, 'basics', '函数与递归思维', 70, 8, 'LGP1255,LGP1028,LGP1010,LGP1928,LGP1498,ABC247C'
    UNION ALL SELECT 6, 'basics', '二进制与位运算', 67, 10, 'LGP1100,LGP1469,CF579A,LGP5514,CF1097B,ABC128C,CF1420B,ABC147C,LGP2114'
    UNION ALL SELECT 7, 'thinking', '前缀和与差分', 70, 10, 'LGP8218,LGP2367,LGP3397,LGP2004,LGP1719,LGP3406,LGP3131,CF1363B,LGP4552,LGP2280'
    UNION ALL SELECT 8, 'thinking', '枚举与双指针', 70, 10, 'CF381A,LGP1147,LGP1638,CF279B,CF1669F,ABC130D,CF1354B,ABC172C,LGP3143,LGP2698'
    UNION ALL SELECT 9, 'thinking', '二分查找', 70, 10, 'LGP2249,CF474B,LGP1102,LGP1678,CF978C,ABC077C,CF702C,CF1538C,NC15737,LGP1918'
    UNION ALL SELECT 10, 'thinking', '离散化', 67, 10, 'LGB3694,LGP1496,CF670C,LGP1884,LGP3029,LGP1955,LGP3740'
    UNION ALL SELECT 11, 'thinking', '二分答案', 67, 12, 'LGP1873,LGP2440,LGP2678,LGP1824,LGP1182,LGP3853,LGP1024,LGP1163,LGP3743,LGP1314,LGP1083,CF1843E'
    UNION ALL SELECT 12, 'thinking', '贪心策略', 67, 12, 'LGP2240,LGP1223,LGP1803,LGP1094,LGP1208,LGP3817,LGP1106,LGP5019,LGP4995,NC200190,LGP1080,CF1201C'
    UNION ALL SELECT 13, 'thinking', '思维构造与不变量', 60, 12, 'CF779A,CF1550B,CF1520D,CF1476A,CF1634B,CF1634C,CF361B,LGP1259,CF1991C,LGP1053,CF605A'
    UNION ALL SELECT 14, 'ds', '栈与队列', 70, 10, 'LGB3614,LGB3616,LGP1739,LGP1449,LGP1981,LGP2058,ABC237D,ABC247D,ABC283D,CF5C'
    UNION ALL SELECT 15, 'ds', '单调栈与单调队列', 67, 12, 'LGP5788,LGP1886,LGP1901,LGP1714,NC50965,LGP1823,LGP4147,LGP1950,LGP2216,CF547B,CF1313C2,CF817D'
    UNION ALL SELECT 16, 'ds', '哈希表与有序集合', 70, 10, 'CF4C,LGP4305,LGP3405,LGP5250,ABC253C,LGP2234,ABC217D,LGP2286,ABC241D'
    UNION ALL SELECT 17, 'ds', '优先队列（堆）', 67, 12, 'LGP3378,LGP1090,LGP1631,LGP1168,ABC212D,LGP2949,LGP4053,ABC137D,CF1526C2,LGP2168,CF865D'
    UNION ALL SELECT 18, 'ds', '并查集 (DSU)', 67, 12, 'LGP3367,LGP1111,ABC177D,LGP2814,CF25D,LGP1197,ABC120D,CF722C,CF1213G,LGP1892,LGP2024,LGP1196'
    UNION ALL SELECT 19, 'ds', '倍增与 ST 表', 65, 12, 'LGP3865,LGP2880,LGP1890,ABC167D,LGP1613,CF359D,CF475D,LGP4155,CF689D,LGP3295'
    UNION ALL SELECT 20, 'ds', '树状数组 (BIT)', 65, 12, 'LGP3374,LGP3368,ABC185F,LGP1908,LGP1966,CF61E,LGP1972,LGP4113,LGP3605,CF459D,CF1354D,LGP4514'
    UNION ALL SELECT 21, 'ds', '线段树与懒标记', 60, 15, 'LGP3372,ABC157E,CF52C,LGP3373,LGP1253,LGP1438,LGP4513,LGP2572,LGP4588,CF242E,ABC322F,LGP5490,LGP1502,CF438D'
    UNION ALL SELECT 22, 'ds', '分块与根号思想', 60, 15, 'LGP2801,LGP4145,LGP2709,LGP1494,LGP3203,CF220B,CF86D,LGP3396,ABC242G,ABC293G,LGP4168'
    UNION ALL SELECT 23, 'graph', '图的存储与遍历', 70, 10, 'LGB3643,LGP5318,LGP1451,LGP3916,ABC213D,LGP1330,CF580C,CF1176E'
    UNION ALL SELECT 24, 'graph', '广度优先搜索 (BFS)', 67, 12, 'LGP1443,LGP1135,LGP1162,LGP1332,LGP4554,ABC151D,ABC176D,CF1037D,ABC213E'
    UNION ALL SELECT 25, 'graph', '拓扑排序', 67, 10, 'LGB3644,LGP1113,LGP4017,ABC216D,ABC223D,LGP1983,LGP1038,CF510C,LGP3243'
    UNION ALL SELECT 26, 'graph', '单源最短路 (Dijkstra)', 65, 12, 'LGP3371,LGP4779,CF20C,LGP1629,LGP1144,LGP4568,NC202496,ABC252E,CF1473E'
    UNION ALL SELECT 27, 'graph', '负权与全源最短路', 65, 12, 'LGP3385,LGP1119,LGP2419,LGP5960,LGP1993,LGP6175,ABC243E,ABC286E,CF25C,CF295B'
    UNION ALL SELECT 28, 'graph', '最小生成树 (MST)', 65, 12, 'LGP3366,LGP2872,LGP1194,LGP1550,LGP1396,ABC218E,NC50366,CF472D,LGP4180,CF609E'
    UNION ALL SELECT 29, 'graph', '树上基础与 LCA', 60, 15, 'LGP3379,LGP1395,LGP1099,LGP4408,ABC209D,LGP3398,LGP3128,LGP3258,CF1328E,CF191C'
    UNION ALL SELECT 30, 'dp', 'DFS 回溯与剪枝', 67, 12, 'LGP1706,LGP1157,LGP1036,LGP1219,LGP1025,ABC165C,ABC233C,LGP1784,NC50243,LGP1731'
    UNION ALL SELECT 31, 'dp', '记忆化搜索', 67, 10, 'LGP1464,ABC275D,LGP1434,LGP2196,AT_DP_G,LGP1435,LGP5635'
    UNION ALL SELECT 32, 'dp', '线性 DP', 65, 15, 'LGP1216,AT_DP_A,LGP1115,LGP1091,LGP1020,LGP1439,AT_DP_F,LGP2758,AT_DP_C,CF698A,CF1195C,LGP1541,CF455A,CF474D'
    UNION ALL SELECT 33, 'dp', '背包 DP 专题', 65, 15, 'LGP1048,LGP1049,LGP1616,LGP1776,LGP1757,LGP1855,LGP1833,LGP1064,CF106C,AT_DP_E,LGP4141,CF366C,CF864E'
    UNION ALL SELECT 34, 'dp', '区间 DP', 60, 15, 'LGP1775,LGP1880,LGP1063,LGP3146,AT_DP_L,LGP4170,LGP3205,LGP2470,CF607B,CF1132F,CF1312E'
    UNION ALL SELECT 35, 'dp', '树形 DP', 60, 15, 'LGP1122,LGP1352,LGP2016,AT_DP_P,LGP2015,LGP2014,LGP3478,LGP2986,NC22598,CF1324F,CF1092F,CF1187E'
    UNION ALL SELECT 36, 'dp', '状态压缩 DP', 60, 15, 'LGP1433,LGP1171,LGP1879,LGP1896,LGP2704,LGP3052,AT_DP_O,CF580D,LGP2831,CF165E,AT_DP_U,CF1215E'
    UNION ALL SELECT 37, 'dp', '折半搜索与启发式搜索', 60, 12, 'LGP4799,LGP1379,LGP2962,CF888E,LGP3067,LGP2324,LGP2534,CF1006F,CF525E,LGP5507'
    UNION ALL SELECT 38, 'math', '取模运算与同余基础', 70, 10, 'LGP1055,LGP1017,ABC200C,ABC105D,LGP1043,ABC164D,LGP1982'
    UNION ALL SELECT 39, 'math', '快速幂', 67, 10, 'LGP1226,NC50908,LGP1965,LGP1045,CF185A,CF630I,ABC228E,ABC293E'
    UNION ALL SELECT 40, 'math', '最大公约数与素数判定', 70, 10, 'LGP1029,LGP1075,NC14399,LGP1217,LGP1372,ABC169D,ABC125C,LGP1069,CF1349A'
    UNION ALL SELECT 41, 'math', '素数筛法（埃氏 / 欧拉筛）', 67, 10, 'LGP3383,CF776B,LGP1865,LGP1835,ABC177E,LGP1621,CF154B,CF1366D,LGP2158'
    UNION ALL SELECT 42, 'math', '乘法逆元', 67, 10, 'LGP3811,LGP2613,LGP5431,LGP1593,CF300C'
    UNION ALL SELECT 43, 'math', '计数原理与排列组合基础', 70, 10, 'LGP5732,LGP1866,LGP3913,LGP2822,LGP3197,LGP2789,CF1475E,CF1288C,ABC132D'
    UNION ALL SELECT 44, 'math', '组合数学与组合数', 65, 12, 'LGP1044,LGP1313,LGP5520,LGP3807,LGP2532,ABC145D,ABC156D,CF1312D,LGP1641,LGP4720'
    UNION ALL SELECT 45, 'math', '容斥原理', 60, 12, 'NC24517,LGP1595,ABC178C,LGP4071,LGP5505,LGP1450,LGP2567,ABC172E,CF1228E,CF1342E'
    UNION ALL SELECT 46, 'math', '扩展欧几里得与同余方程', 60, 12, 'LGP1082,LGP5656,LGP1516,LGP1495,LGP3868,LGP2421,ABC193E,LGP4777'
    UNION ALL SELECT 47, 'math', '博弈论基础 (Nim / SG)', 60, 12, 'LGP2197,LGP1288,LGP2252,LGP1290,CF1382B,CF1194D,CF1396B,LGP2148,ABC368F,CF1312F'
    UNION ALL SELECT 48, 'string', '字符串基础与常用操作', 70, 8, 'LGP5733,LGP5015,CF71A,CF118A,LGP1125,LGP1308,LGP5734,LGP1598'
    UNION ALL SELECT 49, 'string', '字符串哈希', 67, 10, 'LGP3370,LGP10468,CF271D,CF514C,LGP10469,LGP3501,ABC284F,LGP4503,ABC331F,LGP3538'
    UNION ALL SELECT 50, 'string', '前缀函数与 KMP', 65, 12, 'LGP3375,NC50314,LGP4391,LGP3435,CF126B,CF432D,CF471D,LGP4824,CF1200E,LGP2375,LGP5829,LGP3193'
    UNION ALL SELECT 51, 'string', '字典树 (Trie)', 65, 12, 'LGP8306,LGP2580,LGP10470,LGP3879,NC50343,LGP10471,LGP2922,CF706D,ABC287E,ABC353E,LGP4551,LGP4735'
    UNION ALL SELECT 52, 'dp', '矩阵快速幂与 DP 加速', 60, 12, 'LGP3390,LGP1962,LGP1939,LGP1349,LGP2044,LGP3758,LGP4159,LGP2886,CF1117D'
  ) m
  JOIN problem p ON FIND_IN_SET(BINARY p.problem_id, BINARY m.ids) > 0
  WHERE p.auth = 1 AND (p.is_group = 0 OR p.is_group IS NULL)
  GROUP BY m.node_id, m.stage_code, m.node_title, m.threshold, m.target, m.ids
) b ON b.node_id = n.id AND BINARY b.node_title = BINARY n.title AND BINARY b.stage_code = BINARY s.code
SET n.problem_ids = b.ids, n.pass_threshold = b.threshold, n.tag_mastery_target = b.target
WHERE n.training_id IS NULL AND n.tag_ids IS NULL AND n.status = 1 AND s.status = 1
  AND (
    (n.problem_ids IS NULL AND n.pass_threshold = 67 AND n.tag_mastery_target = 5)
    OR (
      -- 旧版已绑定的节点必须等新题全部公开后再整体切换，避免缩短已有题单。
      BINARY b.ids = BINARY b.expected_ids
      AND n.pass_threshold = b.threshold AND n.tag_mastery_target = b.target
      AND (
        (n.id = 39 AND BINARY n.problem_ids = 'LGP1226,NC50908,CCF-1104,LGP1045,CF630I,AC-ABC228_E,ABC293E')
        OR (n.id = 52 AND BINARY n.problem_ids = 'LGP3390,LGP1962,LGP1939,LGP2886,CF1117D')
      )
    )
  );
