-- 升级前停止评测与对外查询。备份数据库后，在启动新版服务前执行一次。
-- 旧记录没有保存当时的判题模式，按旧评测机写入的 "[Pass N]" 格式匹配。
-- 新版选手反馈使用相同格式，升级完成后勿再次执行。
START TRANSACTION;

SET @multi_pass_feedback = CONCAT('^', CHAR(92 USING utf8mb4), '[Pass [0-9]+', CHAR(92 USING utf8mb4), '] ');
SET @multi_pass_error = CONCAT(@multi_pass_feedback,
    '(Validator abnormal status:|Validator created nextpass[.]in with unexpected exit code:|Unexpected validator exit code:)');

-- AC / WA 的正文可能完全由裁判诊断组成，通用 WA 提示可以保留。
UPDATE `judge_case`
SET `user_output` = NULL
WHERE `status` IN (0, -1)
  AND `user_output` REGEXP @multi_pass_feedback
  AND `user_output` NOT REGEXP CONCAT(@multi_pass_feedback, 'Wrong Answer$');

-- 旧 SE 的首行为固定状态描述，裁判 stderr 从下一行开始。
UPDATE `judge_case`
SET `user_output` = SUBSTRING_INDEX(`user_output`, CHAR(10), 1)
WHERE `status` = 4
  AND `user_output` REGEXP @multi_pass_error
  AND LOCATE(CHAR(10), `user_output`) > 0;

UPDATE `judge`
SET `error_message` = SUBSTRING_INDEX(`error_message`, CHAR(10), 1)
WHERE `status` = 4
  AND `error_message` REGEXP @multi_pass_error
  AND LOCATE(CHAR(10), `error_message`) > 0;

COMMIT;
