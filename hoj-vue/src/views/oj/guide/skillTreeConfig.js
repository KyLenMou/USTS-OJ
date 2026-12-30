// RimWorld-inspired Horizontal Swimlane DAG Layout Engine for USTS-OJ Skill Tree

const TRACK_LABEL_W = 136;
const CANVAS_PAD_X = 22;
const CANVAS_PAD_TOP = 54;
const CANVAS_PAD_BOTTOM = 26;

const NODE_W = 192;
const NODE_H = 56;
const COL_GAP = 60;
const COL_STEP = NODE_W + COL_GAP;
const ROW_GAP = 10;
const ROW_STEP = NODE_H + ROW_GAP;
const TRACK_PAD_Y = 10;
const TRACK_GAP = 10;
const FRONTIER_W = 192;
const FRONTIER_H = 56;

export const TRACK_THEMES = {
  basics:   { accent: '#19be6b', softBg: '#f4fcf7', softBorder: '#d7f3e3', badgeBg: '#eaf9f0' },
  root:     { accent: '#19be6b', softBg: '#f4fcf7', softBorder: '#d7f3e3', badgeBg: '#eaf9f0' },
  thinking: { accent: '#409eff', softBg: '#f4f9ff', softBorder: '#d9ecff', badgeBg: '#ecf5ff' },
  ds:       { accent: '#5c6bc0', softBg: '#f5f6fd', softBorder: '#dcdfF7', badgeBg: '#eef0fc' },
  graph:    { accent: '#00a896', softBg: '#f2fbfa', softBorder: '#cdeee9', badgeBg: '#e6f7f5' },
  search:   { accent: '#e06c75', softBg: '#fef6f6', softBorder: '#f8dbde', badgeBg: '#fdeeee' },
  dp:       { accent: '#8e63ce', softBg: '#f8f5fd', softBorder: '#e5d9f7', badgeBg: '#f1eafb' },
  math:     { accent: '#e6a23c', softBg: '#fffbf3', softBorder: '#f8e6c8', badgeBg: '#fdf6ec' },
  string:   { accent: '#2b9cd8', softBg: '#f3fafe', softBorder: '#d3ebf8', badgeBg: '#e8f5fc' },
};

const FALLBACK_THEMES = [
  { accent: '#409eff', softBg: '#f4f9ff', softBorder: '#d9ecff', badgeBg: '#ecf5ff' },
  { accent: '#19be6b', softBg: '#f4fcf7', softBorder: '#d7f3e3', badgeBg: '#eaf9f0' },
  { accent: '#e6a23c', softBg: '#fffbf3', softBorder: '#f8e6c8', badgeBg: '#fdf6ec' },
  { accent: '#8e63ce', softBg: '#f8f5fd', softBorder: '#e5d9f7', badgeBg: '#f1eafb' },
];

export const TIER_META = [
  { zh: 'T0 · 起步入门', en: 'T0 · Kickoff' },
  { zh: 'T1 · 语法核心', en: 'T1 · Syntax Core' },
  { zh: 'T2 · 基础构件', en: 'T2 · Foundations' },
  { zh: 'T3 · 常用工具', en: 'T3 · Core Tools' },
  { zh: 'T4 · 核心算法', en: 'T4 · Key Algos' },
  { zh: 'T5 · 提高专题', en: 'T5 · Intermediate' },
  { zh: 'T6 · 竞赛进阶', en: 'T6 · Advanced' },
];

