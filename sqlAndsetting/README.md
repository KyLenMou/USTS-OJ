> 这是 HOJ 数据库的创建文件、数据库数据文件、服务配置文件

## Multi-Pass 通信题增量升级说明

1. 已有线上库升级时，**请勿重跑历史全量脚本 `hoj-update.sql`**，只需对 `hoj` 库依次执行以下两个条件幂等脚本（重复执行安全，且不使用存储过程，兼容 `log_bin=ON`、`log_bin_trust_function_creators=OFF`）：
   - [hoj-multi-pass.sql](hoj-multi-pass.sql)（新增 `problem.max_passes` 并更新 `judge_mode` 注释）
   - [hoj-multi-pass-interactive.sql](hoj-multi-pass-interactive.sql)（新增 `problem.is_multi_pass_interactive`）
2. 无需修改 `language` 表：`MULTIPASS-C++` 定义在 `JudgeServer` 的 `language.yml` 中，仅用于编译裁判程序。
3. 如果旧版已经评测过 Multi-Pass 题目（`problem.judge_mode='multi-pass'` 存在历史提交），升级时先停止评测与对外查询并备份数据库，再执行一次 [历史裁判反馈清理脚本](hoj-multi-pass-feedback-cleanup.sql)，最后启动新版服务；若无历史 Multi-Pass 记录，**跳过此脚本**。
