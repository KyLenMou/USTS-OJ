<template>
  <div class="guide-page" v-loading="loading">
    <!-- 1. 单卡聚焦 Hero -->
    <el-card class="guide-card hero-card" shadow="never">
      <div class="hero-layout">
        <div class="hero-main">
          <div class="hero-meta">
            <el-tag size="mini" effect="light">
              {{ websiteConfig.shortName || 'OJ' }} {{ $t('m.Guide_Tag_Suffix') }}
            </el-tag>
            <span v-if="guide.authenticated" class="muted-text">
              {{ $t('m.Guide_Total_AC', { count: guide.totalAcCount }) }}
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
                {{
                  $t('m.Guide_Path_Problem_Progress', {
                    solved: guide.pathSolvedCount,
                    total: guide.pathTotalCount,
                    pct: overallPct,
                  })
                }}
              </template>
              <template v-else>
                {{
                  $t('m.Guide_Path_Node_Progress', {
                    done: guide.doneNodeCount,
                    total: guide.totalNodeCount,
                    pct: overallPct,
                  })
                }}
              </template>
            </span>
          </div>
        </div>

        <div class="hero-actions">
          <div class="hero-prefs">
            <el-select
              v-model="selectedGoal"
              size="mini"
              style="width: 142px"
              @change="handleGoalChange"
            >
              <el-option :label="$t('m.Guide_Goal_Starter')" value="starter"></el-option>
              <el-option :label="$t('m.Guide_Goal_Algo')" value="algo"></el-option>
              <el-option :label="$t('m.Guide_Goal_Contest')" value="contest"></el-option>
            </el-select>
            <el-select
              v-model="selectedLang"
              size="mini"
              style="width: 112px"
              @change="handleLangChange"
            >
              <el-option :label="$t('m.Guide_Lang_Cpp')" value="cpp"></el-option>
              <el-option :label="$t('m.Guide_Lang_Python')" value="python"></el-option>
              <el-option :label="$t('m.Guide_Lang_Java')" value="java"></el-option>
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
            {{ $t('m.Guide_Locate_Node') }}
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
          <el-tag size="mini" style="margin-right: 8px">
            {{ $t('m.Guide_Step_Badge', { step: currentOnboardingIdx + 1 }) }}
          </el-tag>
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
          {{ $t('m.Guide_Roadmap_Title') }}
        </h2>
        <div class="section-header-right">
          <span class="muted-text">
            {{ $t('m.Guide_Roadmap_Summary', { done: guide.doneNodeCount, total: guide.totalNodeCount }) }}
          </span>
          <el-button
            v-if="guide.stages.length > 1"
            type="text"
            size="mini"
            @click="showAllStages = !showAllStages"
          >
            {{ showAllStages ? $t('m.Guide_View_Single_Stage') : $t('m.Guide_View_All_Stages') }}
          </el-button>
        </div>
      </div>

      <div v-if="guide.stages.length === 0" class="empty-wrap">
        <el-empty :description="$t('m.Guide_Empty_Roadmap')"></el-empty>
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
                {{ stage.allDone ? $t('m.Guide_Stage_Cleared') : formatStageProgress(stage) }}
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
              {{ $t('m.Guide_Empty_Stage_Nodes') }}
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
                        {{ $t('m.Guide_Badge_Weak') }}
                      </el-tag>
                      <el-tag
                        v-if="node.masteredByTags"
                        size="mini"
                        type="success"
                        effect="plain"
                      >
                        {{ $t('m.Guide_Badge_Tag_Mastered') }}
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
                  <p class="clean-node-brief">{{ node.brief || $t('m.Guide_Node_Default_Brief') }}</p>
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
                      {{ $t('m.Guide_Node_Problem_Count', { ac: node.acCount, total: node.totalCount }) }}
                    </template>
                    <template v-else-if="node.tagMasteryTarget > 0">
                      {{ $t('m.Guide_Node_Tag_Count', { ac: node.tagAcCount, target: node.tagMasteryTarget }) }}
                    </template>
                    <template v-else>
                      {{ $t('m.Guide_Node_Unbound') }}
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
          {{ $t('m.Guide_Toolbox_Title') }}
        </h2>
        <span class="muted-text">{{ $t('m.Guide_Toolbox_Hint') }}</span>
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
              <strong>{{ isEnglish ? activeJudgeInfo.meaningEn : activeJudgeInfo.meaning }}</strong>
            </div>
            <div class="judge-detail-tip">
              {{ $t('m.Guide_Judge_Tip_Prefix') }}{{ isEnglish ? activeJudgeInfo.tipEn : activeJudgeInfo.tip }}
            </div>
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
                {{ $t(item.labelKey) }}
              </el-button>
            </div>
            <el-button size="mini" icon="el-icon-document-copy" @click="copyText(currentIoCode)">
              {{ $t('m.Guide_Copy_Lang_Template', { lang: langDisplayName }) }}
            </el-button>
          </div>
          <pre class="code-box"><code>{{ currentIoCode }}</code></pre>
        </div>

        <!-- 展开区：ACM 与 OI 赛制 -->
        <div v-else-if="openToolKey === 'rules'" class="tool-panel rules-grid">
          <div class="rule-card rule-acm">
            <div class="rule-title">{{ $t('m.Guide_Rule_Acm_Title') }}</div>
            <p class="rule-body">{{ $t('m.Guide_Rule_Acm_Body') }}</p>
          </div>
          <div class="rule-card rule-oi">
            <div class="rule-title">{{ $t('m.Guide_Rule_Oi_Title') }}</div>
            <p class="rule-body">{{ $t('m.Guide_Rule_Oi_Body') }}</p>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 5. 精简延伸区（近期赛事 + 联动开关的讨论区精选） -->
    <div class="two-col" :class="{ 'is-single': !showPublicDiscussion }">
      <el-card class="guide-card" shadow="never" :body-style="{ padding: 0 }">
        <div class="section-header">
          <h2 class="section-title">
            <span class="accent-bar"></span>
            {{ $t('m.Guide_Recent_Contests') }}
          </h2>
          <a class="more-link" @click="$router.push('/contest')">{{ $t('m.Guide_All_Contests') }}</a>
        </div>
        <div class="list-pad">
          <div v-if="recentContests.length === 0" class="muted-text" style="padding: 12px 0">
            {{ $t('m.Guide_No_Recent_Contests') }}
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
                <span v-if="contest.count != null">
                  {{ $t('m.Guide_Contest_Participants', { count: contest.count }) }}
                </span>
              </div>
            </div>
            <div class="row-tags">
              <el-tag size="mini" :type="contest.type === 0 ? '' : 'warning'" effect="light">
                {{ contest.type === 0 ? 'ACM' : 'OI' }}
              </el-tag>
              <el-tag size="mini" :type="contest.status === 0 ? 'success' : 'info'" effect="light">
                {{ contest.status === 0 ? $t('m.Guide_Contest_Running') : $t('m.Guide_Contest_Scheduled') }}
              </el-tag>
            </div>
          </div>
        </div>
      </el-card>

      <el-card
        v-if="showPublicDiscussion"
        class="guide-card"
        shadow="never"
        :body-style="{ padding: 0 }"
      >
        <div class="section-header">
          <h2 class="section-title">
            <span class="accent-bar"></span>
            {{ $t('m.Guide_Featured_Discussions') }}
          </h2>
          <a class="more-link" @click="$router.push('/discussion')">{{ $t('m.Guide_Enter_Discussions') }}</a>
        </div>
        <div class="list-pad">
          <div v-if="recentDiscussions.length === 0" class="muted-text" style="padding: 12px 0">
            {{ $t('m.Guide_No_Discussions') }}
          </div>
          <div
            v-for="item in recentDiscussions"
            :key="item.id"
            class="clean-list-row"
            @click="goDiscussion(item.id)"
          >
            <div class="discussion-title-wrap">
              <el-tag v-if="item.topPriority" size="mini" type="danger" effect="light">
                {{ $t('m.Guide_Top_Tag') }}
              </el-tag>
              <span class="clean-row-title ellipsis">{{ item.title }}</span>
            </div>
            <span class="muted-text nowrap">
              {{ $t('m.Guide_Reply_Count', { count: item.commentNum || 0 }) }}
            </span>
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
              <el-tag v-if="activeNode.trainingId" size="mini">
                {{ $t('m.Guide_Training_Tag', { id: activeNode.trainingId }) }}
              </el-tag>
              <el-tag
                size="mini"
                effect="dark"
                :style="nodeDifficultyTagStyle(activeNode.difficulty)"
              >
                {{ formatNodeDifficulty(activeNode.difficulty) }}
              </el-tag>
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
              <span>{{ $t('m.Guide_Drawer_Progress_Label') }}</span>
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
              {{
                $t('m.Guide_Drawer_Tag_Mastery', {
                  ac: activeNode.tagAcCount || 0,
                  target: activeNode.tagMasteryTarget,
                })
              }}
            </div>
            <div v-if="activeNodePrerequisites.length > 0" class="prereq-row">
              <span class="muted-text">{{ $t('m.Guide_Drawer_Prereq') }}</span>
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
            <div class="drawer-block-title">{{ $t('m.Guide_Drawer_Objectives') }}</div>
            <ul class="objectives-list">
              <li v-for="(obj, i) in activeNode.objectives" :key="i">{{ obj }}</li>
            </ul>
          </div>

          <!-- 必做题目列表 -->
          <div>
            <div class="drawer-block-head">
              <span class="drawer-block-title" style="margin-bottom: 0">{{ $t('m.Guide_Drawer_Problems') }}</span>
              <span class="muted-text">{{ $t('m.Guide_Drawer_Problems_Sync') }}</span>
            </div>
            <el-table
              v-if="activeNode.problems && activeNode.problems.length > 0"
              :data="activeNode.problems"
              size="small"
              border
              style="width: 100%; margin-top: 8px"
            >
              <el-table-column :label="$t('m.Guide_Col_Status')" width="76" align="center">
                <template slot-scope="{ row }">
                  <el-tag v-if="row.userStatus === 'ac'" size="mini" type="success" effect="dark">AC</el-tag>
                  <el-tag v-else-if="row.userStatus === 'attempted'" size="mini" type="warning" effect="plain">
                    {{ $t('m.Guide_Status_Attempted') }}
                  </el-tag>
                  <span v-else class="muted-text">—</span>
                </template>
              </el-table-column>
              <el-table-column prop="problemId" :label="$t('m.Guide_Col_Problem_Id')" width="84"></el-table-column>
              <el-table-column prop="title" :label="$t('m.Guide_Col_Problem_Title')" show-overflow-tooltip>
                <template slot-scope="{ row }">
                  <a @click="goProblem(row.problemId, row.trainingId)">{{ row.title }}</a>
                </template>
              </el-table-column>
              <el-table-column :label="$t('m.Guide_Col_Difficulty')" width="78" align="center">
                <template slot-scope="{ row }">
                  <el-tag
                    v-if="getProblemLevel(row.difficulty)"
                    size="mini"
                    effect="dark"
                    :style="{
                      backgroundColor: getProblemLevel(row.difficulty).color,
                      borderColor: getProblemLevel(row.difficulty).color,
                      color: '#fff',
                    }"
                  >
                    {{ getProblemLevelName(row.difficulty) }}
                  </el-tag>
                  <span v-else class="muted-text">—</span>
                </template>
              </el-table-column>
              <el-table-column :label="$t('m.Guide_Col_Action')" width="66" align="center">
                <template slot-scope="{ row }">
                  <el-button type="text" size="mini" @click="goProblem(row.problemId, row.trainingId)">
                    {{ $t('m.Guide_Action_Solve') }}
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
            <div v-else class="muted-text" style="margin-top: 8px">
              {{ $t('m.Guide_No_Node_Problems') }}
            </div>
          </div>

          <!-- 核心参考模板 -->
          <div v-if="activeNodeTemplate">
            <div class="drawer-block-head">
              <span class="drawer-block-title" style="margin-bottom: 0">
                {{ $t('m.Guide_Drawer_Template', { lang: langDisplayName }) }}
              </span>
              <el-button type="text" size="mini" icon="el-icon-document-copy" @click="copyText(activeNodeTemplate)">
                {{ $t('m.Guide_Copy_Code') }}
              </el-button>
            </div>
            <pre class="code-box" style="margin-top: 8px"><code>{{ activeNodeTemplate }}</code></pre>
          </div>

          <!-- 配套资料 -->
          <div v-if="activeNodeDocs.length > 0">
            <div class="drawer-block-title">{{ $t('m.Guide_Drawer_Docs') }}</div>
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
          <el-button size="small" @click="drawerVisible = false">{{ $t('m.Guide_Close') }}</el-button>
          <el-button
            v-if="activeNode.trainingId"
            type="primary"
            size="small"
            @click="goTraining(activeNode.trainingId)"
          >
            {{ $t('m.Guide_Enter_Full_Training', { id: activeNode.trainingId }) }}
          </el-button>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script>
