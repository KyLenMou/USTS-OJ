> 这是 HOJ 数据库的创建文件、数据库数据文件、服务配置文件

## Multi-Pass 通信题增量升级说明

1. 已有线上库升级时，**请勿重跑历史全量脚本 `hoj-update.sql`**，只需对 `hoj` 库依次执行以下两个条件幂等脚本（重复执行安全，且不使用存储过程，兼容 `log_bin=ON`、`log_bin_trust_function_creators=OFF`）：
   - [hoj-multi-pass.sql](hoj-multi-pass.sql)（新增 `problem.max_passes` 并更新 `judge_mode` 注释）
   - [hoj-multi-pass-interactive.sql](hoj-multi-pass-interactive.sql)（新增 `problem.is_multi_pass_interactive`）
2. 无需修改 `language` 表：`MULTIPASS-C++` 定义在 `JudgeServer` 的 `language.yml` 中，仅用于编译裁判程序。
3. 如果旧版已经评测过 Multi-Pass 题目（`problem.judge_mode='multi-pass'` 存在历史提交），升级时先停止评测与对外查询并备份数据库，再执行一次 [历史裁判反馈清理脚本](hoj-multi-pass-feedback-cleanup.sql)，最后启动新版服务；若无历史 Multi-Pass 记录，**跳过此脚本**。

## 学习引导 / 算法技能树（Learning Guide）增量升级说明

1. 已有线上库升级学习页面与后台学习管理功能时，**同样无需重跑 `hoj-update.sql`**，直接对 `hoj` 库执行一次独立条件幂等脚本（无存储过程，重复执行安全，不会覆盖后台已有配置）：
   - [hoj-learning-guide.sql](hoj-learning-guide.sql)（创建 `learning_stage` / `learning_node` 表，并在两表均为空时初始化默认 6 分支 25 节点算法技能树数据）
2. 若线上库已导入早期 4 阶段 10 节点默认模板且尚未在后台自定义配置，如需切换为 25 节点技能树，可先备份数据库，再清空 `learning_node` / `learning_stage` 后重新执行 `hoj-learning-guide.sql`。
3. 全新部署直接导入 [hoj.sql](hoj.sql) 即可，已包含上述表结构与 25 节点初始数据。

## 比赛虚拟参赛（Contest VP）增量升级说明

1. 已有线上库升级比赛虚拟参赛（VP）功能时，**同样无需重跑 `hoj-update.sql`**，直接对 `hoj` 库执行一次独立条件幂等脚本（无存储过程，重复执行安全）：
   - [hoj-contest-vp.sql](hoj-contest-vp.sql)（创建 `contest_vp` 场次表，条件新增 `contest.allow_vp` 默认开启开关与 `contest_record.vp_id` 榜单隔离字段及联合索引）
2. 全新部署直接导入 [hoj.sql](hoj.sql) 即可，已包含上述表结构与字段。
