<template>
  <div class="guide-page" v-loading="loading">
    <!-- 1. 单卡聚焦 Hero -->
    <el-card class="guide-card hero-card" shadow="never">
      <div class="hero-layout">
        <div class="hero-main">
          <div class="hero-meta">
            <el-tag size="mini" effect="light">{{ websiteConfig.shortName || 'OJ' }} 学习</el-tag>
            <span v-if="guide.authenticated" class="muted-text">
              累计 AC {{ guide.totalAcCount }} 题
            </span>
          </div>
          <h1 class="hero-heading">{{ heroTitle }}</h1>
          <p class="hero-sub">{{ heroSubtitle }}</p>
          <div class="slim-progress-wrap" v-if="guide.pathTotalCount > 0 || guide.totalNodeCount > 0">
            <div class="slim-progress-track">
              <div
                class="slim-progress-fill"
                :class="{ 'is-done': overallPct >= 75 }"
                :style="{ width: overallPct + '%' }"
              ></div>
            </div>
            <span class="muted-text nowrap">
              <template v-if="guide.pathTotalCount > 0">
                路线完成 {{ guide.pathSolvedCount }}/{{ guide.pathTotalCount }} 题 ({{ overallPct }}%)
              </template>
              <template v-else>
                已通关 {{ guide.doneNodeCount }}/{{ guide.totalNodeCount }} 个节点 ({{ overallPct }}%)
              </template>
            </span>
          </div>
        </div>

        <div class="hero-actions">
          <div class="hero-prefs">
            <el-select
              v-model="selectedGoal"
              size="mini"
              style="width: 136px"
              @change="handleGoalChange"
            >
              <el-option label="目标：零基础入门" value="starter"></el-option>
              <el-option label="目标：课程算法基础" value="algo"></el-option>
              <el-option label="目标：竞赛进阶冲刺" value="contest"></el-option>
            </el-select>
            <el-select
              v-model="selectedLang"
              size="mini"
              style="width: 108px"
              @change="handleLangChange"
            >
              <el-option label="语言：C++" value="cpp"></el-option>
              <el-option label="语言：Python" value="python"></el-option>
              <el-option label="语言：Java" value="java"></el-option>
            </el-select>
          </div>

          <el-button
            type="primary"
            size="medium"
            @click="handleHeroPrimaryAction"
          >
            {{ heroPrimaryBtnText }}
          </el-button>
          <a
            v-if="guide.nextAction && guide.nextAction.nodeId"
            class="hero-locate-link"
            @click="locateNode(guide.nextAction.nodeId)"
          >
            在下方路线图定位该节点
          </a>
        </div>
      </div>
    </el-card>

    <!-- 2. 单行 4 步新手起航条（按真实过题进度自动隐藏） -->
    <el-card
      v-if="shouldShowOnboarding"
      class="guide-card onboard-card"
      shadow="never"
    >
      <div class="stepper-row">
        <div
          v-for="(step, idx) in onboardingSteps"
          :key="step.key"
          class="stepper-item"
          :class="{
            'is-done': step.done,
            'is-current': idx === currentOnboardingIdx
          }"
        >
          <span class="stepper-num">{{ step.done ? '✓' : idx + 1 }}</span>
          <span class="stepper-label">{{ step.label }}</span>
          <span v-if="idx < onboardingSteps.length - 1" class="stepper-line"></span>
        </div>
      </div>

      <div class="onboard-focus-bar" v-if="currentOnboardingStep">
        <div class="onboard-focus-text">
          <el-tag size="mini" style="margin-right: 8px">第 {{ currentOnboardingIdx + 1 }} 步</el-tag>
          <span>{{ currentOnboardingStep.tip }}</span>
        </div>
        <el-button
          type="primary"
          size="small"
          @click="handleOnboardingAction(currentOnboardingStep.key)"
        >
          {{ currentOnboardingStep.btn }}
        </el-button>
      </div>
    </el-card>

    <!-- 3. 阶梯式学习路线图（默认单阶段聚焦，降低视觉压力） -->
    <el-card class="guide-card" shadow="never" :body-style="{ padding: 0 }">
      <div class="section-header">
        <h2 class="section-title">
          <span class="accent-bar"></span>
          学习路线图
        </h2>
        <div class="section-header-right">
          <span class="muted-text">
            已通关 {{ guide.doneNodeCount }}/{{ guide.totalNodeCount }} 个节点 · 点击卡片查看题目与模板
          </span>
          <el-button
            v-if="guide.stages.length > 1"
            type="text"
            size="mini"
            @click="showAllStages = !showAllStages"
          >
            {{ showAllStages ? '收起为单阶段视图' : '查看全部阶段' }}
          </el-button>
        </div>
      </div>

      <div v-if="guide.stages.length === 0" class="empty-wrap">
        <el-empty description="暂未配置学习路线，管理员可在后台「训练管理 → 学习管理」中添加阶段与节点"></el-empty>
      </div>

      <template v-else>
        <!-- 阶段切换条 -->
        <div
          v-if="!showAllStages"
          class="stage-tabs"
          :style="{ gridTemplateColumns: `repeat(${Math.min(guide.stages.length, 4)}, minmax(0, 1fr))` }"
        >
          <div
            v-for="stage in guide.stages"
            :key="stage.id"
            class="stage-tab"
            :class="{ 'is-active': stage.id === activeStageId }"
            @click="selectStage(stage.id)"
          >
            <div class="stage-tab-top">
              <span>{{ stage.code }}</span>
              <span :style="{ color: stage.allDone ? '#19be6b' : '#909399' }">
                {{ stage.allDone ? '✓ 已通关' : formatStageProgress(stage) }}
              </span>
            </div>
            <div class="stage-tab-name">{{ stage.title }}</div>
          </div>
        </div>

        <!-- 节点卡片网格 -->
        <div class="card-pad">
          <div
            v-for="(stage, sIdx) in visibleStages"
            :key="stage.id"
            :class="{ 'stage-block-gap': sIdx > 0 }"
          >
            <div class="stage-caption">
              <strong v-if="showAllStages" class="stage-caption-title">
                {{ stage.code }} · {{ stage.title }}
              </strong>
              <span class="muted-text">{{ stage.subtitle }}</span>
            </div>

            <div v-if="!stage.nodes || stage.nodes.length === 0" class="muted-text" style="padding: 8px 0">
              该阶段暂未添加知识节点
            </div>

            <div v-else class="nodes-grid">
              <div
                v-for="node in stage.nodes"
                :key="node.id"
                :ref="'nodeCard_' + node.id"
                class="clean-node-card"
                :class="{ 'is-highlighted': highlightedNodeId === node.id }"
                @click="openNodeDrawer(node)"
              >
                <div>
                  <div class="node-card-top">
                    <h3 class="clean-node-title">{{ node.title }}</h3>
                    <div class="node-badges">
                      <el-tag
                        v-if="node.weakHint"
                        size="mini"
                        type="warning"
                        effect="light"
                      >
                        建议巩固
                      </el-tag>
                      <el-tag
                        v-if="node.masteredByTags"
                        size="mini"
                        type="success"
                        effect="plain"
                      >
                        标签已掌握
                      </el-tag>
                      <el-tag
                        size="mini"
                        :type="nodeStatusTagType(node.userStatus)"
                        effect="light"
                      >
                        {{ nodeStatusText(node.userStatus) }}
                      </el-tag>
                    </div>
                  </div>
                  <p class="clean-node-brief">{{ node.brief || '点击查看学习要点、模板与推荐题目' }}</p>
                </div>

                <div class="node-progress-row">
                  <div class="slim-progress-track">
                    <div
                      class="slim-progress-fill"
                      :class="{ 'is-done': node.userStatus === 'done' }"
                      :style="{ width: (node.progress || 0) + '%' }"
                    ></div>
                  </div>
                  <span class="node-count-text">
                    <template v-if="node.totalCount > 0">
                      {{ node.acCount }}/{{ node.totalCount }} 题
                    </template>
                    <template v-else-if="node.tagMasteryTarget > 0">
                      标签 {{ node.tagAcCount }}/{{ node.tagMasteryTarget }}
                    </template>
                    <template v-else>
                      待绑定题目
                    </template>
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>
      </template>
    </el-card>

    <!-- 4. 常用帮助与速查（默认折叠，按需展开） -->
    <el-card class="guide-card" shadow="never" :body-style="{ padding: 0 }" ref="toolboxCard">
      <div class="section-header">
        <h2 class="section-title">
          <span class="accent-bar"></span>
          常用帮助与速查
        </h2>
        <span class="muted-text">点击下方卡片按需展开</span>
      </div>
      <div class="card-pad">
        <div class="tool-tiles">
          <div
            v-for="tile in toolTiles"
            :key="tile.key"
            class="tool-tile"
            :class="{ 'is-open': openToolKey === tile.key }"
            @click="toggleTool(tile.key)"
          >
            <div>
              <div class="tool-tile-title">{{ tile.title }}</div>
              <div class="tool-tile-sub">{{ tile.sub }}</div>
            </div>
            <i :class="openToolKey === tile.key ? 'el-icon-arrow-up' : 'el-icon-arrow-down'" class="tool-arrow"></i>
          </div>
        </div>

        <!-- 展开区：评测排错 -->
        <div v-if="openToolKey === 'judge'" class="tool-panel">
          <div class="status-pills">
            <span
              v-for="item in judgeStatuses"
              :key="item.code"
              class="el-tag el-tag--small status-pill-item"
              :class="selectedJudgeCode === item.code ? item.cls : 'el-tag--info'"
              @click="selectedJudgeCode = item.code"
            >
              {{ item.code }}
            </span>
          </div>
          <div class="judge-detail-box" v-if="activeJudgeInfo">
            <div class="judge-detail-head">
              <span class="el-tag el-tag--small" :class="activeJudgeInfo.cls">
                {{ activeJudgeInfo.code }} · {{ activeJudgeInfo.name }}
              </span>
              <strong>{{ activeJudgeInfo.meaning }}</strong>
            </div>
            <div class="judge-detail-tip">排查建议：{{ activeJudgeInfo.tip }}</div>
          </div>
        </div>

        <!-- 展开区：多组 I/O 模板 -->
        <div v-else-if="openToolKey === 'io'" class="tool-panel">
          <div class="io-toolbar">
            <div>
              <el-button
                v-for="(item, key) in ioTemplates"
                :key="key"
                size="mini"
                :type="selectedIoScenario === key ? 'primary' : ''"
                @click="selectedIoScenario = key"
              >
                {{ item.label }}
              </el-button>
            </div>
            <el-button size="mini" icon="el-icon-document-copy" @click="copyText(currentIoCode)">
              复制 {{ langDisplayName }} 模板
            </el-button>
          </div>
          <pre class="code-box"><code>{{ currentIoCode }}</code></pre>
        </div>

        <!-- 展开区：ACM 与 OI 赛制 -->
        <div v-else-if="openToolKey === 'rules'" class="tool-panel rules-grid">
          <div class="rule-card rule-acm">
            <div class="rule-title">ACM 赛制（校赛 / ICPC / CCPC）</div>
            <p class="rule-body">
              全部测试点通过才计 AC；按通过题数降序、罚时升序排名（非 CE 错误提交在 AC 后追加 20 分钟罚时）；赛末最后 1 小时通常会封榜。
            </p>
          </div>
          <div class="rule-card rule-oi">
            <div class="rule-title">OI 赛制（课程测验 / 蓝桥 / CSP）</div>
            <p class="rule-body">
              按测试点计部分分；开启「最高成绩最早达成时间」后，同分按各题首次达成最高分时间的最大值升序排名，重复提交同分不延后时间。
            </p>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 5. 精简双栏延伸区（近期比赛 + 讨论区精选，无团队模块） -->
    <div class="two-col">
      <el-card class="guide-card" shadow="never" :body-style="{ padding: 0 }">
        <div class="section-header">
          <h2 class="section-title">
            <span class="accent-bar"></span>
            近期赛事
          </h2>
          <a class="more-link" @click="$router.push('/contest')">全部比赛 →</a>
        </div>
        <div class="list-pad">
          <div v-if="recentContests.length === 0" class="muted-text" style="padding: 12px 0">
            近期暂无开放中的比赛
          </div>
          <div
            v-for="contest in recentContests"
            :key="contest.id"
            class="clean-list-row"
            @click="goContest(contest.id)"
          >
            <div class="min-w-0">
              <div class="clean-row-title">{{ contest.title }}</div>
              <div class="clean-row-meta">
                {{ contest.startTime | localtime('MM-DD HH:mm') }}
                <span v-if="contest.count != null"> · {{ contest.count }} 人参与</span>
              </div>
            </div>
            <div class="row-tags">
              <el-tag size="mini" :type="contest.type === 0 ? '' : 'warning'" effect="light">
                {{ contest.type === 0 ? 'ACM' : 'OI' }}
              </el-tag>
              <el-tag size="mini" :type="contest.status === 0 ? 'success' : 'info'" effect="light">
                {{ contest.status === 0 ? '进行中' : '未开始' }}
              </el-tag>
            </div>
          </div>
        </div>
      </el-card>

      <el-card class="guide-card" shadow="never" :body-style="{ padding: 0 }">
        <div class="section-header">
          <h2 class="section-title">
            <span class="accent-bar"></span>
            讨论区精选
          </h2>
          <a class="more-link" @click="$router.push('/discussion')">进入讨论区 →</a>
        </div>
        <div class="list-pad">
          <div v-if="recentDiscussions.length === 0" class="muted-text" style="padding: 12px 0">
            暂无讨论帖
          </div>
          <div
            v-for="item in recentDiscussions"
            :key="item.id"
            class="clean-list-row"
            @click="goDiscussion(item.id)"
          >
            <div class="discussion-title-wrap">
              <el-tag v-if="item.topPriority" size="mini" type="danger" effect="light">置顶</el-tag>
              <span class="clean-row-title ellipsis">{{ item.title }}</span>
            </div>
            <span class="muted-text nowrap">{{ item.commentNum || 0 }} 回复</span>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 节点详情抽屉 -->
    <el-drawer
      :visible.sync="drawerVisible"
      :size="drawerSize"
      :with-header="false"
      append-to-body
    >
      <div class="drawer-shell" v-if="activeNode">
        <div class="drawer-header">
          <div>
            <div class="drawer-meta">
              <el-tag v-if="activeNode.trainingId" size="mini">题单 #{{ activeNode.trainingId }}</el-tag>
              <el-tag size="mini" type="info">{{ activeNode.difficulty || '入门' }}</el-tag>
              <span v-if="activeNode.estHours" class="muted-text">{{ activeNode.estHours }}</span>
            </div>
            <h3 class="drawer-title">{{ activeNode.title }}</h3>
          </div>
          <el-button icon="el-icon-close" circle size="mini" @click="drawerVisible = false"></el-button>
        </div>

        <div class="drawer-body">
          <!-- 进度概览 -->
          <div class="drawer-progress-box">
            <div class="drawer-progress-top">
              <span>当前节点掌握进度</span>
              <strong :style="{ color: activeNode.userStatus === 'done' ? '#19be6b' : '#409eff' }">
                <template v-if="activeNode.totalCount > 0">
                  {{ activeNode.acCount }} / {{ activeNode.totalCount }} AC ({{ activeNode.progress }}%)
                </template>
                <template v-else>
                  {{ activeNode.progress }}%
                </template>
              </strong>
            </div>
            <div class="slim-progress-track">
              <div
                class="slim-progress-fill"
                :class="{ 'is-done': activeNode.userStatus === 'done' }"
                :style="{ width: (activeNode.progress || 0) + '%' }"
              ></div>
            </div>
            <div v-if="activeNode.tagMasteryTarget > 0" class="muted-text" style="margin-top: 8px">
              全站关联标签已 AC {{ activeNode.tagAcCount || 0 }} 题（达 {{ activeNode.tagMasteryTarget }} 题自动计为掌握）
            </div>
            <div v-if="activeNodePrerequisites.length > 0" class="prereq-row">
              <span class="muted-text">前置建议：</span>
              <a
                v-for="pre in activeNodePrerequisites"
                :key="pre.id"
                class="prereq-link"
                @click="openNodeDrawer(pre)"
              >
                {{ pre.title }}
              </a>
            </div>
          </div>

          <!-- 学习要点 -->
          <div v-if="activeNode.objectives && activeNode.objectives.length > 0">
            <div class="drawer-block-title">学习要点</div>
            <ul class="objectives-list">
              <li v-for="(obj, i) in activeNode.objectives" :key="i">{{ obj }}</li>
            </ul>
          </div>

          <!-- 必做题目列表 -->
          <div>
            <div class="drawer-block-head">
              <span class="drawer-block-title" style="margin-bottom: 0">推荐练习题</span>
              <span class="muted-text">根据真实提交记录同步状态</span>
            </div>
            <el-table
              v-if="activeNode.problems && activeNode.problems.length > 0"
              :data="activeNode.problems"
              size="small"
              border
              style="width: 100%; margin-top: 8px"
            >
              <el-table-column label="状态" width="76" align="center">
                <template slot-scope="{ row }">
                  <el-tag v-if="row.userStatus === 'ac'" size="mini" type="success" effect="dark">AC</el-tag>
                  <el-tag v-else-if="row.userStatus === 'attempted'" size="mini" type="warning" effect="plain">尝试过</el-tag>
                  <span v-else class="muted-text">—</span>
                </template>
              </el-table-column>
              <el-table-column prop="problemId" label="题号" width="90"></el-table-column>
              <el-table-column prop="title" label="题目名称" show-overflow-tooltip>
                <template slot-scope="{ row }">
                  <a @click="goProblem(row.problemId, activeNode.trainingId)">{{ row.title }}</a>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="66" align="center">
                <template slot-scope="{ row }">
                  <el-button type="text" size="mini" @click="goProblem(row.problemId, activeNode.trainingId)">做题</el-button>
                </template>
              </el-table-column>
            </el-table>
            <div v-else class="muted-text" style="margin-top: 8px">
              该节点暂未绑定题目，管理员可在后台绑定训练题单或填写题号列表。
            </div>
          </div>

          <!-- 核心参考模板 -->
          <div v-if="activeNodeTemplate">
            <div class="drawer-block-head">
              <span class="drawer-block-title" style="margin-bottom: 0">核心模板（{{ langDisplayName }}）</span>
              <el-button type="text" size="mini" icon="el-icon-document-copy" @click="copyText(activeNodeTemplate)">
                复制代码
              </el-button>
            </div>
            <pre class="code-box" style="margin-top: 8px"><code>{{ activeNodeTemplate }}</code></pre>
          </div>

          <!-- 配套资料 -->
          <div v-if="activeNodeDocs.length > 0">
            <div class="drawer-block-title">配套参考资料</div>
            <div class="doc-links-wrap">
              <a
                v-for="(doc, i) in activeNodeDocs"
                :key="i"
                :href="doc.url"
                target="_blank"
                rel="noopener noreferrer"
                class="doc-chip"
              >
                <span v-if="doc.tag" class="doc-tag">[{{ doc.tag }}]</span>
                <span>{{ doc.title }}</span>
              </a>
            </div>
          </div>
        </div>

        <div class="drawer-footer">
          <el-button size="small" @click="drawerVisible = false">关闭</el-button>
          <el-button
            v-if="activeNode.trainingId"
            type="primary"
            size="small"
            @click="goTraining(activeNode.trainingId)"
          >
            进入完整题单 #{{ activeNode.trainingId }} →
          </el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script>