export const BRANCH_FRONTIERS = {
  thinking: {
    zh: {
      primaryLabel: 'CDQ 分治 · 整体二分',
      secondaryLabel: '随机化 · 模拟退火 · 启发式合并 …',
      shortTopics: 'CDQ 分治 · 整体二分 · 随机化 …',
      title: '算法思维 · 进阶延伸',
      lead: '掌握分治、构造、根号分治与莫队后，可继续向离线多维分治、整体二分、随机化与均摊技巧深入。',
      directions: [
        { name: 'CDQ 分治与整体二分', desc: '将离线三维偏序与多询问二分压进 O(n log² n)' },
        { name: '线段树分治与带修/回滚莫队', desc: '把带删除或时间轴区间操作转化为可撤销的离线分治' },
        { name: '随机化、哈希与模拟退火', desc: '在确定性算法棘手时以高概率逼近最优解' },
      ],
      problemTag: '分治 / 构造',
    },
    en: {
      primaryLabel: 'CDQ · Parallel B-Search',
      secondaryLabel: 'Randomization · Rollback Mo’s …',
      shortTopics: 'CDQ · Parallel B-Search …',
      title: 'Algorithmic Thinking · Beyond',
      lead: 'Advance into offline CDQ divide-and-conquer, parallel binary search, segment-tree D&C, and randomized methods.',
      directions: [
        { name: 'CDQ Divide & Conquer / Parallel Binary Search', desc: 'Solve offline multi-dimensional partial orders in O(n log² n)' },
        { name: 'Segment Tree D&C & Rollback / Modifiable Mo’s', desc: 'Handle time-interval updates and non-deletable offline queries' },
        { name: 'Randomization & Simulated Annealing', desc: 'Tackle tricky problems with high-probability approaches' },
      ],
      problemTag: 'Divide & Conquer / Constructive',
    },
  },
  ds: {
    zh: {
      primaryLabel: '平衡树 · 主席树',
      secondaryLabel: '树链剖分 · 李超树 · 树套树 …',
      shortTopics: '平衡树 · 主席树 · 树链剖分 …',
      title: '数据结构 · 进阶延伸',
      lead: '掌握线段树、扫描线与序列分块后，即可平滑过渡到可持久化结构、树上数据结构与平衡树等进阶专题。',
      directions: [
        { name: '可持久化线段树（主席树）', desc: '保留历史版本，解决静态区间第 k 小与时间轴查询' },
        { name: '树链剖分与树套树', desc: '把树上路径修改转化为连续区间，与线段树无缝衔接' },
        { name: '平衡树（FHQ-Treap / Splay）', desc: '支持动态插入、删除、区间翻转与名次维护' },
        { name: '李超线段树 / 线段树合并 / LCT', desc: '面向动态树与凸包维护的进阶利器' },
      ],
      problemTag: '高级数据结构',
    },
    en: {
      primaryLabel: 'Balanced BST · Persistent Seg',
      secondaryLabel: 'HLD · Li Chao · Nested Trees …',
      shortTopics: 'Balanced BST · Persistent Seg …',
      title: 'Data Structures · Beyond',
      lead: 'Advance to persistent trees, tree decompositions, and balanced binary search trees.',
      directions: [
        { name: 'Persistent Segment Tree', desc: 'Preserve historical versions for range k-th queries' },
        { name: 'Heavy-Light Decomposition & Tree-of-Trees', desc: 'Flatten tree paths into contiguous ranges for segment trees' },
        { name: 'Balanced BSTs (FHQ-Treap / Splay)', desc: 'Dynamic insert, erase, range reversal, and order statistics' },
        { name: 'Li Chao Tree / Segment Tree Merging / LCT', desc: 'Tools for dynamic connectivity and convex hull maintenance' },
      ],
      problemTag: 'Advanced Data Structures',
    },
  },
  graph: {
    zh: {
      primaryLabel: '二分图 · 网络流',
      secondaryLabel: '费用流 · 2-SAT · 点分治 · 虚树 …',
      shortTopics: '二分图 · 网络流 · 2-SAT …',
      title: '图论专题 · 进阶延伸',
      lead: '掌握最短路、差分约束、LCA 与 Tarjan 连通性后，图论会继续拓展到匹配建模、网络流与高阶树分治。',
      directions: [
        { name: '二分图匹配与 KM 算法', desc: '处理资源分配、棋盘覆盖与最小点覆盖/最大独立集问题' },
        { name: '网络流（Dinic 最大流 / 费用流）', desc: '强大的组合优化建模工具，解决最小割与多约束调度' },
        { name: '2-SAT 与圆方树', desc: '借助缩点与点双建模求解布尔约束与仙人掌/一般图路径' },
        { name: '点分治、虚树与欧拉回路', desc: '树上大规模路径统计、关键点压缩与欧拉迹构造' },
      ],
      problemTag: '网络流 / 图论',
    },
    en: {
      primaryLabel: 'Bipartite · Network Flow',
      secondaryLabel: 'Min-Cost Flow · 2-SAT · Centroid …',
      shortTopics: 'Bipartite · Flow · 2-SAT …',
      title: 'Graph Theory · Beyond',
      lead: 'Expand beyond Tarjan and LCA into bipartite matching, network flow optimization, 2-SAT, and tree decompositions.',
      directions: [
        { name: 'Bipartite Matching & Kuhn-Munkres', desc: 'Solve assignment, grid covering, and vertex cover' },
        { name: 'Network Flow (Dinic Max-Flow / Min-Cost Flow)', desc: 'Model combinatorial optimization and min-cut tasks' },
        { name: '2-SAT & Block-Cut Trees', desc: 'Reduce boolean constraints and biconnected graph queries to trees/DAGs' },
        { name: 'Centroid Decomposition, Virtual Trees & Eulerian Trails', desc: 'Large-scale tree path statistics and key-node compression' },
      ],
      problemTag: 'Network Flow / Graph',
    },
  },
  search: {
    zh: {
      primaryLabel: '舞蹈链 DLX · 双向搜索',
      secondaryLabel: 'Alpha-Beta 剪枝 · 模拟退火 …',
      shortTopics: 'DLX · 双向搜索 · 博弈搜索 …',
      title: '搜索专题 · 进阶延伸',
      lead: '掌握回溯剪枝、BFS、折半与启发式搜索后，可进一步探索精确覆盖、博弈树剪枝与元启发式搜索。',
      directions: [
        { name: '舞蹈链 (Dancing Links / DLX)', desc: '用双向十字循环链表高速求解数独与精确/重复覆盖问题' },
        { name: '双向搜索与复杂状态哈希判重', desc: '结合康托展开或位压缩双向夹逼指数级状态空间' },
        { name: 'Alpha-Beta 剪枝与模拟退火/爬山', desc: '对抗搜索树极小极大剪枝与连续/组合最优化近似搜索' },
      ],
      problemTag: '搜索 / 剪枝',
    },
    en: {
      primaryLabel: 'Dancing Links · Bidirectional',
      secondaryLabel: 'Alpha-Beta · Annealing …',
      shortTopics: 'DLX · Bidirectional · Annealing …',
      title: 'Search · Beyond',
      lead: 'Explore exact cover with DLX, compressed state-space bidirectional search, and adversarial/metaheuristic search.',
      directions: [
        { name: 'Dancing Links (Algorithm X / DLX)', desc: 'Solve Sudoku and exact/repeat cover problems rapidly' },
        { name: 'Bidirectional Search & State Hashing', desc: 'Meet halfway with Cantor expansion or bit-packed states' },
        { name: 'Alpha-Beta Pruning & Simulated Annealing', desc: 'Game-tree minimax pruning and metaheuristic optimization' },
      ],
      problemTag: 'Search / Pruning',
    },
  },
  dp: {
    zh: {
      primaryLabel: '斜率优化 · 决策单调性',
      secondaryLabel: '轮廓线 DP · 插头 DP · 动态 DP …',
      shortTopics: '斜率优化 · 决策单调性 · DDP …',
      title: '动态规划 · 进阶延伸',
      lead: '掌握八类核心 DP 与矩阵加速后，下一步重点是将高阶转移复杂度降维并应对带修改与网格轮廓约束。',
      directions: [
        { name: '斜率优化 (CHT) 与李超树优化 DP', desc: '维护下凸壳把二次转移 O(n²) 优化至 O(n) 或 O(n log n)' },
        { name: '决策单调性与四边形不等式优化', desc: '利用分治或二分队列高效求解单调决策点转移' },
        { name: '轮廓线 / 插头 DP 与动态 DP (DDP)', desc: '处理复杂棋盘连通性计数，或结合树剖与矩阵支持带修改树形 DP' },
      ],
      problemTag: 'DP 优化',
    },
    en: {
      primaryLabel: 'CHT · Monotonicity Opt',
      secondaryLabel: 'Profile DP · Plug DP · DDP …',
      shortTopics: 'CHT · Monotonicity · DDP …',
      title: 'Dynamic Programming · Beyond',
      lead: 'Focus on lowering transition complexity with convex hulls, monotonicity, broken-profile states, and dynamic updates.',
      directions: [
        { name: 'Convex Hull Trick & Li Chao DP Optimization', desc: 'Maintain lower hulls to reduce O(n²) transitions to O(n) or O(n log n)' },
        { name: 'Divide & Conquer DP / Knuth Optimization', desc: 'Exploit monotone decision points and quadrangle inequality' },
        { name: 'Broken Profile / Plug DP & Dynamic DP (DDP)', desc: 'Grid connectivity counting and online tree DP with HLD + matrices' },
      ],
      problemTag: 'DP Optimization',
    },
  },
  math: {
    zh: {
      primaryLabel: '莫比乌斯反演 · FFT/NTT',
      secondaryLabel: '线性基 · 高斯消元 · 计算几何 …',
      shortTopics: '莫比乌斯反演 · FFT/NTT · 线性基 …',
      title: '数学与数论 · 进阶延伸',
      lead: '在数论、欧拉函数、数论分块与组合基础上，竞赛数学可继续拓展到积性函数反演、多项式卷积、线代与计算几何。',
      directions: [
        { name: '莫比乌斯反演与杜教筛', desc: '结合数论分块解决复杂 gcd 计数与亚线性积性函数前缀和' },
        { name: '高斯消元、线性基与矩阵树定理', desc: '线性代数在异或最值、方程组与生成树计数中的应用' },
        { name: '多项式（FFT / NTT）与生成函数', desc: '以 O(n log n) 完成卷积加速，连接组合计数与代数' },
        { name: '计算几何（凸包 / 旋转卡壳 / 半平面交）', desc: '处理平面点集、多边形交集与空间边界问题' },
      ],
      problemTag: '高阶数论 / 多项式',
    },
    en: {
      primaryLabel: 'Möbius · FFT/NTT',
      secondaryLabel: 'Linear Basis · Gauss · Geometry …',
      shortTopics: 'Möbius · FFT/NTT · Linear Basis …',
      title: 'Math & Number Theory · Beyond',
      lead: 'Extend into Möbius inversion, polynomial convolution, linear algebra, and computational geometry.',
      directions: [
        { name: 'Möbius Inversion & Du’s Sieve', desc: 'Solve GCD counting and sublinear multiplicative prefix sums' },
        { name: 'Gaussian Elimination, XOR Basis & Matrix-Tree', desc: 'Linear algebra for XOR extrema and spanning tree counts' },
        { name: 'Polynomials (FFT / NTT) & Generating Functions', desc: 'Accelerate convolutions to O(n log n)' },
        { name: 'Computational Geometry (Convex Hull / Calipers)', desc: 'Planar point sets, intersections, and half-planes' },
      ],
      problemTag: 'Number Theory / Polynomials',
    },
  },
  string: {
    zh: {
      primaryLabel: 'Z 函数 · 后缀数组',
      secondaryLabel: '后缀自动机 (SAM) · 回文自动机 …',
      shortTopics: 'Z 函数 · 后缀数组 · SAM …',
      title: '字符串专题 · 进阶延伸',
      lead: '掌握哈希、KMP、Trie、Manacher 与 AC 自动机后，可进一步攻克扩展 KMP 与后缀/回文自动机全家桶。',
      directions: [
        { name: 'Z 函数（扩展 KMP）与最小表示法', desc: 'O(n) 求解每个后缀与原串的 LCP 以及循环同构最小字典序' },
        { name: '后缀数组 (SA) 与 Height 数组', desc: '将所有后缀排序后结合 ST 表/单调栈求解 LCP 与本质不同子串' },
        { name: '后缀自动机 (SAM) 与回文自动机 (PAM)', desc: '在线性状态机上处理多串公共子串、出现次数与回文子串统计' },
      ],
      problemTag: '高级字符串',
    },
    en: {
      primaryLabel: 'Z-Algo · Suffix Array',
      secondaryLabel: 'Suffix Automaton (SAM) · PAM …',
      shortTopics: 'Z-Algo · Suffix Array · SAM …',
      title: 'Strings · Beyond',
      lead: 'With KMP, Trie, Manacher, and AC Automaton mastered, explore Z-algorithm, suffix arrays, and suffix/palindromic automata.',
      directions: [
        { name: 'Z-Algorithm & Minimal String Rotation', desc: 'Compute all suffix LCPs and canonical cyclic shifts in O(n)' },
        { name: 'Suffix Array & LCP (Height) Array', desc: 'Sort suffixes and answer substring/LCP queries with ST tables' },
        { name: 'Suffix Automaton (SAM) & Palindromic Tree (PAM)', desc: 'Linear automata for distinct substrings, multi-string LCS, and palindromes' },
      ],
      problemTag: 'Advanced Strings',
    },
  },
};

