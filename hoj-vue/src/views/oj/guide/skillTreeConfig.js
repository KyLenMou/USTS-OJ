const NODE_W = 192;
const NODE_H = 76;
const SIDE_W = 172;
const SIDE_H = 68;
const SIDE_GAP = 36;
const LANE_STEP = 222;
const ROW_STEP = 124;
const PAD_X = 16;
const FRONTIER_H = 68;

export const BRANCH_FRONTIERS = {
  thinking: {
    zh: {
      primaryLabel: 'CDQ 分治 · 根号分治',
      secondaryLabel: '随机化 · 莫队 · 字符串自动机 …',
      shortTopics: 'CDQ 分治 · 根号分治 · 随机化 …',
      title: '算法思维 · 进阶延伸',
      lead: '掌握贪心与思维构造后，可继续向离线分治、根号算法、字符串自动机与高阶构造专题深入。',
      directions: [
        { name: 'CDQ 分治与整体二分', desc: '将离线多维偏序与多询问二分压进 O(n log² n)' },
        { name: '根号分治与莫队算法', desc: '用 O(√n) 平衡预处理与单次查询的复杂度' },
        { name: '字符串进阶专题（Z 函数 / Manacher / AC 自动机 / 后缀数组）', desc: '高效处理多模式匹配、回文串与子串结构问题' },
        { name: '随机化、哈希与模拟退火', desc: '在确定性算法棘手时以高概率逼近最优解' },
      ],
      problemTag: '分治 / 构造',
    },
    en: {
      primaryLabel: 'CDQ · Sqrt Decomp',
      secondaryLabel: 'Randomization · Mo’s · String Automata …',
      shortTopics: 'CDQ · Sqrt Decomp · Randomization …',
      title: 'Algorithmic Thinking · Beyond',
      lead: 'After mastering greedy and constructive techniques, explore offline divide-and-conquer, sqrt techniques, string automata, and randomized methods.',
      directions: [
        { name: 'CDQ Divide & Conquer / Parallel Binary Search', desc: 'Solve offline multi-dimensional partial orders and batched queries in O(n log² n)' },
        { name: 'Sqrt Decomposition & Mo’s Algorithm', desc: 'Balance preprocessing and query time with O(√n) blocks' },
        { name: 'Advanced Strings (Z-function / Manacher / AC Automaton / Suffix Array)', desc: 'Handle multi-pattern matching, palindromes, and substring structures efficiently' },
        { name: 'Randomization, Hashing & Simulated Annealing', desc: 'Tackle tricky deterministic problems with high-probability approaches' },
      ],
      problemTag: 'Divide & Conquer / Constructive',
    },
  },
  ds: {
    zh: {
      primaryLabel: '平衡树 · 主席树',
      secondaryLabel: '树链剖分 · 分块 · 树套树 …',
      shortTopics: '平衡树 · 主席树 · 树链剖分 …',
      title: '数据结构 · 进阶延伸',
      lead: '掌握线段树与懒标记后，即可平滑过渡到可持久化结构、树上数据结构与平衡树等进阶专题。',
      directions: [
        { name: '可持久化线段树（主席树）', desc: '保留历史版本，解决静态区间第 k 小与时间轴查询' },
        { name: '树链剖分与树套树', desc: '把树上路径修改转化为连续区间，与线段树无缝衔接' },
        { name: '平衡树（FHQ-Treap / Splay）', desc: '支持动态插入、删除、区间翻转与名次维护' },
        { name: '李超线段树 / 线段树合并 / LCT', desc: '面向动态树与凸包维护的进阶利器' },
      ],
      problemTag: '高级数据结构',
    },
    en: {
      primaryLabel: 'Balanced BST · Persistent SegTree',
      secondaryLabel: 'HLD · Sqrt Blocks · Nested Trees …',
      shortTopics: 'Balanced BST · Persistent SegTree · HLD …',
      title: 'Data Structures · Beyond',
      lead: 'With Segment Trees and lazy propagation in place, advance to persistent trees, tree decompositions, and balanced binary search trees.',
      directions: [
        { name: 'Persistent Segment Tree', desc: 'Preserve historical versions for range k-th queries and timeline rollbacks' },
        { name: 'Heavy-Light Decomposition & Tree-of-Trees', desc: 'Flatten tree paths into contiguous ranges to combine directly with segment trees' },
        { name: 'Balanced BSTs (FHQ-Treap / Splay)', desc: 'Support dynamic insert, erase, range reversal, and order statistics' },
        { name: 'Li Chao Tree / Segment Tree Merging / Link-Cut Tree', desc: 'Advanced tools for dynamic connectivity and convex hull maintenance' },
      ],
      problemTag: 'Advanced Data Structures',
    },
  },
  graph: {
    zh: {
      primaryLabel: 'Tarjan · 网络流',
      secondaryLabel: '二分图 · 费用流 · 虚树 …',
      shortTopics: 'Tarjan · 二分图 · 网络流 …',
      title: '图论专题 · 进阶延伸',
      lead: '最短路、生成树与 LCA 之外，图论还会拓展到连通性分解、匹配建模与网络流优化。',
      directions: [
        { name: 'Tarjan 连通性（SCC / 割点 / 缩点）', desc: '将任意有向图缩成 DAG，打通图论与 DP 的桥梁' },
        { name: '二分图匹配与 KM 算法', desc: '处理资源分配、棋盘覆盖与最小点覆盖问题' },
        { name: '网络流（Dinic 最大流 / 费用流）', desc: '强大的组合优化建模工具，解决最小割与多约束调度' },
        { name: '点分治、虚树与 2-SAT', desc: '树上大规模路径统计与布尔约束求解' },
      ],
      problemTag: '网络流 / 图论',
    },
    en: {
      primaryLabel: 'Tarjan · Network Flow',
      secondaryLabel: 'Bipartite · Min-Cost Flow · Virtual Tree …',
      shortTopics: 'Tarjan · Bipartite · Network Flow …',
      title: 'Graph Theory · Beyond',
      lead: 'Beyond shortest paths, MST, and LCA, graph theory expands into connectivity decomposition, matching, and network flow modeling.',
      directions: [
        { name: 'Tarjan Connectivity (SCC / Bridges / Condensation)', desc: 'Compress any directed graph into a DAG to unlock topological DP' },
        { name: 'Bipartite Matching & Kuhn-Munkres', desc: 'Solve assignment, grid covering, and minimum vertex cover problems' },
        { name: 'Network Flow (Dinic Max-Flow / Min-Cost Flow)', desc: 'Model complex combinatorial optimization, min-cut, and scheduling tasks' },
        { name: 'Centroid Decomposition, Virtual Trees & 2-SAT', desc: 'Handle large-scale tree path statistics and boolean satisfiability' },
      ],
      problemTag: 'Network Flow / Graph',
    },
  },
  dp: {
    zh: {
      primaryLabel: '数位 DP · 斜率优化',
      secondaryLabel: '轮廓线 DP · 期望 DP · A* …',
      shortTopics: '数位 DP · 斜率优化 · 轮廓线 DP …',
      title: '搜索与 DP · 进阶延伸',
      lead: '区间、树形与状压 DP 之后，可进一步钻研高阶状态设计与转移复杂度优化。',
      directions: [
        { name: '数位 DP 与期望 DP', desc: '在超大数字区间或随机过程上精确计数与求期望' },
        { name: '斜率优化 / 四边形不等式 / 决策单调性', desc: '把 O(n²) 转移降维到 O(n log n) 甚至 O(n)' },
        { name: '插头 / 轮廓线 DP 与动态 DP', desc: '结合矩阵乘法与线段树，支持带修改的树上 DP' },
        { name: 'A* / IDA* 启发式搜索与折半搜索', desc: '在庞大状态空间中精准剪枝寻路' },
      ],
      problemTag: 'DP 优化',
    },
    en: {
      primaryLabel: 'Digit DP · Convex Hull Trick',
      secondaryLabel: 'Broken Profile DP · Expected DP · A* …',
      shortTopics: 'Digit DP · CHT · Profile DP …',
      title: 'Search & DP · Beyond',
      lead: 'After interval, tree, and bitmask DP, dive into advanced state modeling and transition optimizations.',
      directions: [
        { name: 'Digit DP & Probability / Expected-Value DP', desc: 'Count numbers over huge ranges and compute expectations on stochastic transitions' },
        { name: 'Convex Hull Trick / Knuth / Divide & Conquer DP Opt', desc: 'Reduce O(n²) transitions down to O(n log n) or O(n)' },
        { name: 'Broken Profile DP & Dynamic DP', desc: 'Combine matrix multiplication and segment trees for point-update tree DP' },
        { name: 'A* / IDA* & Meet-in-the-Middle', desc: 'Prune massive search spaces with admissible heuristics' },
      ],
      problemTag: 'DP Optimization',
    },
  },
  math: {
    zh: {
      primaryLabel: '莫比乌斯反演 · FFT/NTT',
      secondaryLabel: '线性基 · 计算几何 · 生成函数 …',
      shortTopics: '莫比乌斯反演 · FFT/NTT · 线性基 …',
      title: '数学与数论 · 进阶延伸',
      lead: '扩欧与基础博弈之后，竞赛数学还会拓展到数论反演、多项式卷积、线性代数与计算几何。',
      directions: [
        { name: '欧拉函数、数论分块与莫比乌斯反演', desc: '解决复杂 gcd 计数与积性函数前缀和（杜教筛 / Min_25）' },
        { name: '高斯消元、线性基与矩阵树定理', desc: '线性代数工具在异或最值、方程组与生成树计数中的应用' },
        { name: '多项式全家桶（FFT / NTT）与生成函数', desc: '以 O(n log n) 完成卷积加速，连接组合计数与代数' },
        { name: '计算几何（凸包 / 旋转卡壳 / 半平面交）', desc: '处理平面点集、多边形交集与空间边界问题' },
      ],
      problemTag: '高阶数论 / 多项式',
    },
    en: {
      primaryLabel: 'Möbius Inversion · FFT/NTT',
      secondaryLabel: 'Linear Basis · Geometry · GF …',
      shortTopics: 'Möbius Inversion · FFT/NTT · Linear Basis …',
      title: 'Math & Number Theory · Beyond',
      lead: 'Beyond exgcd and basic game theory, competitive math extends into number-theoretic inversion, polynomial convolution, linear algebra, and geometry.',
      directions: [
        { name: 'Totient, Floor-Sum Blocks & Möbius Inversion', desc: 'Solve GCD counting and multiplicative prefix sums (Du’s / Min_25 sieve)' },
        { name: 'Gaussian Elimination, XOR Linear Basis & Matrix-Tree', desc: 'Apply linear algebra to XOR extrema, linear systems, and spanning tree counting' },
        { name: 'Polynomials (FFT / NTT) & Generating Functions', desc: 'Accelerate convolutions to O(n log n) bridging combinatorics and algebra' },
        { name: 'Computational Geometry (Convex Hull / Rotating Calipers)', desc: 'Solve planar point sets, polygon intersections, and half-plane bounds' },
      ],
      problemTag: 'Number Theory / Polynomials',
    },
  },
};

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