import api from '@/common/api';
import myMessage from '@/common/message';
import { mapGetters, mapState } from 'vuex';

const JUDGE_READ_STORAGE_KEY = 'USTS_OJ_GUIDE_JUDGE_READ';
const GUIDE_LANG_STORAGE_KEY = 'USTS_OJ_GUIDE_LANG';

export default {
  name: 'LearningGuide',
  data() {
    return {
      loading: false,
      guide: {
        authenticated: false,
        username: '',
        totalAcCount: 0,
        pathSolvedCount: 0,
        pathTotalCount: 0,
        doneNodeCount: 0,
        totalNodeCount: 0,
        recommendedStageId: null,
        onboarding: {
          showOnboarding: true,
          accountDone: false,
          firstAcDone: false,
          startedNodeDone: false,
          warmupProblemId: null,
          warmupProblemTitle: null,
        },
        nextAction: null,
        stages: [],
      },
      selectedGoal: 'starter',
      selectedLang: localStorage.getItem(GUIDE_LANG_STORAGE_KEY) || 'cpp',
      judgeReadDone: localStorage.getItem(JUDGE_READ_STORAGE_KEY) === '1',
      activeStageId: null,
      showAllStages: false,
      highlightedNodeId: null,
      drawerVisible: false,
      activeNode: null,
      openToolKey: null,
      selectedJudgeCode: 'WA',
      selectedIoScenario: 'single',
      recentContests: [],
      recentDiscussions: [],
      toolTiles: [
        { key: 'judge', title: '评测结果排错', sub: 'WA / TLE / RE / CE 原因' },
        { key: 'io', title: '多组 I/O 模板', sub: '单组 / T 组 / EOF 快读' },
        { key: 'rules', title: 'ACM 与 OI 赛制', sub: '罚时、封榜与达分时间' },
      ],
      judgeStatuses: [
        { code: 'AC', name: 'Accepted', cls: 'status-green', meaning: '程序通过全部测试点。', tip: '系统已自动同步本题 AC 进度。' },
        { code: 'WA', name: 'Wrong Answer', cls: 'status-red', meaning: '输出结果与标准答案不一致。', tip: '优先排查边界样例、int 溢出（改用 long long）以及是否输出了多余提示语。' },
        { code: 'TLE', name: 'Time Limit Exceeded', cls: 'status-yellow', meaning: '运行时间超出题目限制。', tip: '估算算法复杂度；C++ 加上 ios::sync_with_stdio(false); cin.tie(nullptr); 并用 "\\n" 替代 endl。' },
        { code: 'RE', name: 'Runtime Error', cls: 'status-red', meaning: '程序运行异常崩溃。', tip: '排查数组下标越界、除零错误、递归爆栈或局部大数组（请开在全局区）。' },
        { code: 'MLE', name: 'Memory Limit Exceeded', cls: 'status-yellow', meaning: '内存超过上限。', tip: '10^7 个 int 约 40MB；考虑滚动数组或检查 BFS 是否重复入队。' },
        { code: 'CE', name: 'Compile Error', cls: 'status-gray', meaning: '代码未通过编译检查。', tip: '优先核对提交语言是否选错；Java 主类名须为 Main 且不能带 package。' },
        { code: 'PE', name: 'Presentation Error', cls: 'status-purple', meaning: '空格或换行格式与要求不符。', tip: '核对行末空格与每组数据之间的空行要求。' },
      ],
      ioTemplates: {
        single: {
          label: '单组输入',
          cpp: '#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    cin >> a >> b;\n    cout << a << \' \' << b << \'\\n\';\n    return 0;\n}',
          python: 'a, b = map(int, input().split())\nprint(a, b)',
          java: 'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        System.out.println(sc.nextLong() + " " + sc.nextLong());\n    }\n}',
        },
        multiT: {
          label: 'T 组数据',
          cpp: '#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int T;\n    cin >> T;\n    while (T--)\n    {\n        cin >> a >> b;\n        cout << a << \' \' << b << \'\\n\';\n    }\n    return 0;\n}',
          python: 'import sys\ninput = sys.stdin.readline\nfor _ in range(int(input())):\n    a, b = map(int, input().split())\n    print(a, b)',
          java: 'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int T = sc.nextInt();\n        while (T-- > 0) {\n            System.out.println(sc.nextLong() + " " + sc.nextLong());\n        }\n    }\n}',
        },
        eof: {
          label: '读到 EOF',
          cpp: '#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    while (cin >> a >> b)\n    {\n        cout << a << \' \' << b << \'\\n\';\n    }\n    return 0;\n}',
          python: 'import sys\nfor line in sys.stdin:\n    if not line.strip():\n        continue\n    a, b = map(int, line.split())\n    print(a, b)',
          java: 'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        while (sc.hasNextLong()) {\n            System.out.println(sc.nextLong() + " " + sc.nextLong());\n        }\n    }\n}',
        },
      },
    };
  },
  mounted() {
    this.initData();
  },
  computed: {
    ...mapState(['websiteConfig']),
    ...mapGetters(['isAuthenticated']),
    drawerSize() {
      return window.innerWidth < 768 ? '100%' : '580px';
    },
    overallPct() {
      if (this.guide.pathTotalCount > 0) {
        return Math.round((this.guide.pathSolvedCount / this.guide.pathTotalCount) * 100);
      }
      if (this.guide.totalNodeCount > 0) {
        return Math.round((this.guide.doneNodeCount / this.guide.totalNodeCount) * 100);
      }
      return 0;
    },
    allNodesMap() {
      const map = {};
      (this.guide.stages || []).forEach((st) => {
        (st.nodes || []).forEach((n) => {
          map[n.id] = n;
        });
      });
      return map;
    },
    visibleStages() {
      if (this.showAllStages) {
        return this.guide.stages || [];
      }
      const found = (this.guide.stages || []).find((s) => s.id === this.activeStageId);
      return found ? [found] : (this.guide.stages || []).slice(0, 1);
    },
    heroTitle() {
      if (!this.guide.authenticated) {
        return '系统化刷题路线，从第一道 A+B 到算法竞赛';
      }
      const next = this.guide.nextAction;
      if (this.guide.totalAcCount === 0) {
        return `你好 ${this.guide.username}，从这里完成你的第一道 AC`;
      }
      if (next && next.reason === 'all_done') {
        return `太棒了 ${this.guide.username}，当前路线已全部通关！`;
      }
      if (next && next.stageCode) {
        return `欢迎回来，${this.guide.username} — 正在进行 ${next.stageCode}：${next.stageTitle}`;
      }
      return `欢迎回来，${this.guide.username}`;
    },
    heroSubtitle() {
      if (!this.guide.authenticated) {
        return '按阶段串联站内题单与核心模板，登录后自动根据你的过题情况匹配当前阶段。';
      }
      const next = this.guide.nextAction;
      if (next && next.problemId) {
        const prefix = next.reason === 'continue_attempted' ? '优先攻克已尝试题目：' : '下一道推荐题目：';
        return `${prefix}${next.problemId} ${next.problemTitle}（所属节点：${next.nodeTitle}）`;
      }
      if (next && next.nodeTitle) {
        return `当前推荐节点：${next.nodeTitle}，点击右侧按钮查看学习要点与参考模板。`;
      }
      return '持续保持刷题节奏，在比赛与题库中巩固所学知识点。';
    },
    heroPrimaryBtnText() {
      if (!this.guide.authenticated) {
        return '登录并同步过题进度 →';
      }
      const next = this.guide.nextAction;
      if (next && next.problemId) {
        return next.reason === 'continue_attempted'
          ? `继续攻克：${next.problemId} →`
          : `去做下一题：${next.problemId} →`;
      }
      if (next && next.nodeTitle) {
        return `进入节点：${next.nodeTitle} →`;
      }
      return '前往题库自由刷题 →';
    },
    onboardingSteps() {
      const ob = this.guide.onboarding || {};
      const warmupLabel = ob.warmupProblemId ? `题目 ${ob.warmupProblemId}` : '站内任意入门题';
      return [
        {
          key: 'account',
          label: '账号登录',
          tip: '登录账号后，系统将根据你的真实过题情况自动同步进度与推荐题目。',
          btn: '立即登录',
          done: Boolean(ob.accountDone),
        },
        {
          key: 'judge',
          label: '读懂评测',
          tip: '30 秒了解 AC / WA / TLE / RE 的含义与排查方法，提交不再迷茫。',
          btn: '展开排错速查并打卡',
          done: Boolean(this.judgeReadDone || ob.firstAcDone),
        },
        {
          key: 'firstAc',
          label: '首题热身',
          tip: `完成你的第一道 Accepted（推荐热身：${warmupLabel}）。`,
          btn: ob.warmupProblemId ? `去做 ${ob.warmupProblemId}` : '去题库挑首题',
          done: Boolean(ob.firstAcDone),
        },
        {
          key: 'startNode',
          label: '开启题单',
          tip: '点开当前阶段的第一个知识节点，按阶段循序推进。',
          btn: '打开起点节点',
          done: Boolean(ob.startedNodeDone),
        },
      ];
    },
    currentOnboardingIdx() {
      return this.onboardingSteps.findIndex((s) => !s.done);
    },
    currentOnboardingStep() {
      return this.currentOnboardingIdx >= 0 ? this.onboardingSteps[this.currentOnboardingIdx] : null;
    },
    shouldShowOnboarding() {
      const ob = this.guide.onboarding || {};
      return Boolean(ob.showOnboarding) && this.currentOnboardingIdx >= 0;
    },
    activeJudgeInfo() {
      return this.judgeStatuses.find((j) => j.code === this.selectedJudgeCode) || this.judgeStatuses[1];
    },
    langDisplayName() {
      return this.selectedLang === 'cpp' ? 'C++' : this.selectedLang === 'python' ? 'Python' : 'Java';
    },
    currentIoCode() {
      const sc = this.ioTemplates[this.selectedIoScenario] || this.ioTemplates.multiT;
      return sc[this.selectedLang] || sc.cpp;
    },
    activeNodeTemplate() {
      if (!this.activeNode) return '';
      if (this.selectedLang === 'python') return this.activeNode.templatePython || this.activeNode.templateCpp || '';
      if (this.selectedLang === 'java') return this.activeNode.templateJava || this.activeNode.templateCpp || '';
      return this.activeNode.templateCpp || '';
    },
    activeNodePrerequisites() {
      if (!this.activeNode || !this.activeNode.prerequisiteIds) return [];
      return this.activeNode.prerequisiteIds
        .map((id) => this.allNodesMap[id])
        .filter(Boolean);
    },
    activeNodeDocs() {
      if (!this.activeNode || !this.activeNode.docLinks) return [];
      try {
        const parsed = JSON.parse(this.activeNode.docLinks);
        return Array.isArray(parsed) ? parsed.filter((d) => d && d.title && d.url) : [];
      } catch (e) {
        return [];
      }
    },
  },
  watch: {
    isAuthenticated() {
      this.fetchLearningGuide();
    },
  },
  methods: {
    initData() {
      this.fetchLearningGuide();
      this.fetchRecentContests();
      this.fetchRecentDiscussions();
    },
    fetchLearningGuide() {
      this.loading = true;
      api.getLearningGuide().then(
        (res) => {
          const data = res.data.data || {};
          this.guide = Object.assign({}, this.guide, data);
          if (this.guide.recommendedStageId) {
            this.activeStageId = this.guide.recommendedStageId;
            const stage = (this.guide.stages || []).find((s) => s.id === this.activeStageId);
            if (stage && stage.targetLevel) {
              this.selectedGoal = stage.targetLevel;
            }
          } else if (this.guide.stages && this.guide.stages.length > 0) {
            this.activeStageId = this.guide.stages[0].id;
          }
          this.loading = false;
        },
        () => {
          this.loading = false;
        }
      );
    },
    fetchRecentContests() {
      api.getRecentContests().then(
        (res) => {
          this.recentContests = (res.data.data || []).slice(0, 3);
        },
        () => {}
      );
    },
    fetchRecentDiscussions() {
      api.getDiscussionList(3, { currentPage: 1 }).then(
        (res) => {
          const page = res.data.data;
          this.recentDiscussions = page && page.records ? page.records.slice(0, 3) : [];
        },
        () => {}
      );
    },
    handleGoalChange(goal) {
      const match = (this.guide.stages || []).find((s) => s.targetLevel === goal);
      if (match) {
        this.activeStageId = match.id;
        this.showAllStages = false;
      }
    },
    handleLangChange(lang) {
      localStorage.setItem(GUIDE_LANG_STORAGE_KEY, lang);
    },
    handleHeroPrimaryAction() {
      if (!this.guide.authenticated) {
        this.$store.dispatch('changeModalStatus', { visible: true });
        return;
      }
      const next = this.guide.nextAction;
      if (next && next.problemId) {
        const node = next.nodeId ? this.allNodesMap[next.nodeId] : null;
        this.goProblem(next.problemId, node ? node.trainingId : null);
        return;
      }
      if (next && next.nodeId && this.allNodesMap[next.nodeId]) {
        this.openNodeDrawer(this.allNodesMap[next.nodeId]);
        return;
      }
      this.$router.push('/problem');
    },
    handleOnboardingAction(key) {
      if (key === 'account') {
        this.$store.dispatch('changeModalStatus', { visible: true });
      } else if (key === 'judge') {
        this.judgeReadDone = true;
        localStorage.setItem(JUDGE_READ_STORAGE_KEY, '1');
        this.openToolKey = 'judge';
        this.$nextTick(() => {
          const el = this.$refs.toolboxCard && this.$refs.toolboxCard.$el;
          if (el && el.scrollIntoView) {
            el.scrollIntoView({ behavior: 'smooth', block: 'center' });
          }
        });
        myMessage.success('已打卡「读懂评测」，可点击下方各状态查看排查建议');
      } else if (key === 'firstAc') {
        const pid = this.guide.onboarding && this.guide.onboarding.warmupProblemId;
        if (pid) {
          this.goProblem(pid, null);
        } else {
          this.$router.push('/problem');
        }
      } else if (key === 'startNode') {
        const firstStage = this.guide.stages && this.guide.stages[0];
        const firstNode = firstStage && firstStage.nodes && firstStage.nodes[0];
        if (firstNode) {
          this.openNodeDrawer(firstNode);
        } else {
          this.$router.push('/training');
        }
      }
    },
    selectStage(stageId) {
      this.activeStageId = stageId;
      this.highlightedNodeId = null;
    },
    locateNode(nodeId) {
      const ownerStage = (this.guide.stages || []).find((st) =>
        (st.nodes || []).some((n) => n.id === nodeId)
      );
      if (ownerStage) {
        this.activeStageId = ownerStage.id;
      }
      this.highlightedNodeId = nodeId;
      this.$nextTick(() => {
        const refVal = this.$refs['nodeCard_' + nodeId];
        const el = Array.isArray(refVal) ? refVal[0] : refVal;
        if (el && el.scrollIntoView) {
          el.scrollIntoView({ behavior: 'smooth', block: 'center' });
        }
      });
    },
    openNodeDrawer(node) {
      this.activeNode = node;
      this.drawerVisible = true;
    },
    toggleTool(key) {
      this.openToolKey = this.openToolKey === key ? null : key;
    },
    formatStageProgress(stage) {
      if (stage.totalCount > 0) {
        return `${stage.acCount}/${stage.totalCount}`;
      }
      const done = (stage.nodes || []).filter((n) => n.userStatus === 'done').length;
      return `${done}/${(stage.nodes || []).length}`;
    },
    nodeStatusTagType(status) {
      if (status === 'done') return 'success';
      if (status === 'doing') return '';
      return 'info';
    },
    nodeStatusText(status) {
      if (status === 'done') return '已通关';
      if (status === 'doing') return '学习中';
      return '未开始';
    },
    goProblem(problemId, trainingId) {
      if (trainingId && this.isAuthenticated) {
        this.$router.push({
          name: 'TrainingProblemDetails',
          params: { trainingID: trainingId, problemID: problemId },
        });
      } else {
        this.$router.push({
          name: 'ProblemDetails',
          params: { problemID: problemId },
        });
      }
    },
    goTraining(trainingId) {
      if (!this.isAuthenticated) {
        myMessage.warning(this.$i18n.t('m.Please_login_first'));
        this.$store.dispatch('changeModalStatus', { visible: true });
        return;
      }
      this.drawerVisible = false;
      this.$router.push({
        name: 'TrainingDetails',
        params: { trainingID: trainingId },
      });
    },
    goContest(cid) {
      if (!this.isAuthenticated) {
        myMessage.warning(this.$i18n.t('m.Please_login_first'));
        this.$store.dispatch('changeModalStatus', { visible: true });
      } else {
        this.$router.push({
          name: 'ContestDetails',
          params: { contestID: cid },
        });
      }
    },
    goDiscussion(did) {
      this.$router.push({
        name: 'DiscussionDetails',
        params: { discussionID: did },
      });
    },
    copyText(text) {
      if (this.$copyText) {
        this.$copyText(text).then(
          () => myMessage.success('代码模板已复制'),
          () => myMessage.error('复制失败')
        );
      } else if (navigator.clipboard) {
        navigator.clipboard.writeText(text).then(() => myMessage.success('代码模板已复制'));
      }
    },
  },
};
</script>