export function getTrackTheme(stage, index = 0) {
  const code = String((stage && stage.code) || '').trim().toLowerCase();
  if (TRACK_THEMES[code]) {
    return TRACK_THEMES[code];
  }
  return FALLBACK_THEMES[index % FALLBACK_THEMES.length];
}

export function getTierLabel(col, isEnglish) {
  if (col < TIER_META.length) {
    return isEnglish ? TIER_META[col].en : TIER_META[col].zh;
  }
  return isEnglish ? `T${col} · Extended` : `T${col} · 延伸层`;
}

export function getFrontierForStage(stage, isEnglish) {
  if (!stage) return null;
  const code = String(stage.code || '').trim().toLowerCase();
  const preset = BRANCH_FRONTIERS[code];
  if (preset) {
    return isEnglish ? preset.en : preset.zh;
  }
  return isEnglish
    ? {
        primaryLabel: 'More Advanced Topics',
        secondaryLabel: 'Contests · Problem Bank · OI Wiki …',
        shortTopics: 'More Advanced Topics …',
        title: `${stage.title} · Beyond`,
        lead: 'Continue exploring deeper contest problems and specialized references in this track.',
        directions: [
          { name: 'Problem Bank Exploration', desc: 'Filter higher-difficulty problems by algorithm tag in the OJ problem bank' },
          { name: 'Contest Upsolving', desc: 'Participate in ACM / OI contests and upsolve challenging problems after each round' },
        ],
        problemTag: stage.title,
      }
    : {
        primaryLabel: '更多高阶专题',
        secondaryLabel: '实战比赛 · 题库深造 · 专题文档 …',
        shortTopics: '更多高阶专题 …',
        title: `${stage.title} · 进阶延伸`,
        lead: '掌握本分支核心节点后，可在题库与实战比赛中继续拓展更高阶的算法专题。',
        directions: [
          { name: '题库按标签与难度定向刷题', desc: '结合本分支算法标签筛选困难与挑战难度题目持续精进' },
          { name: 'ACM / OI 实战比赛与赛后补题', desc: '在真实赛题中训练综合建模与快速实现能力' },
        ],
        problemTag: stage.title,
      };
}

