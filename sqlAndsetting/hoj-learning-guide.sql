-- =====================================================================
-- USTS-OJ 学习引导路线图（learning_stage / learning_node）增量升级脚本（幂等）
-- 适用环境：MySQL 5.7 / 8.0（无存储过程，兼容 log_bin=ON 且 log_bin_trust_function_creators=OFF）
-- =====================================================================

CREATE TABLE IF NOT EXISTS `learning_stage` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `code` varchar(32) NOT NULL COMMENT '阶段编号，例如 Stage 1',
  `title` varchar(100) NOT NULL COMMENT '阶段标题',
  `subtitle` varchar(255) DEFAULT NULL COMMENT '阶段简介',
  `target_level` varchar(32) NOT NULL DEFAULT 'starter' COMMENT '目标方向: starter/algo/contest',
  `sort_order` int(11) NOT NULL DEFAULT '0' COMMENT '排序，升序',
  `status` tinyint(1) NOT NULL DEFAULT '1' COMMENT '是否启用',
  `gmt_create` datetime DEFAULT CURRENT_TIMESTAMP,
  `gmt_modified` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_learning_stage_sort` (`sort_order`, `id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='OJ学习引导阶段表';

CREATE TABLE IF NOT EXISTS `learning_node` (
  `id` bigint(20) unsigned NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `stage_id` bigint(20) unsigned NOT NULL COMMENT '所属阶段ID',
  `title` varchar(100) NOT NULL COMMENT '节点标题',
  `brief` varchar(255) DEFAULT NULL COMMENT '卡片一句话简介',
  `difficulty` varchar(32) DEFAULT '入门' COMMENT '难度展示文本',
  `est_hours` varchar(32) DEFAULT NULL COMMENT '建议学习耗时',
  `training_id` bigint(20) unsigned DEFAULT NULL COMMENT '绑定的公开训练题单ID',
  `problem_ids` varchar(1000) DEFAULT NULL COMMENT '逗号分隔的题目展示ID列表',
  `tag_ids` varchar(255) DEFAULT NULL COMMENT '逗号分隔的算法标签ID列表，用于全站过题折算与薄弱点提醒',
  `prerequisite_ids` varchar(255) DEFAULT NULL COMMENT '逗号分隔的前置节点ID列表',
  `objectives` text COMMENT '学习要点，按行分隔',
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

-- 仅当阶段表与节点表均为空（首次初始化）时写入默认路线图数据，重复执行安全且不覆盖后台已有配置
SET @should_seed_learning_guide := IF(
  (SELECT COUNT(1) FROM `learning_stage`) = 0 AND (SELECT COUNT(1) FROM `learning_node`) = 0,
  1,
  0
);

INSERT IGNORE INTO `learning_stage` (`id`, `code`, `title`, `subtitle`, `target_level`, `sort_order`, `status`)
SELECT * FROM (
  SELECT 1 AS `id`, 'Stage 1' AS `code`, '语法与 OJ 入门' AS `title`, '熟悉标准输入输出、循环数组与在线评测提交流程。' AS `subtitle`, 'starter' AS `target_level`, 1 AS `sort_order`, 1 AS `status`
  UNION ALL SELECT 2, 'Stage 2', '基础算法与结构', '建立复杂度意识，掌握前缀和、二分、贪心与常用 STL。', 'algo', 2, 1
  UNION ALL SELECT 3, 'Stage 3', '搜索 · DP · 图论', '数据结构与算法课程及蓝桥杯/天梯赛核心专题。', 'algo', 3, 1
  UNION ALL SELECT 4, 'Stage 4', '竞赛高阶冲刺', '面向 CCPC / ICPC / 蓝桥国赛，攻克高级数据结构与实战补题。', 'contest', 4, 1
) AS `seed_stages`
WHERE @should_seed_learning_guide = 1;

INSERT IGNORE INTO `learning_node` (
  `id`, `stage_id`, `title`, `brief`, `difficulty`, `est_hours`, `prerequisite_ids`,
  `objectives`, `template_cpp`, `template_python`, `template_java`, `doc_links`,
  `pass_threshold`, `tag_mastery_target`, `sort_order`, `status`
)
SELECT * FROM (
  SELECT 1 AS `id`, 1 AS `stage_id`, 'OJ 提交流程与基础 I/O' AS `title`,
         '掌握标准输入输出、long long 范围与多组读入' AS `brief`, '入门' AS `difficulty`, '2 小时' AS `est_hours`,
         CAST(NULL AS CHAR(255)) AS `prerequisite_ids`,
         '严格按题目格式输出，不输出多余提示语\n区分 int 与 long long 适用范围，防止溢出\n掌握单组、T 组与 EOF 三种常见输入模板' AS `objectives`,
         '#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    cin >> a >> b;\n    cout << a << '' '' << b << ''\\n'';\n    return 0;\n}' AS `template_cpp`,
         'import sys\nfor line in sys.stdin:\n    if not line.strip(): continue\n    a, b = map(int, line.split())\n    print(a + b)' AS `template_python`,
         'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        while (sc.hasNextLong()) System.out.println(sc.nextLong() + sc.nextLong());\n    }\n}' AS `template_java`,
         '[{"title":"OI Wiki - 复杂度与基础语法","tag":"外部百科","url":"https://oi-wiki.org/lang/"}]' AS `doc_links`,
         75 AS `pass_threshold`, 5 AS `tag_mastery_target`, 1 AS `sort_order`, 1 AS `status`
  UNION ALL
  SELECT 2, 1, '分支、循环与数组字符串', '巩固嵌套循环、字符串处理与结构体排序', '入门', '4 小时', '1',
         '大数组开在全局区，避免栈溢出与下标越界\n熟练使用 string / getline 处理含空格文本\n使用 sort 自定义比较函数对结构体排序',
         '#include <bits/stdc++.h>\nusing namespace std;\n\nint main() {\n    string s;\n    getline(cin, s);\n    int cnt = 0;\n    for (char c : s) if (isalpha(c)) cnt++;\n    cout << cnt << ''\\n'';\n    return 0;\n}',
         's = input()\nprint(sum(1 for c in s if c.isalpha()))',
         'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        String s = sc.nextLine();\n        int cnt = 0;\n        for (char c : s.toCharArray()) if (Character.isLetter(c)) cnt++;\n        System.out.println(cnt);\n    }\n}',
         '[{"title":"OI Wiki - C++ 标准库简介","tag":"外部百科","url":"https://oi-wiki.org/lang/csl/"}]',
         75, 5, 2, 1
  UNION ALL
  SELECT 3, 2, '前缀和、差分与双指针', '将 O(n^2) 区间统计优化为 O(n)，摆脱 TLE', '基础', '5 小时', '2',
         '熟练编写 1-indexed 一维/二维前缀和\n利用差分数组 O(1) 处理多次区间增减\n用双指针/滑动窗口维护单调区间',
         'vector<long long> pre(n + 1, 0);\nfor (int i = 1; i <= n; i++) pre[i] = pre[i - 1] + a[i];\n// 查询 [l, r]: pre[r] - pre[l - 1]',
         'pre = [0] * (n + 1)\nfor i in range(1, n + 1):\n    pre[i] = pre[i - 1] + a[i - 1]',
         'long[] pre = new long[n + 1];\nfor (int i = 1; i <= n; i++) pre[i] = pre[i - 1] + a[i];',
         '[{"title":"OI Wiki - 前缀和 & 差分","tag":"外部百科","url":"https://oi-wiki.org/basic/prefix-sum/"}]',
         75, 5, 1, 1
  UNION ALL
  SELECT 4, 2, '二分查找与二分答案', '掌握防死循环模板，把最值问题转为单调判定', '进阶', '6 小时', '3',
         '掌握统一边界模板，避免二分死循环\n构造单调判定函数 check(mid) 解决最值问题\n了解实数二分精度控制',
         'long long l = 0, r = 1e9;\nwhile (l < r) {\n    long long mid = l + (r - l) / 2;\n    if (check(mid)) r = mid;\n    else l = mid + 1;\n}',
         'l, r = 0, 10**9\nwhile l < r:\n    mid = (l + r) // 2\n    if check(mid): r = mid\n    else: l = mid + 1',
         'long l = 0, r = 1_000_000_000L;\nwhile (l < r) {\n    long mid = l + (r - l) / 2;\n    if (check(mid)) r = mid; else l = mid + 1;\n}',
         '[{"title":"OI Wiki - 二分","tag":"外部百科","url":"https://oi-wiki.org/basic/binary/"}]',
         75, 5, 2, 1
  UNION ALL
  SELECT 5, 2, '贪心策略与 STL 线性结构', '熟练使用栈、队列、优先队列与单调队列', '进阶', '6 小时', '2',
         '掌握 priority_queue 小根堆写法\n用单调栈 / 单调队列线性维护极值\n学会验证常见区间与合并类贪心',
         'priority_queue<long long, vector<long long>, greater<long long>> pq;',
         'import heapq\npq = []\nheapq.heappush(pq, x)',
         'PriorityQueue<Long> pq = new PriorityQueue<>();',
         '[{"title":"OI Wiki - 贪心","tag":"外部百科","url":"https://oi-wiki.org/basic/greedy/"}]',
         75, 5, 3, 1
  UNION ALL
  SELECT 6, 3, 'DFS、BFS 与剪枝技巧', '无权图最短路、状态回溯与记忆化搜索', '提高', '8 小时', '5',
         '掌握网格 BFS 与多源 BFS 框架\n熟练回溯状态恢复与可行性剪枝\n借助记忆化搜索过渡到动态规划',
         'queue<pair<int,int>> q;\nq.push({sx, sy}); dist[sx][sy] = 0;',
         'from collections import deque\nq = deque([(sx, sy)])',
         'Deque<int[]> q = new ArrayDeque<>();',
         '[{"title":"OI Wiki - 搜索概述","tag":"外部百科","url":"https://oi-wiki.org/search/"}]',
         75, 5, 1, 1
  UNION ALL
  SELECT 7, 3, '动态规划：背包与线性 DP', '状态定义、滚动数组优化与经典区间 DP', '提高', '10 小时', '6',
         '明确状态定义、转移方程与遍历顺序\n区分 0-1 背包倒序枚举与完全背包正序枚举\n掌握 LIS、LCS 与区间 DP',
         'for (int i = 1; i <= n; i++)\n    for (int j = W; j >= w[i]; j--)\n        dp[j] = max(dp[j], dp[j - w[i]] + v[i]);',
         'for w_i, v_i in items:\n    for j in range(W, w_i - 1, -1):\n        dp[j] = max(dp[j], dp[j - w_i] + v_i)',
         'for (int i = 1; i <= n; i++)\n    for (int j = W; j >= w[i]; j--)\n        dp[j] = Math.max(dp[j], dp[j - w[i]] + v[i]);',
         '[{"title":"OI Wiki - 动态规划基础","tag":"外部百科","url":"https://oi-wiki.org/dp/"}]',
         75, 5, 2, 1
  UNION ALL
  SELECT 8, 3, '并查集、最短路与生成树', '邻接表建图、堆优化 Dijkstra 与 Kruskal', '提高', '10 小时', '6',
         '熟练用 vector 建带权邻接表\n掌握堆优化 Dijkstra 及过时节点判重\n并查集路径压缩 + Kruskal 解决连通问题',
         'priority_queue<pair<long long,int>, vector<pair<long long,int>>, greater<>> pq;\ndist[s] = 0; pq.push({0, s});',
         'import heapq\ndist[s] = 0; pq = [(0, s)]',
         'PriorityQueue<long[]> pq = new PriorityQueue<>(Comparator.comparingLong(a -> a[0]));',
         '[{"title":"OI Wiki - 最短路","tag":"外部百科","url":"https://oi-wiki.org/graph/shortest-path/"}]',
         75, 5, 3, 1
  UNION ALL
  SELECT 9, 4, '树状数组与线段树', '单点/区间修改查询、懒标记与逆序对统计', '困难', '12 小时', '3,8',
         '利用 lowbit 写出 10 行树状数组\n掌握线段树 pushup / pushdown 标准化写法\n离散化配合树状数组求逆序对',
         'void add(int x, long long v) { for (; x <= n; x += x & -x) bit[x] += v; }\nlong long sum(int x) { long long r = 0; for (; x; x -= x & -x) r += bit[x]; return r; }',
         'def add(x, v):\n    while x <= n: bit[x] += v; x += x & -x',
         'void add(int x, long v) { for (; x <= n; x += x & -x) bit[x] += v; }',
         '[{"title":"OI Wiki - 线段树","tag":"外部百科","url":"https://oi-wiki.org/ds/seg/"}]',
         75, 5, 1, 1
  UNION ALL
  SELECT 10, 4, '树上倍增 LCA 与模拟赛复盘', '树上最近公共祖先与赛后 48 小时补题闭环', '挑战', '持续实战', '7,8',
         '掌握倍增 LCA 核心跳步与树上差分\n熟悉 ACM 封榜罚时策略与 OI 部分分技巧\n养成赛后 48 小时内补掉 1~2 题的习惯',
         'for (int k = 19; k >= 0; k--)\n    if (fa[u][k] != fa[v][k]) u = fa[u][k], v = fa[v][k];\nreturn fa[u][0];',
         '# 大规模递归树题注意 sys.setrecursionlimit(200000)',
         '// 大规模树遍历建议使用非递归 DFS',
         '[{"title":"OI Wiki - 最近公共祖先","tag":"外部百科","url":"https://oi-wiki.org/graph/lca/"}]',
         75, 5, 2, 1
) AS `seed_nodes`
WHERE @should_seed_learning_guide = 1;

-- =====================================================================
-- 回滚 SQL（如需回滚，请取消以下语句注释后执行）
-- =====================================================================
-- DROP TABLE IF EXISTS `learning_node`;
-- DROP TABLE IF EXISTS `learning_stage`;