<style scoped>
.guide-page {
  max-width: 1120px;
  margin: 0 auto 24px auto;
  display: flex;
  flex-direction: column;
  gap: 22px;
}

.guide-card {
  border-radius: 8px !important;
  border: 1px solid #ebeef5;
  box-shadow: 0 2px 10px 0 rgba(0, 0, 0, 0.05) !important;
}

.hero-card {
  background: linear-gradient(125deg, #ffffff 62%, #f4f9ff 100%);
}

.hero-layout {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
  padding: 6px 8px;
}

.hero-main {
  flex: 1;
  min-width: 0;
}

.hero-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.hero-heading {
  margin: 0 0 8px 0;
  font-size: 22px;
  font-weight: 600;
  color: #303133;
  line-height: 1.35;
}

.hero-sub {
  margin: 0 0 16px 0;
  font-size: 14px;
  color: #606266;
  line-height: 1.6;
}

.hero-actions {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 10px;
  flex-shrink: 0;
}

.hero-prefs {
  display: flex;
  align-items: center;
  gap: 8px;
}

.hero-locate-link {
  font-size: 12px;
  color: #409eff;
}

.slim-progress-wrap {
  display: flex;
  align-items: center;
  gap: 12px;
  max-width: 440px;
}

.slim-progress-track {
  flex: 1;
  height: 7px;
  border-radius: 99px;
  background: #ebeef5;
  overflow: hidden;
}

.slim-progress-fill {
  height: 100%;
  border-radius: 99px;
  background: #409eff;
  transition: width 0.3s ease;
}

.slim-progress-fill.is-done {
  background: #19be6b;
}

.muted-text {
  font-size: 12px;
  color: #909399;
}

.nowrap {
  white-space: nowrap;
}

/* 起航条 */
.stepper-row {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
  margin-bottom: 16px;
}

.stepper-item {
  display: flex;
  align-items: center;
  gap: 10px;
}

.stepper-num {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  font-size: 12px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  border: 1.5px solid #dcdfe6;
  color: #909399;
  background: #fff;
}

.stepper-item.is-done .stepper-num {
  background: #19be6b;
  border-color: #19be6b;
  color: #fff;
}

.stepper-item.is-current .stepper-num {
  background: #409eff;
  border-color: #409eff;
  color: #fff;
}

.stepper-label {
  font-size: 13px;
  color: #909399;
  white-space: nowrap;
}

.stepper-item.is-done .stepper-label {
  color: #606266;
}

.stepper-item.is-current .stepper-label {
  color: #303133;
  font-weight: 600;
}

.stepper-line {
  flex: 1;
  height: 1px;
  background: #e4e7ed;
}

.stepper-item.is-done .stepper-line {
  background: #b7ebcf;
}

.onboard-focus-bar {
  background: #f7faff;
  border: 1px solid #d9ecff;
  border-radius: 6px;
  padding: 12px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.onboard-focus-text {
  font-size: 13px;
  color: #303133;
}

/* 通用区块头 */
.section-header {
  padding: 15px 24px;
  border-bottom: 1px solid #f0f2f5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
}

.section-header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.section-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: #303133;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.accent-bar {
  width: 3px;
  height: 16px;
  border-radius: 2px;
  background: #409eff;
  display: inline-block;
}

.card-pad {
  padding: 22px 24px;
}

.list-pad {
  padding: 12px 24px 16px 24px;
}

.empty-wrap {
  padding: 24px;
}

/* 阶段 Tab */
.stage-tabs {
  display: grid;
  border-bottom: 1px solid #ebeef5;
  background: #fafbfc;
}

.stage-tab {
  padding: 14px 18px;
  cursor: pointer;
  border-bottom: 2px solid transparent;
  transition: all 0.16s ease;
}

.stage-tab:hover {
  background: #f4f8fd;
}

.stage-tab.is-active {
  background: #fff;
  border-bottom-color: #409eff;
}

.stage-tab-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: #909399;
  margin-bottom: 4px;
}