export function getNodeVisualStatus(node, doneNodeIdSet, doneNodeCount = 0) {
  if (!node || node.unlocked === false) return 'locked';
  if (node.userStatus === 'done') return 'done';
  if (node.userStatus === 'doing') return 'doing';
  if (typeof node.unlocked === 'boolean') {
    return node.unlocked ? 'unlocked' : 'locked';
  }
  const prereqs = node.prerequisiteIds || [];
  const prereqsMet = prereqs.length === 0 || (doneNodeIdSet && prereqs.every((id) => doneNodeIdSet.has(id)));
  const minDone = Number(node.minDoneNodes) || 0;
  return prereqsMet && doneNodeCount >= minDone ? 'unlocked' : 'locked';
}

export function parseObjectivesAndPitfalls(objectives) {
  const learningPoints = [];
  const pitfalls = [];
  const pitfallPrefix = /^(?:避坑提示|避坑|Pitfalls?|Warning)\s*[:：]\s*/i;
  (objectives || []).forEach((line) => {
    const trimmed = String(line || '').trim();
    if (!trimmed) return;
    if (pitfallPrefix.test(trimmed)) {
      pitfalls.push(trimmed.replace(pitfallPrefix, '').trim());
    } else {
      learningPoints.push(trimmed);
    }
  });
  return { learningPoints, pitfalls };
}

function minColForDoneNodes(minDone) {
  const k = Number(minDone) || 0;
  if (k <= 0) return 0;
  if (k <= 5) return 3;
  if (k <= 10) return 4;
  if (k <= 15) return 5;
  return 6;
}