import api from '@/common/api';
import myMessage from '@/common/message';
import { PROBLEM_LEVEL } from '@/common/constants';
import { mapGetters, mapState } from 'vuex';

const JUDGE_READ_STORAGE_KEY = 'USTS_OJ_GUIDE_JUDGE_READ';
const NODE_OPENED_STORAGE_KEY = 'USTS_OJ_GUIDE_NODE_OPENED';
const GUIDE_LANG_STORAGE_KEY = 'USTS_OJ_GUIDE_LANG';

export default {
  name: 'LearningGuide',
  data() {
    return {
      loading: false,
      viewportWidth: typeof window !== 'undefined' ? window.innerWidth : 1200,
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
          warmupTrainingId: null,
        },
        nextAction: null,
        stages: [],
      },
      selectedGoal: 'starter',
      selectedLang: localStorage.getItem(GUIDE_LANG_STORAGE_KEY) || 'cpp',
      judgeReadDone: localStorage.getItem(JUDGE_READ_STORAGE_KEY) === '1',
      nodeOpenedDone: localStorage.getItem(NODE_OPENED_STORAGE_KEY) === '1',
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
      discussionsFetched: false,
      judgeStatuses: [
        {
          code: 'AC',
          name: 'Accepted',
          cls: 'status-green',
          meaning: '程序通过全部测试点。',
          meaningEn: 'Your solution passed all test cases.',
          tip: '系统已自动同步本题 AC 进度。',
          tipEn: 'Your AC progress is automatically synced to the roadmap.',
        },
        {
          code: 'WA',
          name: 'Wrong Answer',
          cls: 'status-red',
          meaning: '输出结果与标准答案不一致。',
          meaningEn: 'Output does not match the expected answer.',
          tip: '优先排查边界样例、int 溢出（改用 long long）以及是否输出了多余提示语。',
          tipEn: 'Check corner cases, 32-bit int overflow (use long long), and extra debug output.',
        },
        {
          code: 'TLE',
          name: 'Time Limit Exceeded',
          cls: 'status-yellow',
          meaning: '运行时间超出题目限制。',
          meaningEn: 'Execution time exceeded the problem limit.',
          tip: '估算算法复杂度；C++ 加上 ios::sync_with_stdio(false); cin.tie(nullptr); 并用 "\\n" 替代 endl。',
          tipEn: 'Optimize time complexity; in C++ disable stdio sync and use "\\n" instead of endl.',
        },
        {
          code: 'RE',
          name: 'Runtime Error',
          cls: 'status-red',
          meaning: '程序运行异常崩溃。',
          meaningEn: 'Program crashed with an unhandled runtime fault.',
          tip: '排查数组下标越界、除零错误、递归爆栈或局部大数组（请开在全局区）。',
          tipEn: 'Check out-of-bounds indexing, division by zero, deep recursion, or oversized stack arrays.',
        },
        {
          code: 'MLE',
          name: 'Memory Limit Exceeded',
          cls: 'status-yellow',
          meaning: '内存超过上限。',
          meaningEn: 'Memory usage exceeded the problem limit.',
          tip: '10^7 个 int 约 40MB；考虑滚动数组或检查 BFS 是否重复入队。',
          tipEn: '10^7 ints take ~40 MB; consider rolling arrays or marking visited nodes before pushing in BFS.',
        },
        {
          code: 'CE',
          name: 'Compile Error',
          cls: 'status-gray',
          meaning: '代码未通过编译检查。',
          meaningEn: 'Source code failed to compile.',
          tip: '优先核对提交语言是否选错；Java 主类名须为 Main 且不能带 package。',
          tipEn: 'Verify the selected language; Java solutions must use public class Main without a package statement.',
        },
        {
          code: 'PE',
          name: 'Presentation Error',
          cls: 'status-purple',
          meaning: '空格或换行格式与要求不符。',
          meaningEn: 'Whitespace or newline formatting differs from specification.',
          tip: '核对行末空格与每组数据之间的空行要求。',
          tipEn: 'Check trailing spaces and blank-line requirements between test cases.',
        },
      ],
      ioTemplates: {
        single: {
          labelKey: 'm.Guide_Io_Single',
          cpp: '#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    cin >> a >> b;\n    cout << a << \' \' << b << \'\\n\';\n    return 0;\n}',
          python: 'a, b = map(int, input().split())\nprint(a, b)',
          java: 'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        System.out.println(sc.nextLong() + " " + sc.nextLong());\n    }\n}',
        },
        multiT: {
          labelKey: 'm.Guide_Io_MultiT',
          cpp: '#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int T;\n    cin >> T;\n    while (T--)\n    {\n        cin >> a >> b;\n        cout << a << \' \' << b << \'\\n\';\n    }\n    return 0;\n}',
          python: 'import sys\ninput = sys.stdin.readline\nfor _ in range(int(input())):\n    a, b = map(int, input().split())\n    print(a, b)',
          java: 'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int T = sc.nextInt();\n        while (T-- > 0) {\n            System.out.println(sc.nextLong() + " " + sc.nextLong());\n        }\n    }\n}',
        },
        eof: {
          labelKey: 'm.Guide_Io_Eof',
          cpp: '#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    while (cin >> a >> b)\n    {\n        cout << a << \' \' << b << \'\\n\';\n    }\n    return 0;\n}',
          python: 'import sys\nfor line in sys.stdin:\n    if not line.strip():\n        continue\n    a, b = map(int, line.split())\n    print(a, b)',
          java: 'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        while (sc.hasNextLong()) {\n            System.out.println(sc.nextLong() + " " + sc.nextLong());\n        }\n    }\n}',
        },
      },
    };
  },
  mounted() {
    window.addEventListener('resize', this.handleWindowResize);
    this.initData();
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.handleWindowResize);
  },
  computed: {
    ...mapState(['websiteConfig', 'websiteConfigLoaded']),
    ...mapGetters(['isAuthenticated', 'webLanguage']),
    isEnglish() {
      return this.webLanguage === 'en-US';
    },
    showPublicDiscussion() {
      return Boolean(
        this.websiteConfigLoaded &&
          this.websiteConfig &&
          this.websiteConfig.openPublicDiscussion
      );
    },
    drawerSize() {
      return this.viewportWidth < 768 ? '100%' : '580px';
    },
    toolTiles() {
      return [
        {
          key: 'judge',
          title: this.$i18n.t('m.Guide_Tool_Judge_Title'),
          sub: this.$i18n.t('m.Guide_Tool_Judge_Sub'),
        },
        {
          key: 'io',
          title: this.$i18n.t('m.Guide_Tool_Io_Title'),
          sub: this.$i18n.t('m.Guide_Tool_Io_Sub'),
        },
        {
          key: 'rules',
          title: this.$i18n.t('m.Guide_Tool_Rules_Title'),
          sub: this.$i18n.t('m.Guide_Tool_Rules_Sub'),
        },
      ];
    },
    difficultyMetaMap() {
      const map = {};
      Object.keys(PROBLEM_LEVEL).forEach((k) => {
        const item = PROBLEM_LEVEL[k];
        map[item.name['zh-CN']] = item;
        if (item.name['en-US']) {
          map[item.name['en-US']] = item;
        }
      });
      return map;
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
        return this.$i18n.t('m.Guide_Hero_Guest_Title');
      }
      const next = this.guide.nextAction;
      if (this.guide.totalAcCount === 0) {
        return this.$i18n.t('m.Guide_Hero_Zero_AC_Title', { user: this.guide.username });
      }
      if (next && next.reason === 'all_done') {
        return this.$i18n.t('m.Guide_Hero_All_Done_Title', { user: this.guide.username });
      }
      if (next && next.stageCode) {
        return this.$i18n.t('m.Guide_Hero_Stage_Title', {
          user: this.guide.username,
          code: next.stageCode,
          title: next.stageTitle,
        });
      }
      return this.$i18n.t('m.Guide_Hero_Welcome_Title', { user: this.guide.username });
    },
    heroSubtitle() {
      if (!this.guide.authenticated) {
        return this.$i18n.t('m.Guide_Hero_Guest_Sub');
      }
      const next = this.guide.nextAction;
      if (next && next.problemId) {
        const key =
          next.reason === 'continue_attempted'
            ? 'm.Guide_Hero_Continue_Attempted'
            : 'm.Guide_Hero_Next_Problem';
        return this.$i18n.t(key, {
          pid: next.problemId,
          title: next.problemTitle,
          node: next.nodeTitle,
        });
      }
      if (next && next.nodeTitle) {
        return this.$i18n.t('m.Guide_Hero_Open_Node_Sub', { node: next.nodeTitle });
      }
      return this.$i18n.t('m.Guide_Hero_Default_Sub');
    },
    heroPrimaryBtnText() {
      if (!this.guide.authenticated) {
        return this.$i18n.t('m.Guide_Btn_Login_Sync');
      }
      const next = this.guide.nextAction;
      if (next && next.problemId) {
        return next.reason === 'continue_attempted'
          ? this.$i18n.t('m.Guide_Btn_Continue_Problem', { pid: next.problemId })
          : this.$i18n.t('m.Guide_Btn_Next_Problem', { pid: next.problemId });
      }
      if (next && next.nodeTitle) {
        return this.$i18n.t('m.Guide_Btn_Enter_Node', { node: next.nodeTitle });
      }
      return this.$i18n.t('m.Guide_Btn_Go_Problem_Bank');
    },
    onboardingSteps() {
      const ob = this.guide.onboarding || {};
      const warmupLabel = ob.warmupProblemId
        ? this.$i18n.t('m.Guide_Onboard_Warmup_Problem', { pid: ob.warmupProblemId })
        : this.$i18n.t('m.Guide_Onboard_Warmup_Any');
      return [
        {
          key: 'account',
          label: this.$i18n.t('m.Guide_Onboard_Account_Label'),
          tip: this.$i18n.t('m.Guide_Onboard_Account_Tip'),
          btn: this.$i18n.t('m.Guide_Onboard_Account_Btn'),
          done: Boolean(ob.accountDone),
        },
        {
          key: 'judge',
          label: this.$i18n.t('m.Guide_Onboard_Judge_Label'),
          tip: this.$i18n.t('m.Guide_Onboard_Judge_Tip'),
          btn: this.$i18n.t('m.Guide_Onboard_Judge_Btn'),
          done: Boolean(this.judgeReadDone || ob.firstAcDone),
        },
        {
          key: 'firstAc',
          label: this.$i18n.t('m.Guide_Onboard_First_Label'),
          tip: this.$i18n.t('m.Guide_Onboard_First_Tip', { target: warmupLabel }),
          btn: ob.warmupProblemId
            ? this.$i18n.t('m.Guide_Onboard_First_Btn_With_Pid', { pid: ob.warmupProblemId })
            : this.$i18n.t('m.Guide_Onboard_First_Btn_Fallback'),
          done: Boolean(ob.firstAcDone),
        },
        {
          key: 'startNode',
          label: this.$i18n.t('m.Guide_Onboard_Node_Label'),
          tip: this.$i18n.t('m.Guide_Onboard_Node_Tip'),
          btn: this.$i18n.t('m.Guide_Onboard_Node_Btn'),
          done: Boolean(ob.startedNodeDone || this.nodeOpenedDone),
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
        return Array.isArray(parsed)
          ? parsed.filter((d) => d && d.title && this.isSafeDocUrl(d.url))
          : [];
      } catch (e) {
        return [];
      }
    },
  },
  watch: {
    isAuthenticated() {
      this.fetchLearningGuide();
    },
    showPublicDiscussion: {
      immediate: true,
      handler(canShow) {
        if (canShow && !this.discussionsFetched) {
          this.fetchRecentDiscussions();
        } else if (!canShow) {
          this.recentDiscussions = [];
        }
      },
    },
  },
  methods: {
    handleWindowResize() {
      this.viewportWidth = window.innerWidth;
    },
    initData() {
      this.fetchLearningGuide();
      this.fetchRecentContests();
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
          // 若节点详情抽屉处于打开状态，同步更新为最新进度对象
          if (this.activeNode) {
            const refreshed = this.allNodesMap[this.activeNode.id];
            if (refreshed) {
              this.activeNode = refreshed;
            } else {
              this.drawerVisible = false;
              this.activeNode = null;
            }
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
      if (!this.showPublicDiscussion) {
        this.recentDiscussions = [];
        return;
      }
      this.discussionsFetched = true;
      api.getDiscussionList(3, { currentPage: 1 }).then(
        (res) => {
          const page = res.data.data;
          this.recentDiscussions = page && page.records ? page.records.slice(0, 3) : [];
        },
        () => {}
      );
    },
    isSafeDocUrl(url) {
      if (!url || typeof url !== 'string') return false;
      const trimmed = url.trim();
      if (!trimmed || /[\s\x00-\x1f\x7f]/.test(trimmed)) return false;
      return /^(https?:\/\/[^/]|\/(?!\/))/i.test(trimmed);
    },
    getProblemLevel(diff) {
      return diff != null ? PROBLEM_LEVEL[String(diff)] || null : null;
    },
    getProblemLevelName(diff) {
      const level = this.getProblemLevel(diff);
      if (!level) return '';
      return level.name[this.webLanguage] || level.name['zh-CN'];
    },
    formatNodeDifficulty(diffText) {
      const text = diffText || '入门';
      const meta = this.difficultyMetaMap[text];
      if (meta) {
        return meta.name[this.webLanguage] || meta.name['zh-CN'];
      }
      return text;
    },
    nodeDifficultyTagStyle(diffText) {
      const meta = this.difficultyMetaMap[diffText || '入门'];
      const color = meta ? meta.color : '#909399';
      return {
        backgroundColor: color,
        borderColor: color,
        color: '#fff',
      };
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
        this.goProblem(next.problemId, next.trainingId);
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
        myMessage.success(this.$i18n.t('m.Guide_Onboard_Judge_Checked'));
      } else if (key === 'firstAc') {
        const ob = this.guide.onboarding || {};
        if (ob.warmupProblemId) {
          this.goProblem(ob.warmupProblemId, ob.warmupTrainingId);
        } else {
          this.$router.push('/problem');
        }
      } else if (key === 'startNode') {
        const nextNodeId = this.guide.nextAction && this.guide.nextAction.nodeId;
        let targetNode = nextNodeId ? this.allNodesMap[nextNodeId] : null;
        if (!targetNode) {
          const nonEmptyStage = (this.guide.stages || []).find(
            (st) => st.nodes && st.nodes.length > 0
          );
          targetNode = nonEmptyStage ? nonEmptyStage.nodes[0] : null;
        }
        if (targetNode) {
          this.openNodeDrawer(targetNode);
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
      if (!this.nodeOpenedDone) {
        this.nodeOpenedDone = true;
        localStorage.setItem(NODE_OPENED_STORAGE_KEY, '1');
      }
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
      if (status === 'done') return this.$i18n.t('m.Guide_Node_Done');
      if (status === 'doing') return this.$i18n.t('m.Guide_Node_Doing');
      return this.$i18n.t('m.Guide_Node_Todo');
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
      const onSuccess = () => myMessage.success(this.$i18n.t('m.Guide_Copy_Success'));
      const onError = () => myMessage.error(this.$i18n.t('m.Guide_Copy_Fail'));
      if (this.$copyText) {
        this.$copyText(text).then(onSuccess, onError);
      } else if (navigator.clipboard && navigator.clipboard.writeText) {
        navigator.clipboard.writeText(text).then(onSuccess, onError);
      } else {
        try {
          const ta = document.createElement('textarea');
          ta.value = text;
          ta.style.position = 'fixed';
          ta.style.opacity = '0';
          document.body.appendChild(ta);
          ta.select();
          const ok = document.execCommand('copy');
          document.body.removeChild(ta);
          if (ok) onSuccess();
          else onError();
        } catch (e) {
          onError();
        }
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

.two-col.is-single {
  grid-template-columns: 1fr;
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