.stage-tab.is-active .stage-tab-top {
  color: #409eff;
  font-weight: 600;
}

.stage-tab-name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.stage-block-gap {
  margin-top: 26px;
  padding-top: 22px;
  border-top: 1px solid #f0f2f5;
}

.stage-caption {
  margin-bottom: 16px;
}

.stage-caption-title {
  font-size: 15px;
  color: #303133;
  margin-right: 10px;
}

/* 节点卡片 */
.nodes-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.clean-node-card {
  background: #fff;
  border: 1px solid #e6e9f0;
  border-radius: 8px;
  padding: 18px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 16px;
  transition: border-color 0.18s ease, box-shadow 0.18s ease, transform 0.16s ease;
}

.clean-node-card:hover {
  border-color: #409eff;
  box-shadow: 0 6px 18px rgba(64, 158, 255, 0.11);
  transform: translateY(-2px);
}

.clean-node-card.is-highlighted {
  border-color: #409eff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.25);
}

.node-card-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.node-badges {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
  justify-content: flex-end;
  flex-shrink: 0;
}

.clean-node-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  line-height: 1.4;
}

.clean-node-brief {
  margin: 6px 0 0 0;
  font-size: 13px;
  color: #909399;
  line-height: 1.5;
}

.node-progress-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.node-count-text {
  font-size: 12px;
  color: #909399;
  white-space: nowrap;
}