function buildRoundedPolyline(points, radius = 9) {
  if (!points || points.length < 2) return '';
  // Collapse redundant collinear / duplicate points
  const clean = [points[0]];
  for (let i = 1; i < points.length; i++) {
    const prev = clean[clean.length - 1];
    const cur = points[i];
    if (Math.abs(cur.x - prev.x) < 0.5 && Math.abs(cur.y - prev.y) < 0.5) {
      continue;
    }
    if (clean.length >= 2) {
      const pp = clean[clean.length - 2];
      const sameX = Math.abs(pp.x - prev.x) < 0.5 && Math.abs(prev.x - cur.x) < 0.5;
      const sameY = Math.abs(pp.y - prev.y) < 0.5 && Math.abs(prev.y - cur.y) < 0.5;
      if (sameX || sameY) {
        clean[clean.length - 1] = cur;
        continue;
      }
    }
    clean.push(cur);
  }
  if (clean.length < 2) return '';
  if (clean.length === 2) {
    return `M ${clean[0].x} ${clean[0].y} L ${clean[1].x} ${clean[1].y}`;
  }

  let d = `M ${clean[0].x} ${clean[0].y}`;
  for (let i = 1; i < clean.length - 1; i++) {
    const p0 = clean[i - 1];
    const p1 = clean[i];
    const p2 = clean[i + 1];
    const dx1 = p1.x - p0.x;
    const dy1 = p1.y - p0.y;
    const dx2 = p2.x - p1.x;
    const dy2 = p2.y - p1.y;
    const len1 = Math.hypot(dx1, dy1);
    const len2 = Math.hypot(dx2, dy2);
    const r = Math.min(radius, len1 * 0.45, len2 * 0.45);
    if (r < 1) {
      d += ` L ${p1.x} ${p1.y}`;
      continue;
    }
    const ax = p1.x - (dx1 / len1) * r;
    const ay = p1.y - (dy1 / len1) * r;
    const bx = p1.x + (dx2 / len2) * r;
    const by = p1.y + (dy2 / len2) * r;
    d += ` L ${ax.toFixed(1)} ${ay.toFixed(1)} Q ${p1.x.toFixed(1)} ${p1.y.toFixed(1)}, ${bx.toFixed(1)} ${by.toFixed(1)}`;
  }
  const last = clean[clean.length - 1];
  d += ` L ${last.x.toFixed(1)} ${last.y.toFixed(1)}`;
  return d;
}