export function getNodeVisualStatus(node, doneNodeIdSet) {
  if (!node) return 'locked';
  if (node.userStatus === 'done') return 'done';
  if (node.userStatus === 'doing') return 'doing';
  if (typeof node.unlocked === 'boolean') {
    return node.unlocked ? 'unlocked' : 'locked';
  }
  const prereqs = node.prerequisiteIds || [];
  if (prereqs.length === 0) return 'unlocked';
  if (doneNodeIdSet && prereqs.every((id) => doneNodeIdSet.has(id))) {
    return 'unlocked';
  }
  return 'locked';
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

export function buildSkillTreeLayout(stages, isEnglish = false) {
  const safeStages = Array.isArray(stages) ? stages : [];
  if (safeStages.length === 0) {
    return {
      canvasWidth: 1120,
      canvasHeight: 320,
      hasRootStage: false,
      rootStage: null,
      branchStages: [],
      laneBackdrops: [],
      laneLabels: [],
      positionedNodes: [],
      nodeById: {},
      edges: [],
      horizonRays: [],
      frontierNodes: [],
      frontierByParentId: {},
    };
  }

  const candidateRootStage =
    safeStages.find((s) => String(s.code || '').trim().toLowerCase() === 'root') || null;
  const rootStage =
    candidateRootStage && Array.isArray(candidateRootStage.nodes) && candidateRootStage.nodes.length > 0
      ? candidateRootStage
      : null;
  const branchStages = candidateRootStage
    ? safeStages.filter((s) => s.id !== candidateRootStage.id)
    : safeStages.slice();

  const laneCount = Math.max(1, branchStages.length);
  let canvasWidth = Math.max(1120, PAD_X * 2 + laneCount * LANE_STEP - 30);

  // Build global node map & downstream child index
  const rawNodeById = {};
  const allNodes = [];
  safeStages.forEach((stage) => {
    (stage.nodes || []).forEach((node) => {
      rawNodeById[node.id] = { node, stage };
      allNodes.push({ node, stage });
    });
  });

  const childrenById = {};
  allNodes.forEach(({ node }) => {
    (node.prerequisiteIds || []).forEach((pid) => {
      if (!childrenById[pid]) childrenById[pid] = [];
      childrenById[pid].push(node.id);
    });
  });

  const doneNodeIdSet = new Set();
  allNodes.forEach(({ node }) => {
    if (node.userStatus === 'done') doneNodeIdSet.add(node.id);
  });

  const positionedNodes = [];
  const nodeById = {};
  const registerNode = (node, stage, pos) => {
    const visualStatus = getNodeVisualStatus(node, doneNodeIdSet);
    const entry = {
      ...node,
      stageId: stage.id,
      stageCode: stage.code,
      stageTitle: stage.title,
      stageKey: String(stage.id),
      visualStatus,
      x: pos.x,
      y: pos.y,
      w: pos.w || NODE_W,
      h: pos.h || NODE_H,
      isSide: Boolean(pos.isSide),
      tier: pos.tier,
      laneIndex: pos.laneIndex != null ? pos.laneIndex : -1,
    };
    positionedNodes.push(entry);
    nodeById[entry.id] = entry;
  };

  // 1. Classify Root Stage rows & compute final canvasWidth BEFORE lane X positioning
  let rootLayout = null;
  if (rootStage) {
    const rootNodes = rootStage.nodes || [];
    const rootIdSet = new Set(rootNodes.map((n) => n.id));
    const rootDepth = {};
    const calcDepth = (id, stack) => {
      if (rootDepth[id] != null) return rootDepth[id];
      const info = rawNodeById[id];
      if (!info) return 0;
      const inRootPrereqs = (info.node.prerequisiteIds || []).filter((pid) => rootIdSet.has(pid));
      if (inRootPrereqs.length === 0) {
        rootDepth[id] = 0;
        return 0;
      }
      let maxD = 0;
      inRootPrereqs.forEach((pid) => {
        if (!stack.has(pid)) {
          stack.add(pid);
          maxD = Math.max(maxD, calcDepth(pid, stack) + 1);
          stack.delete(pid);
        }
      });
      rootDepth[id] = maxD;
      return maxD;
    };
    rootNodes.forEach((n) => calcDepth(n.id, new Set([n.id])));

    const tier0 = [];
    const tier1 = [];
    const sideAttached = {};
    const extraRows = [];

    rootNodes.forEach((n) => {
      const d = rootDepth[n.id] || 0;
      if (d === 0) {
        tier0.push(n);
      } else if (d === 1) {
        tier1.push(n);
      } else {
        const inRootPrereqs = (n.prerequisiteIds || []).filter((pid) => rootIdSet.has(pid));
        const hasChildren = (childrenById[n.id] || []).length > 0;
        const singleParent = inRootPrereqs.length === 1 ? inRootPrereqs[0] : null;
        if (
          d === 2 &&
          singleParent != null &&
          rootDepth[singleParent] === 1 &&
          !hasChildren &&
          !sideAttached[singleParent]
        ) {
          sideAttached[singleParent] = n;
        } else {
          extraRows.push(n);
        }
      }
    });

    if (tier0.length > 1) {
      const minTier0 = PAD_X * 2 + tier0.length * NODE_W + (tier0.length - 1) * 36;
      if (minTier0 > canvasWidth) canvasWidth = minTier0;
    }
    if (tier1.length > 0) {
      const groupWidths = tier1.map((n) =>
        sideAttached[n.id] ? NODE_W + SIDE_GAP + SIDE_W : NODE_W
      );
      const minTier1 =
        PAD_X * 2 +
        groupWidths.reduce((a, b) => a + b, 0) +
        Math.max(0, tier1.length - 1) * 28;
      if (minTier1 > canvasWidth) canvasWidth = minTier1;
    }
    if (extraRows.length > 0) {
      const minExtra = PAD_X * 2 + extraRows.length * NODE_W + (extraRows.length - 1) * 30;
      if (minExtra > canvasWidth) canvasWidth = minExtra;
    }
    rootLayout = { tier0, tier1, sideAttached, extraRows };
  }

  // Compute centered lane X positions using finalized canvasWidth
  const totalLanesWidth = branchStages.length * LANE_STEP - 30;
  const laneStartX =
    branchStages.length === 5 && canvasWidth === 1120
      ? PAD_X
      : Math.max(PAD_X, Math.round((canvasWidth - totalLanesWidth) / 2));
  const laneXs = branchStages.map((_, i) => laneStartX + i * LANE_STEP);

  // Position Root Stage nodes
  let branchTop = 76;
  if (rootStage && rootLayout) {
    const { tier0, tier1, sideAttached, extraRows } = rootLayout;

    // Place Tier 0
    if (tier0.length === 1) {
      const centerX =
        branchStages.length === 5 && laneXs.length === 5
          ? laneXs[2]
          : Math.round((canvasWidth - NODE_W) / 2);
      registerNode(tier0[0], rootStage, { x: centerX, y: 18, w: NODE_W, h: NODE_H, tier: 0 });
    } else if (tier0.length > 1) {
      const gap = 36;
      const totalW = tier0.length * NODE_W + (tier0.length - 1) * gap;
      const startX = Math.max(PAD_X, Math.round((canvasWidth - totalW) / 2));
      tier0.forEach((n, idx) => {
        registerNode(n, rootStage, {
          x: startX + idx * (NODE_W + gap),
          y: 18,
          w: NODE_W,
          h: NODE_H,
          tier: 0,
        });
      });
    }

    // Place Tier 1 (+ attached companion side-nodes)
    if (tier1.length > 0) {
      const exactPrototypeCase =
        tier1.length === 3 &&
        canvasWidth === 1120 &&
        !sideAttached[tier1[0].id] &&
        Boolean(sideAttached[tier1[1].id]) &&
        !sideAttached[tier1[2].id];

      if (exactPrototypeCase) {
        registerNode(tier1[0], rootStage, { x: 48, y: 130, w: NODE_W, h: NODE_H, tier: 1 });
        registerNode(tier1[1], rootStage, { x: 356, y: 130, w: NODE_W, h: NODE_H, tier: 1 });
        registerNode(sideAttached[tier1[1].id], rootStage, {
          x: 584,
          y: 134,
          w: SIDE_W,
          h: SIDE_H,
          isSide: true,
          tier: 1,
        });
        registerNode(tier1[2], rootStage, { x: 872, y: 130, w: NODE_W, h: NODE_H, tier: 1 });
      } else {
        const groupWidths = tier1.map((n) =>
          sideAttached[n.id] ? NODE_W + SIDE_GAP + SIDE_W : NODE_W
        );
        const sumW = groupWidths.reduce((a, b) => a + b, 0);
        const avail = canvasWidth - PAD_X * 2;
        const gap =
          tier1.length > 1
            ? Math.max(28, Math.min(120, Math.floor((avail - sumW) / (tier1.length - 1))))
            : 0;
        const totalW = sumW + gap * Math.max(0, tier1.length - 1);
        let curX = Math.max(PAD_X, Math.round((canvasWidth - totalW) / 2));
        tier1.forEach((n, idx) => {
          registerNode(n, rootStage, { x: curX, y: 130, w: NODE_W, h: NODE_H, tier: 1 });
          if (sideAttached[n.id]) {
            registerNode(sideAttached[n.id], rootStage, {
              x: curX + NODE_W + SIDE_GAP,
              y: 134,
              w: SIDE_W,
              h: SIDE_H,
              isSide: true,
              tier: 1,
            });
          }
          curX += groupWidths[idx] + gap;
        });
      }
      branchTop = 294;
    } else if (tier0.length > 0) {
      branchTop = 182;
    }

    // Place any extra deeper root nodes cleanly if admin added them
    if (extraRows.length > 0) {
      const gap = 30;
      const totalW = extraRows.length * NODE_W + (extraRows.length - 1) * gap;
      const startX = Math.max(PAD_X, Math.round((canvasWidth - totalW) / 2));
      const yExtra = branchTop - 52;
      extraRows.forEach((n, idx) => {
        registerNode(n, rootStage, {
          x: startX + idx * (NODE_W + gap),
          y: yExtra,
          w: NODE_W,
          h: NODE_H,
          tier: 2,
        });
      });
      branchTop += 116;
    }
  }

  // 2. Position Branch Stages (vertical lanes)
  const laneBackdropTop = branchTop - 62;
  const laneLabelTop = branchTop - 46;
  let maxBranchRows = 0;

  branchStages.forEach((stage, laneIdx) => {
    const stageNodes = stage.nodes || [];
    if (stageNodes.length > maxBranchRows) {
      maxBranchRows = stageNodes.length;
    }
    const lx = laneXs[laneIdx];
    stageNodes.forEach((node, rowIdx) => {
      registerNode(node, stage, {
        x: lx,
        y: branchTop + rowIdx * ROW_STEP,
        w: NODE_W,
        h: NODE_H,
        tier: 2 + rowIdx,
        laneIndex: laneIdx,
      });
    });
  });

  const effectiveRows = Math.max(1, maxBranchRows);
  const showFrontiers = Boolean(rootStage) && branchStages.some((s) => (s.nodes || []).length > 0);
  const yFrontierTop = branchTop + (effectiveRows - 1) * ROW_STEP + NODE_H + 62;
  const yFrontierBot = yFrontierTop + FRONTIER_H;
  const laneBackdropHeight = showFrontiers
    ? yFrontierTop - laneBackdropTop + 32
    : effectiveRows * ROW_STEP + 60;
  const canvasHeight = showFrontiers
    ? yFrontierBot + 40
    : branchTop + effectiveRows * ROW_STEP + 24;

  const laneBackdrops = branchStages.map((stage, idx) => ({
    stageId: stage.id,
    stageKey: String(stage.id),
    left: laneXs[idx] - 9,
    top: laneBackdropTop,
    height: laneBackdropHeight,
  }));

  const laneLabels = branchStages.map((stage, idx) => ({
    stageId: stage.id,
    stageKey: String(stage.id),
    left: laneXs[idx],
    top: laneLabelTop,
    text: stage.title,
  }));

  // 3. Build SVG Edges
  const edges = [];
  positionedNodes.forEach((child) => {
    (child.prerequisiteIds || []).forEach((pid) => {
      const parent = nodeById[pid];
      if (!parent) return;

      let d;
      const inBranchLanes = parent.laneIndex >= 0 && child.laneIndex >= 0;
      const laneDiff = inBranchLanes ? Math.abs(child.laneIndex - parent.laneIndex) : 0;
      const dy = child.y - parent.y;

      if (child.isSide && Math.abs(parent.y - (child.y - 4)) <= 8 && child.x > parent.x) {
        const x1 = parent.x + parent.w;
        const y1 = parent.y + parent.h / 2;
        const x2 = child.x;
        const y2 = child.y + child.h / 2;
        d = `M ${x1} ${y1} L ${x2} ${y2}`;
      } else if (inBranchLanes && laneDiff === 0 && Math.abs(dy) > ROW_STEP) {
        // 同列跨多行：沿卡片右侧泳道间隙绕行，避免直线穿过中间行卡片
        const xSide = parent.x + parent.w;
        const gutterX = xSide + 14;
        const y1 = parent.y + Math.round(parent.h * 0.5);
        const y2 = child.y + Math.round(child.h * 0.5);
        const step = y2 >= y1 ? 16 : -16;
        d = `M ${xSide} ${y1} Q ${gutterX} ${y1}, ${gutterX} ${y1 + step} L ${gutterX} ${y2 - step} Q ${gutterX} ${y2}, ${xSide} ${y2}`;
      } else if (inBranchLanes && laneDiff === 1 && dy > ROW_STEP) {
        // 相邻列跨多行（如 6 -> 12）：沿两列之间的无遮挡纵向间隙走线，避免被中间行卡片遮挡
        const leftToRight = parent.x < child.x;
        const x1 = leftToRight ? parent.x + parent.w : parent.x;
        const y1 = parent.y + Math.round(parent.h * 0.65);
        const x2 = leftToRight ? child.x : child.x + child.w;
        const y2 = child.y + Math.round(child.h * 0.35);
        const gutterX = Math.round((x1 + x2) / 2);
        d = `M ${x1} ${y1} Q ${gutterX} ${y1}, ${gutterX} ${y1 + 18} L ${gutterX} ${y2 - 18} Q ${gutterX} ${y2}, ${x2} ${y2}`;
      } else if (inBranchLanes && laneDiff > 1 && dy > ROW_STEP) {
        // 非相邻列跨多行：沿父列侧边纵向通道下探至目标行上方空白走廊，再横向汇入目标顶部
        const leftToRight = parent.x < child.x;
        const x1 = leftToRight ? parent.x + parent.w : parent.x;
        const y1 = parent.y + Math.round(parent.h * 0.65);
        const gutterX = leftToRight ? x1 + 15 : x1 - 15;
        const corridorY = child.y - 22;
        const x2 = child.x + child.w / 2;
        const stepX = leftToRight ? 16 : -16;
        d = `M ${x1} ${y1} Q ${gutterX} ${y1}, ${gutterX} ${y1 + 16} L ${gutterX} ${corridorY - 14} Q ${gutterX} ${corridorY}, ${gutterX + stepX} ${corridorY} L ${x2 - stepX} ${corridorY} Q ${x2} ${corridorY}, ${x2} ${child.y}`;
      } else if (parent.y + parent.h <= child.y) {
        const x1 = parent.x + parent.w / 2;
        const y1 = parent.y + parent.h;
        const x2 = child.x + child.w / 2;
        const y2 = child.y;
        const midY = (y1 + y2) / 2;
        d = `M ${x1} ${y1} C ${x1} ${midY}, ${x2} ${midY}, ${x2} ${y2}`;
      } else if (Math.abs(parent.y - child.y) < parent.h) {
        const leftToRight = parent.x < child.x;
        const x1 = leftToRight ? parent.x + parent.w : parent.x;
        const y1 = parent.y + parent.h / 2;
        const x2 = leftToRight ? child.x : child.x + child.w;
        const y2 = child.y + child.h / 2;
        const midX = (x1 + x2) / 2;
        d = `M ${x1} ${y1} C ${midX} ${y1}, ${midX} ${y2}, ${x2} ${y2}`;
      } else {
        const x1 = parent.x + parent.w / 2;
        const y1 = parent.y;
        const x2 = child.x + child.w / 2;
        const y2 = child.y + child.h;
        const midY = (y1 + y2) / 2;
        d = `M ${x1} ${y1} C ${x1} ${midY}, ${x2} ${midY}, ${x2} ${y2}`;
      }

      let statusClass = 'edge-locked';
      let baseMarker = 'url(#arrow-locked)';
      if (parent.visualStatus === 'done' && child.visualStatus === 'done') {
        statusClass = 'edge-done';
        baseMarker = 'url(#arrow-done)';
      } else if (parent.visualStatus === 'done') {
        statusClass = 'edge-unlocked';
        baseMarker = 'url(#arrow-unlocked)';
      }

      edges.push({
        key: `${parent.id}->${child.id}`,
        fromId: parent.id,
        toId: child.id,
        d,
        statusClass,
        baseMarker,
      });
    });
  });

  // 4. Build bottom dashed extension nodes & fading dashed continuation rays
  const horizonRays = [];
  const frontierNodes = [];
  const frontierByParentId = {};

  if (showFrontiers) {
    branchStages.forEach((stage, laneIdx) => {
      const stageNodes = stage.nodes || [];
      if (stageNodes.length === 0) return;
      const lastRawNode = stageNodes[stageNodes.length - 1];
      const parentPos = nodeById[lastRawNode.id];
      if (!parentPos) return;

      const frontierMeta = getFrontierForStage(stage, isEnglish);
      if (!frontierMeta) return;

      const cx = parentPos.x + parentPos.w / 2;
      const yStart = parentPos.y + parentPos.h;
      const isLit = parentPos.visualStatus === 'done';
      const isActive = parentPos.visualStatus === 'doing' || parentPos.visualStatus === 'unlocked';
      const gradId = isLit
        ? 'url(#ray-grad-done)'
        : isActive
          ? 'url(#ray-grad-active)'
          : 'url(#ray-grad-muted)';
      const fanGradId = isLit ? 'url(#ray-fan-done)' : 'url(#ray-fan-blue)';
      const tailGradId = isLit ? 'url(#tail-grad-done)' : 'url(#tail-grad-blue)';

      const frontierEntry = {
        id: `frontier-${stage.id}`,
        stageId: stage.id,
        stageKey: String(stage.id),
        parentId: parentPos.id,
        parentTitle: parentPos.title,
        parentDone: isLit,
        laneIndex: laneIdx,
        x: parentPos.x,
        y: yFrontierTop,
        w: NODE_W,
        h: FRONTIER_H,
        ...frontierMeta,
      };
      frontierNodes.push(frontierEntry);
      frontierByParentId[parentPos.id] = frontierEntry;

      const fanCtrlY = yStart + Math.round((yFrontierTop - yStart) * 0.58);
      horizonRays.push(
        {
          key: `ray-main-${stage.id}`,
          parentId: parentPos.id,
          stageKey: String(stage.id),
          kind: 'horizon-ray-main',
          isLit,
          stroke: gradId,
          d: `M ${cx} ${yStart} L ${cx} ${yFrontierTop}`,
        },
        {
          key: `ray-fan-l-${stage.id}`,
          parentId: parentPos.id,
          stageKey: String(stage.id),
          kind: 'horizon-ray-fan',
          isLit,
          stroke: fanGradId,
          d: `M ${cx} ${yStart + 4} C ${cx} ${fanCtrlY}, ${cx - 44} ${fanCtrlY}, ${cx - 58} ${yFrontierTop}`,
        },
        {
          key: `ray-fan-r-${stage.id}`,
          parentId: parentPos.id,
          stageKey: String(stage.id),
          kind: 'horizon-ray-fan',
          isLit,
          stroke: fanGradId,
          d: `M ${cx} ${yStart + 4} C ${cx} ${fanCtrlY}, ${cx + 44} ${fanCtrlY}, ${cx + 58} ${yFrontierTop}`,
        },
        {
          key: `ray-tail-c-${stage.id}`,
          parentId: parentPos.id,
          stageKey: String(stage.id),
          kind: 'horizon-ray-tail',
          isLit,
          stroke: tailGradId,
          d: `M ${cx} ${yFrontierBot} L ${cx} ${yFrontierBot + 32}`,
        },
        {
          key: `ray-tail-l-${stage.id}`,
          parentId: parentPos.id,
          stageKey: String(stage.id),
          kind: 'horizon-ray-tail',
          isLit,
          stroke: tailGradId,
          d: `M ${cx - 44} ${yFrontierBot} L ${cx - 56} ${yFrontierBot + 24}`,
        },
        {
          key: `ray-tail-r-${stage.id}`,
          parentId: parentPos.id,
          stageKey: String(stage.id),
          kind: 'horizon-ray-tail',
          isLit,
          stroke: tailGradId,
          d: `M ${cx + 44} ${yFrontierBot} L ${cx + 56} ${yFrontierBot + 24}`,
        }
      );
    });
  }

  return {
    canvasWidth,
    canvasHeight,
    hasRootStage: Boolean(rootStage),
    rootStage,
    branchStages,
    laneBackdrops,
    laneLabels,
    positionedNodes,
    nodeById,
    edges,
    horizonRays,
    frontierNodes,
    frontierByParentId,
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

export function computeAncestorPrereqs(hoveredId, nodeById) {
  const nodes = new Set();
  const edges = new Set();
  if (hoveredId == null) return { nodes, edges };
  const hovered = nodeById[hoveredId];
  if (!hovered || hovered.visualStatus !== 'locked') {
    return { nodes, edges };
  }
  const visited = new Set([hoveredId]);
  const dfs = (curId) => {
    const cur = nodeById[curId];
    if (!cur) return;
    (cur.prerequisiteIds || []).forEach((pid) => {
      const parent = nodeById[pid];
      if (!parent) return;
      edges.add(`${pid}->${curId}`);
      if (!nodes.has(pid)) {
        nodes.add(pid);
        if (parent.visualStatus !== 'done' && !visited.has(pid)) {
          visited.add(pid);
          dfs(pid);
        }
      }
    });
  };
  dfs(hoveredId);
  return { nodes, edges };
}