/* 快捷帮助区 */
.tool-tiles {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.tool-tile {
  padding: 14px 16px;
  border-radius: 6px;
  border: 1px solid #ebeef5;
  background: #fafbfc;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  transition: all 0.16s ease;
}

.tool-tile:hover {
  border-color: #b3d8ff;
  background: #f4f9ff;
}

.tool-tile.is-open {
  border-color: #409eff;
  background: #ecf5ff;
}

.tool-tile-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}

.tool-tile-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.tool-arrow {
  color: #909399;
}

.tool-panel {
  margin-top: 18px;
  padding-top: 18px;
  border-top: 1px solid #ebeef5;
}

.status-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.status-pill-item {
  cursor: pointer;
}

.judge-detail-box {
  background: #f8f9fb;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 14px 16px;
}

.judge-detail-head {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 6px;
  font-size: 14px;
  color: #303133;
}

.judge-detail-tip {
  font-size: 13px;
  color: #606266;
}

.io-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 10px;
}

.code-box {
  margin: 0;
  padding: 12px 14px;
  background: #f8f8f9;
  border: 1px solid #dcdfe6;
  border-radius: 5px;
  font-size: 13px;
  line-height: 1.55;
  overflow-x: auto;
  color: #303133;
}

.rules-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.rule-card {
  border-radius: 6px;
  padding: 14px 16px;
}