export function buildSkillTreeLayout(stages, isEnglish = false) {
  const safeStages = Array.isArray(stages) ? stages : [];
  if (safeStages.length === 0) {
    return {
      canvasWidth: 1100,
      canvasHeight: 340,
      tierHeaders: [],
      colBands: [],
      tracks: [],
      positionedNodes: [],
      nodeById: {},
      childrenById: {},
      edges: [],
      frontierNodes: [],
      frontierRays: [],
      frontierByParentId: {},
      frontierByStageId: {},
    };
  }

  // 1. Collect all nodes & global lookup
  const rawNodeById = {};
  const allNodes = [];
  safeStages.forEach((stage, stageIdx) => {
    (stage.nodes || []).forEach((node) => {
      rawNodeById[node.id] = { node, stage, stageIdx };
      allNodes.push({ node, stage, stageIdx });
    });
  });

  if (allNodes.length === 0) {
    return {
      canvasWidth: 1100,
      canvasHeight: 340,
      tierHeaders: [],
      colBands: [],
      tracks: [],
      positionedNodes: [],
      nodeById: {},
      childrenById: {},
      edges: [],
      frontierNodes: [],
      frontierRays: [],
      frontierByParentId: {},
      frontierByStageId: {},
    };
  }

  const doneNodeIdSet = new Set();
  allNodes.forEach(({ node }) => {
    if (node.userStatus === 'done') doneNodeIdSet.add(node.id);
  });
  const totalDoneCount = doneNodeIdSet.size;

  const childrenById = {};
  allNodes.forEach(({ node }) => {
    (node.prerequisiteIds || []).forEach((pid) => {
      if (!rawNodeById[pid]) return;
      if (!childrenById[pid]) childrenById[pid] = [];
      childrenById[pid].push(node.id);
    });
  });

  // 2. Compute left-to-right topological column for each node
  const colById = {};
  const calcCol = (id, visiting) => {
    if (colById[id] != null) return colById[id];
    const info = rawNodeById[id];
    if (!info) return 0;
    const prereqs = (info.node.prerequisiteIds || []).filter((pid) => Boolean(rawNodeById[pid]));
    let maxParentCol = -1;
    prereqs.forEach((pid) => {
      if (!visiting.has(pid)) {
        visiting.add(pid);
        maxParentCol = Math.max(maxParentCol, calcCol(pid, visiting));
        visiting.delete(pid);
      }
    });
    const topoCol = maxParentCol + 1;
    const floorCol = minColForDoneNodes(info.node.minDoneNodes);
    const finalCol = Math.max(topoCol, floorCol);
    colById[id] = finalCol;
    return finalCol;
  };
  allNodes.forEach(({ node }) => calcCol(node.id, new Set([node.id])));

  let maxCol = 0;
  Object.values(colById).forEach((c) => {
    if (c > maxCol) maxCol = c;
  });

  const nonRootStages = safeStages.filter((s) => {
    const code = String(s.code || '').trim().toLowerCase();
    return code !== 'basics' && code !== 'root' && (s.nodes || []).length > 0;
  });
  const showFrontiers = nonRootStages.length > 0;
  const gridLeft = CANVAS_PAD_X + TRACK_LABEL_W + 18;
  const colLeft = (col) => gridLeft + col * COL_STEP;

  // 3. Position horizontal tracks (swimlanes) and stacked nodes within each (track, col)
  const tracks = [];
  const positionedNodes = [];
  const nodeById = {};
  let curY = CANVAS_PAD_TOP;

  safeStages.forEach((stage, stageIdx) => {
    const stageNodes = stage.nodes || [];
    const theme = getTrackTheme(stage, stageIdx);
    const byCol = {};
    let maxStack = 1;

    stageNodes.forEach((n) => {
      const c = colById[n.id] || 0;
      if (!byCol[c]) byCol[c] = [];
      byCol[c].push(n);
    });

    Object.keys(byCol).forEach((cKey) => {
      byCol[cKey].sort((a, b) => {
        const sa = a.sortOrder != null ? a.sortOrder : 0;
        const sb = b.sortOrder != null ? b.sortOrder : 0;
        return sa !== sb ? sa - sb : a.id - b.id;
      });
      if (byCol[cKey].length > maxStack) {
        maxStack = byCol[cKey].length;
      }
    });

    const contentH = maxStack * NODE_H + Math.max(0, maxStack - 1) * ROW_GAP;
    const trackH = contentH + TRACK_PAD_Y * 2;
    const trackTop = curY;
    const trackBottom = trackTop + trackH;

    const stageDone = stageNodes.filter((n) => n.userStatus === 'done').length;

    const trackObj = {
      id: stage.id,
      code: stage.code,
      stageKey: String(stage.id),
      title: stage.title,
      subtitle: stage.subtitle || '',
      index: stageIdx,
      theme,
      top: trackTop,
      bottom: trackBottom,
      height: trackH,
      nodeCount: stageNodes.length,
      doneCount: stageDone,
      rightmostNodes: [],
    };
    tracks.push(trackObj);

    let rightmostCol = -1;
    Object.keys(byCol).forEach((cKey) => {
      const col = Number(cKey);
      if (col > rightmostCol) rightmostCol = col;
      const list = byCol[cKey];
      const groupH = list.length * NODE_H + Math.max(0, list.length - 1) * ROW_GAP;
      const startY = trackTop + Math.round((trackH - groupH) / 2);
      const x = colLeft(col);

      list.forEach((node, rowIdx) => {
        const y = startY + rowIdx * ROW_STEP;
        const visualStatus = getNodeVisualStatus(node, doneNodeIdSet, totalDoneCount);
        const entry = {
          ...node,
          stageId: stage.id,
          stageCode: stage.code,
          stageTitle: stage.title,
          stageKey: String(stage.id),
          trackIndex: stageIdx,
          trackTheme: theme,
          visualStatus,
          col,
          rowIdx,
          x,
          y,
          w: NODE_W,
          h: NODE_H,
        };
        positionedNodes.push(entry);
        nodeById[entry.id] = entry;
      });
    });

    if (rightmostCol >= 0 && byCol[rightmostCol]) {
      trackObj.rightmostNodes = byCol[rightmostCol].map((n) => nodeById[n.id]).filter(Boolean);
    }

    curY = trackBottom + TRACK_GAP;
  });

  const canvasHeight = Math.max(360, curY - TRACK_GAP + CANVAS_PAD_BOTTOM);
  const frontierCol = maxCol + 1;
  const totalCols = showFrontiers ? maxCol + 2 : maxCol + 1;
  const canvasWidth = gridLeft + totalCols * COL_STEP - COL_GAP + CANVAS_PAD_X + 12;

  // 4. Build Era/Tier Column Headers & Subtle Alternating Column Bands
  const tierHeaders = [];
  const colBands = [];
  for (let c = 0; c <= maxCol; c++) {
    const x = colLeft(c);
    tierHeaders.push({
      col: c,
      left: x,
      width: NODE_W,
      label: getTierLabel(c, isEnglish),
      isFrontier: false,
    });
    colBands.push({
      col: c,
      left: x - Math.round(COL_GAP / 2),
      width: COL_STEP,
      isEven: c % 2 === 1,
      isFrontier: false,
    });
  }
  if (showFrontiers) {
    const fx = colLeft(frontierCol);
    tierHeaders.push({
      col: frontierCol,
      left: fx,
      width: FRONTIER_W,
      label: isEnglish ? 'Beyond · Open Track' : '进阶延伸 · 自由探索',
      isFrontier: true,
    });
    colBands.push({
      col: frontierCol,
      left: fx - Math.round(COL_GAP / 2),
      width: FRONTIER_W + COL_GAP,
      isEven: false,
      isFrontier: true,
    });
  }

  // 5. Build RimWorld-Style Clean Orthogonal Rounded Wires (shared bus per parent node)
  const edges = [];
  const rawEdges = [];
  positionedNodes.forEach((child) => {
    (child.prerequisiteIds || []).forEach((pid) => {
      const parent = nodeById[pid];
      if (!parent) return;
      const parentStageCode = String(parent.stageCode || '').trim().toLowerCase();
      const fromBasics = parentStageCode === 'basics' || parentStageCode === 'root';
      const sameTrack = parent.stageId === child.stageId;
      rawEdges.push({ parent, child, fromBasics, sameTrack });
    });
  });

  // Assign ONE shared vertical trunk X per parent node (so all outgoing wires from the same node merge into one stem & bus)
  const parentsByCol = {};
  rawEdges.forEach(({ parent, child, fromBasics, sameTrack }) => {
    // Only allocate distinct channel slots for parents with resting-visible non-straight outgoing edges
    const colDiff = child.col - parent.col;
    const isStraight = colDiff === 1 && Math.abs(parent.y + parent.h / 2 - (child.y + child.h / 2)) <= 2;
    if (isStraight) return;
    const key = parent.col;
    if (!parentsByCol[key]) parentsByCol[key] = new Map();
    if (!parentsByCol[key].has(parent.id)) {
      parentsByCol[key].set(parent.id, { parent, hasRestingVisible: !(fromBasics && !sameTrack) });
    } else if (!(fromBasics && !sameTrack)) {
      parentsByCol[key].get(parent.id).hasRestingVisible = true;
    }
  });

  const trunkXByParentId = {};
  Object.keys(parentsByCol).forEach((colKey) => {
    const entries = Array.from(parentsByCol[colKey].values()).sort((a, b) => a.parent.y - b.parent.y);
    const visibleEntries = entries.filter((e) => e.hasRestingVisible);
    const hiddenEntries = entries.filter((e) => !e.hasRestingVisible);

    const assignSlots = (list, startOffset, span) => {
      const count = list.length;
      list.forEach((item, idx) => {
        const baseRight = item.parent.x + item.parent.w;
        const offset =
          count <= 1
            ? Math.round(startOffset + span / 2)
            : Math.round(startOffset + (idx / (count - 1)) * span);
        trunkXByParentId[item.parent.id] = baseRight + offset;
      });
    };

    // Spread resting-visible parent trunks cleanly across the 60px inter-column gap [14..42]
    assignSlots(visibleEntries, 14, 28);
    // Hidden-at-rest basics parents reuse clean inner offsets when revealed on hover
    assignSlots(hiddenEntries, 18, 22);
  });

  // Share horizontal gutter Y & enter X per (parent, target-gutter / target-col) so multi-col branches stay merged until entering target col
  const gutterSlotByKey = {};
  const gutterCountByKey = {};
  const enterSlotByKey = {};
  const enterCountByCol = {};

  rawEdges.sort((a, b) => {
    if (a.parent.col !== b.parent.col) return a.parent.col - b.parent.col;
    if (a.parent.y !== b.parent.y) return a.parent.y - b.parent.y;
    return a.child.y - b.child.y;
  });

  rawEdges.forEach(({ parent, child, fromBasics, sameTrack }) => {
    const x1 = parent.x + parent.w;
    const y1 = parent.y + parent.h / 2;
    const x2 = child.x;
    const y2 = child.y + child.h / 2;
    const colDiff = child.col - parent.col;
    const trunkX = trunkXByParentId[parent.id] != null ? trunkXByParentId[parent.id] : x1 + 28;

    let points;
    if (colDiff === 1 && Math.abs(y1 - y2) <= 2) {
      points = [
        { x: x1, y: y1 },
        { x: x2, y: y2 },
      ];
    } else if (colDiff === 1) {
      points = [
        { x: x1, y: y1 },
        { x: trunkX, y: y1 },
        { x: trunkX, y: y2 },
        { x: x2, y: y2 },
      ];
    } else if (colDiff > 1) {
      const pTrack = tracks[parent.trackIndex];
      const cTrack = tracks[child.trackIndex];
      let baseGutterY;
      let gutterKey;
      if (parent.trackIndex === child.trackIndex) {
        baseGutterY = pTrack.top - TRACK_GAP / 2;
        gutterKey = `top-${pTrack.index}`;
      } else if (parent.trackIndex < child.trackIndex) {
        baseGutterY = cTrack.top - TRACK_GAP / 2;
        gutterKey = `above-${cTrack.index}`;
      } else {
        baseGutterY = cTrack.bottom + TRACK_GAP / 2;
        gutterKey = `below-${cTrack.index}`;
      }

      const parentGutterKey = `${gutterKey}|p:${parent.id}`;
      if (gutterSlotByKey[parentGutterKey] == null) {
        const slot = gutterCountByKey[gutterKey] || 0;
        gutterCountByKey[gutterKey] = slot + 1;
        gutterSlotByKey[parentGutterKey] = slot;
      }
      const gSlot = gutterSlotByKey[parentGutterKey];
      const gutterShift = ((gSlot % 3) - 1) * 2.5;
      const corridorY = baseGutterY + gutterShift;

      const parentEnterKey = `c:${child.col}|p:${parent.id}`;
      if (enterSlotByKey[parentEnterKey] == null) {
        const slot = enterCountByCol[child.col] || 0;
        enterCountByCol[child.col] = slot + 1;
        enterSlotByKey[parentEnterKey] = slot;
      }
      const inSlot = enterSlotByKey[parentEnterKey];
      const enterX = x2 - 14 - (inSlot % 4) * 5;

      points = [
        { x: x1, y: y1 },
        { x: trunkX, y: y1 },
        { x: trunkX, y: corridorY },
        { x: enterX, y: corridorY },
        { x: enterX, y: y2 },
        { x: x2, y: y2 },
      ];
    } else {
      const midX = (x1 + x2) / 2;
      points = [
        { x: x1, y: y1 },
        { x: midX, y: y1 },
        { x: midX, y: y2 },
        { x: x2, y: y2 },
      ];
    }

    const d = buildRoundedPolyline(points, 8);

    let statusClass = 'edge-locked';
    let baseMarker = 'url(#arrow-locked)';
    let paintPriority = 0;
    if (parent.visualStatus === 'done' && child.visualStatus === 'done') {
      statusClass = 'edge-done';
      baseMarker = 'url(#arrow-done)';
      paintPriority = 2;
    } else if (parent.visualStatus === 'done') {
      statusClass = 'edge-unlocked';
      baseMarker = 'url(#arrow-unlocked)';
      paintPriority = 1;
    }

    edges.push({
      key: `${parent.id}->${child.id}`,
      fromId: parent.id,
      toId: child.id,
      fromStageKey: parent.stageKey,
      toStageKey: child.stageKey,
      fromBasics,
      sameTrack,
      colDiff,
      paintPriority,
      d,
      statusClass,
      baseMarker,
    });
  });

  // Paint higher-priority statuses (done / unlocked) above locked dashed edges on shared stems
  edges.sort((a, b) => a.paintPriority - b.paintPriority);

  // 6. Build Rightmost Frontier Cards & Dashed Continuation Rays
  const frontierNodes = [];
  const frontierRays = [];
  const frontierByParentId = {};
  const frontierByStageId = {};

  if (showFrontiers) {
    const fx = colLeft(frontierCol);
    tracks.forEach((track) => {
      const code = String(track.code || '').trim().toLowerCase();
      if (code === 'basics' || code === 'root' || track.rightmostNodes.length === 0) {
        return;
      }
      const stageObj = safeStages[track.index];
      const frontierMeta = getFrontierForStage(stageObj, isEnglish);
      if (!frontierMeta) return;

      const primaryParent = track.rightmostNodes[0];
      const anyParentDone = track.rightmostNodes.some((n) => n.visualStatus === 'done');
      const fy = track.top + Math.round((track.height - FRONTIER_H) / 2);

      const frontierEntry = {
        id: `frontier-${track.id}`,
        stageId: track.id,
        stageKey: track.stageKey,
        parentId: primaryParent.id,
        parentIds: track.rightmostNodes.map((n) => n.id),
        parentTitle: primaryParent.title,
        parentDone: anyParentDone,
        x: fx,
        y: fy,
        w: FRONTIER_W,
        h: FRONTIER_H,
        theme: track.theme,
        ...frontierMeta,
      };
      frontierNodes.push(frontierEntry);
      frontierByStageId[track.id] = frontierEntry;
      track.rightmostNodes.forEach((p) => {
        frontierByParentId[p.id] = frontierEntry;
        const x1 = p.x + p.w;
        const y1 = p.y + p.h / 2;
        const x2 = fx;
        const y2 = fy + FRONTIER_H / 2;
        const midX = x1 + Math.round((x2 - x1) * 0.5);
        const rayD =
          Math.abs(y1 - y2) <= 2
            ? `M ${x1} ${y1} L ${x2} ${y2}`
            : buildRoundedPolyline(
                [
                  { x: x1, y: y1 },
                  { x: midX, y: y1 },
                  { x: midX, y: y2 },
                  { x: x2, y: y2 },
                ],
                8
              );
        frontierRays.push({
          key: `fr-${p.id}->${frontierEntry.id}`,
          parentId: p.id,
          stageKey: track.stageKey,
          isLit: p.visualStatus === 'done',
          d: rayD,
        });
      });
    });
  }

  return {
    canvasWidth,
    canvasHeight,
    tierHeaders,
    colBands,
    tracks,
    positionedNodes,
    nodeById,
    childrenById,
    edges,
    frontierNodes,
    frontierRays,
    frontierByParentId,
    frontierByStageId,
  };
}

