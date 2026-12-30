> 这是 HOJ 数据库的创建文件、数据库数据文件、服务配置文件

## Multi-Pass 通信题增量升级说明

1. 已有线上库升级时，**请勿重跑历史全量脚本 `hoj-update.sql`**，只需对 `hoj` 库依次执行以下两个条件幂等脚本（重复执行安全，且不使用存储过程，兼容 `log_bin=ON`、`log_bin_trust_function_creators=OFF`）：
   - [hoj-multi-pass.sql](hoj-multi-pass.sql)（新增 `problem.max_passes` 并更新 `judge_mode` 注释）
   - [hoj-multi-pass-interactive.sql](hoj-multi-pass-interactive.sql)（新增 `problem.is_multi_pass_interactive`）
2. 无需修改 `language` 表：`MULTIPASS-C++` 定义在 `JudgeServer` 的 `language.yml` 中，仅用于编译裁判程序。
3. 如果旧版已经评测过 Multi-Pass 题目（`problem.judge_mode='multi-pass'` 存在历史提交），升级时先停止评测与对外查询并备份数据库，再执行一次 [历史裁判反馈清理脚本](hoj-multi-pass-feedback-cleanup.sql)，最后启动新版服务；若无历史 Multi-Pass 记录，**跳过此脚本**。

## 学习引导 / 算法技能树

**已有 HOJ 库**先备份，再对已有 `problem` 表的 `hoj` 库执行 [hoj-learning-guide.sql](hoj-learning-guide.sql)，随后更新后端和前端。不要重跑 `hoj.sql` 或 `hoj-update.sql`。不需要更新 JudgeServer。

**全新部署**先导入 [hoj.sql](hoj.sql)，完成题库导入后再运行 [hoj-learning-guide.sql](hoj-learning-guide.sql)。脚本只关联站内已公开的非团队题目，不下载题面或评测数据。建议先完整导入再绑定，缺题时只绑定已有题目，已绑定节点后续由管理员在「训练管理 → 学习管理」补题。

- 两表均为空时初始化 7 专题 52 节点。原 51 节点默认模板会补充「矩阵快速幂与 DP 加速」，前置为 #32 和 #39。已占用的 #52 不会被替换。更早的自定义模板请保留并在后台维护。
- 绑定要求节点编号、标题、阶段编号均匹配，启用且仍使用初始阈值，题单、题号和标签均为 NULL。已有绑定和后台主动清空的题号都将保留。通关阈值及标签目标按题单配置，标签折算需要管理员另行关联站内标签。
- 506 道候选题中已核对 501 道公开题。AT_dp 系列采用站内大写题号，转圈游戏对应 `CCF-1104`，ABC228E 对应 `AC-ABC228_E`。#39 缺 `CF185A`，#52 缺 `LGP1349`、`LGP2044`、`LGP3758`、`LGP4159`，暂未绑定。
- 若旧库有重复阶段编号，脚本会跳过唯一索引。清理重复项后重跑，检查 `SHOW INDEX FROM learning_stage;` 中是否存在 `uk_learning_stage_code`。

上线前核对题目数量和顺序。完整匹配时应有 52 行，首个节点有 7 道题。若某行可用题数为 0 且没有有效标签目标，先在后台补题，以免阻塞后续节点。

```sql
SELECT n.id, n.title, COUNT(DISTINCT p.id) AS available,
       GROUP_CONCAT(DISTINCT p.problem_id ORDER BY FIND_IN_SET(BINARY p.problem_id, BINARY n.problem_ids)) AS problem_ids
FROM learning_node n
LEFT JOIN problem p ON FIND_IN_SET(BINARY p.problem_id, BINARY n.problem_ids) > 0
                   AND p.auth = 1 AND (p.is_group = 0 OR p.is_group IS NULL)
WHERE n.status = 1 AND n.training_id IS NULL
GROUP BY n.id, n.title, n.problem_ids
ORDER BY n.id;
```