.rule-acm {
  background: #f9fcfa;
  border: 1px solid #d8f5e5;
}

.rule-acm .rule-title {
  color: #19be6b;
  font-weight: 600;
  margin-bottom: 6px;
}

.rule-oi {
  background: #fffbf4;
  border: 1px solid #faecd8;
}

.rule-oi .rule-title {
  color: #e6a23c;
  font-weight: 600;
  margin-bottom: 6px;
}

.rule-body {
  margin: 0;
  font-size: 13px;
  color: #606266;
  line-height: 1.7;
}

/* 底部双栏 */
.two-col {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 22px;
}

.more-link {
  font-size: 12px;
  color: #409eff;
}

.clean-list-row {
  padding: 12px 0;
  border-bottom: 1px solid #f2f4f7;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  cursor: pointer;
}

.clean-list-row:last-child {
  border-bottom: none;
}

.clean-list-row:hover .clean-row-title {
  color: #409eff;
}

.clean-row-title {
  font-size: 14px;
  font-weight: 500;
  color: #303133;
  transition: color 0.15s;
}

.clean-row-meta {
  font-size: 12px;
  color: #909399;
  margin-top: 3px;
}

.row-tags {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.discussion-title-wrap {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.min-w-0 {
  min-width: 0;
}

.ellipsis {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* 抽屉 */
.drawer-shell {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.drawer-header {
  padding: 18px 22px;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.drawer-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.drawer-title {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
  color: #303133;
}

.drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 20px 22px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.drawer-footer {
  padding: 12px 22px;
  border-top: 1px solid #ebeef5;
  background: #fafbfc;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.drawer-progress-box {
  background: #f8f9fb;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 14px 16px;
}

.drawer-progress-top {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  margin-bottom: 8px;
}

.prereq-row {
  margin-top: 10px;
  font-size: 12px;
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.prereq-link {
  color: #409eff;
}

.drawer-block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.drawer-block-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}

.objectives-list {
  margin: 0;
  padding-left: 18px;
  font-size: 13px;
  color: #606266;
  line-height: 1.8;
}

.doc-links-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.doc-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 4px;
  border: 1px solid #dcdfe6;
  background: #fff;
  font-size: 12px;
  color: #606266;
}

.doc-chip:hover {
  border-color: #409eff;
  color: #409eff;
}

.doc-tag {
  color: #409eff;
  font-weight: 500;
}

@media screen and (max-width: 992px) {
  .nodes-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .tool-tiles {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media screen and (max-width: 768px) {
  .hero-layout {
    flex-direction: column;
    align-items: flex-start;
  }
  .hero-actions {
    align-items: flex-start;
    width: 100%;
  }
  .stepper-row {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .stepper-line {
    display: none;
  }
  .nodes-grid,
  .tool-tiles,
  .rules-grid,
  .two-col {
    grid-template-columns: 1fr;
  }
  .stage-tabs {
    grid-template-columns: repeat(2, minmax(0, 1fr)) !important;
  }
}
</style>