export function computeBranchRelatedIds(activeStageKey, positionedNodes, nodeById) {
  if (!activeStageKey || activeStageKey === 'all') {
    return new Set((positionedNodes || []).map((n) => n.id));
  }
  const result = new Set();
  const addWithPrereqs = (id) => {
    if (result.has(id)) return;
    result.add(id);
    const node = nodeById[id];
    if (!node) return;
    (node.prerequisiteIds || []).forEach((pid) => addWithPrereqs(pid));
  };
  (positionedNodes || []).forEach((node) => {
    if (node.stageKey === activeStageKey) {
      addWithPrereqs(node.id);
    }
  });
  return result;
}

// RimWorld-style bidirectional relation tracer:
// Hovering any node highlights its full upstream prerequisite tree AND its direct downstream unlocks
export function computeHoverRelations(hoveredId, nodeById, childrenById) {
  const ancestorNodes = new Set();
  const ancestorEdges = new Set();
  const childNodes = new Set();
  const childEdges = new Set();
  if (hoveredId == null || !nodeById[hoveredId]) {
    return { ancestorNodes, ancestorEdges, childNodes, childEdges };
  }

  const visitedUp = new Set([hoveredId]);
  const dfsUp = (curId) => {
    const cur = nodeById[curId];
    if (!cur) return;
    (cur.prerequisiteIds || []).forEach((pid) => {
      if (!nodeById[pid]) return;
      ancestorEdges.add(`${pid}->${curId}`);
      ancestorNodes.add(pid);
      if (!visitedUp.has(pid)) {
        visitedUp.add(pid);
        dfsUp(pid);
      }
    });
  };
  dfsUp(hoveredId);

  ((childrenById && childrenById[hoveredId]) || []).forEach((cid) => {
    if (!nodeById[cid]) return;
    childNodes.add(cid);
    childEdges.add(`${hoveredId}->${cid}`);
  });

  return { ancestorNodes, ancestorEdges, childNodes, childEdges };
}
