<template>
  <div class="admin-guide">
    <el-card>
      <div slot="header" class="header-bar">
        <span class="panel-title home-title">{{ $t('m.Admin_Learning_Guide') }}</span>
        <div>
          <el-button type="primary" size="small" icon="el-icon-plus" @click="openStageDialog()">
            {{ $t('m.Admin_Guide_Add_Stage') }}
          </el-button>
          <el-button size="small" icon="el-icon-refresh" @click="loadList">
            {{ $t('m.Admin_Guide_Refresh') }}
          </el-button>
        </div>
      </div>

      <div v-loading="loading">
        <el-empty
          v-if="stageList.length === 0"
          :description="$t('m.Admin_Guide_Empty_Stages')"
        ></el-empty>

        <el-card
          v-for="item in stageList"
          :key="item.stage.id"
          shadow="never"
          class="stage-card"
        >
          <div slot="header" class="stage-header">
            <div class="stage-meta">
              <el-tag size="small" effect="dark">{{ item.stage.code }}</el-tag>
              <strong class="stage-name">{{ item.stage.title }}</strong>
              <el-tag size="mini" type="info">
                {{ $t('m.Admin_Guide_Sort_Prefix', { order: item.stage.sortOrder }) }}
              </el-tag>
              <el-tag size="mini" :type="item.stage.status ? 'success' : 'danger'">
                {{ item.stage.status ? $t('m.Admin_Guide_Enabled') : $t('m.Admin_Guide_Hidden') }}
              </el-tag>
              <span class="stage-sub">{{ item.stage.subtitle }}</span>
            </div>
            <div class="stage-actions">
              <el-button type="primary" plain size="mini" icon="el-icon-plus" @click="openNodeDialog(item.stage.id)">
                {{ $t('m.Admin_Guide_Add_Node') }}
              </el-button>
              <el-button size="mini" icon="el-icon-edit" @click="openStageDialog(item.stage)">
                {{ $t('m.Admin_Guide_Edit_Stage') }}
              </el-button>
              <el-button type="danger" plain size="mini" icon="el-icon-delete" @click="deleteStage(item.stage)">
                {{ $t('m.Admin_Guide_Delete') }}
              </el-button>
            </div>
          </div>

          <el-table :data="item.nodes" size="small" border style="width: 100%">
            <el-table-column
              prop="sortOrder"
              :label="$t('m.Admin_Guide_Col_Sort')"
              width="66"
              align="center"
            ></el-table-column>
            <el-table-column
              prop="title"
              :label="$t('m.Admin_Guide_Col_Node_Title')"
              min-width="160"
            ></el-table-column>
            <el-table-column
              :label="$t('m.Admin_Guide_Col_Difficulty')"
              width="96"
              align="center"
            >
              <template slot-scope="{ row }">
                <el-tag
                  size="mini"
                  effect="dark"
                  :style="difficultyTagStyle(row.difficulty)"
                >
                  {{ formatDifficultyLabel(row.difficulty) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="$t('m.Admin_Guide_Col_Prereqs')" min-width="175">
              <template slot-scope="{ row }">
                <template v-if="formatPrereqList(row.prerequisiteIds).length > 0">
                  <el-tag
                    v-for="pre in formatPrereqList(row.prerequisiteIds)"
                    :key="pre.id"
                    size="mini"
                    type="info"
                    effect="plain"
                    style="margin: 2px 4px 2px 0"
                  >
                    {{ pre.title }}
                  </el-tag>
                </template>
                <el-tag
                  v-if="row.minDoneNodes > 0"
                  size="mini"
                  type="warning"
                  effect="plain"
                  style="margin: 2px 4px 2px 0"
                >
                  {{ $t('m.Admin_Guide_Min_Done_Badge', { count: row.minDoneNodes }) }}
                </el-tag>
                <span
                  v-if="formatPrereqList(row.prerequisiteIds).length === 0 && !(row.minDoneNodes > 0)"
                  class="muted"
                >
                  {{ $t('m.Admin_Guide_No_Prereq') }}
                </span>
              </template>
            </el-table-column>
            <el-table-column :label="$t('m.Admin_Guide_Col_Binding')" min-width="210">
              <template slot-scope="{ row }">
                <el-tag v-if="row.trainingId" size="mini" style="margin: 2px 6px 2px 0">
                  {{ $t('m.Admin_Guide_Training_Badge', { id: row.trainingId }) }}
                </el-tag>
                <template v-if="parseStringCsvIds(row.problemIds).length > 0">
                  <el-tooltip
                    v-for="pid in parseStringCsvIds(row.problemIds).slice(0, 4)"
                    :key="pid"
                    effect="dark"
                    placement="top"
                    :content="formatBoundProblemTooltip(pid)"
                  >
                    <el-tag
                      size="mini"
                      type="info"
                      effect="plain"
                      class="mono-text"
                      style="margin: 2px 4px 2px 0; cursor: default"
                    >
                      {{ pid }}
                    </el-tag>
                  </el-tooltip>
                  <el-tag
                    v-if="parseStringCsvIds(row.problemIds).length > 4"
                    size="mini"
                    type="info"
                    effect="plain"
                    style="margin: 2px 0"
                  >
                    +{{ parseStringCsvIds(row.problemIds).length - 4 }}
                  </el-tag>
                </template>
                <span v-if="!row.trainingId && parseStringCsvIds(row.problemIds).length === 0" class="muted">
                  {{ $t('m.Admin_Guide_Unbound') }}
                </span>
              </template>
            </el-table-column>
            <el-table-column
              :label="$t('m.Admin_Guide_Col_Threshold')"
              width="145"
              align="center"
            >
              <template slot-scope="{ row }">
                <span>
                  {{ $t('m.Admin_Guide_Threshold_Unit', { pct: row.passThreshold, cnt: row.tagMasteryTarget }) }}
                </span>
              </template>
            </el-table-column>
            <el-table-column :label="$t('m.Admin_Guide_Col_Status')" width="84" align="center">
              <template slot-scope="{ row }">
                <el-tag size="mini" :type="row.status ? 'success' : 'info'">
                  {{ row.status ? $t('m.Admin_Guide_Enabled') : $t('m.Admin_Guide_Hidden') }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column :label="$t('m.Admin_Guide_Col_Action')" width="150" align="center">
              <template slot-scope="{ row }">
                <el-button type="text" size="mini" @click="openNodeDialog(item.stage.id, row)">
                  {{ $t('m.Admin_Guide_Edit') }}
                </el-button>
                <el-button type="text" size="mini" style="color: #f56c6c" @click="deleteNode(row)">
                  {{ $t('m.Admin_Guide_Delete') }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </div>
    </el-card>

    <!-- 阶段编辑弹窗 -->
    <el-dialog
      :title="stageForm.id ? $t('m.Admin_Guide_Edit_Stage_Dialog') : $t('m.Admin_Guide_Add_Stage')"
      :visible.sync="stageDialogVisible"
      width="520px"
    >
      <el-form :model="stageForm" label-width="96px" size="small">
        <el-form-item :label="$t('m.Admin_Guide_Stage_Code')" required>
          <el-input
            v-model="stageForm.code"
            maxlength="32"
            :placeholder="$t('m.Admin_Guide_Stage_Code_Ph')"
          ></el-input>
        </el-form-item>
        <el-form-item :label="$t('m.Admin_Guide_Stage_Title')" required>
          <el-input
            v-model="stageForm.title"
            maxlength="100"
            :placeholder="$t('m.Admin_Guide_Stage_Title_Ph')"
          ></el-input>
        </el-form-item>
        <el-form-item :label="$t('m.Admin_Guide_Stage_Sub')">
          <el-input
            v-model="stageForm.subtitle"
            maxlength="255"
            :placeholder="$t('m.Admin_Guide_Stage_Sub_Ph')"
          ></el-input>
        </el-form-item>
        <el-form-item :label="$t('m.Admin_Guide_Col_Sort')">
          <el-input-number v-model="stageForm.sortOrder" :min="0" :max="999"></el-input-number>
        </el-form-item>
        <el-form-item :label="$t('m.Admin_Guide_Col_Status')">
          <el-switch
            v-model="stageForm.status"
            :active-text="$t('m.Admin_Guide_Enabled')"
            :inactive-text="$t('m.Admin_Guide_Hidden')"
          ></el-switch>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button size="small" @click="stageDialogVisible = false">
          {{ $t('m.Admin_Guide_Cancel') }}
        </el-button>
        <el-button type="primary" size="small" :loading="saving" @click="saveStage">
          {{ $t('m.Admin_Guide_Save') }}
        </el-button>
      </span>
    </el-dialog>

    <!-- 节点编辑弹窗 -->
    <el-dialog
      :title="nodeForm.id ? $t('m.Admin_Guide_Edit_Node_Dialog') : $t('m.Admin_Guide_Add_Node_Dialog')"
      :visible.sync="nodeDialogVisible"
      width="740px"
      top="5vh"
    >
      <el-form :model="nodeForm" label-width="118px" size="small">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item :label="$t('m.Admin_Guide_Belong_Stage')" required>
              <el-select v-model="nodeForm.stageId" style="width: 100%">
                <el-option
                  v-for="item in stageList"
                  :key="item.stage.id"
                  :label="`${item.stage.code} · ${item.stage.title}`"
                  :value="item.stage.id"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('m.Admin_Guide_Col_Node_Title')" required>
              <el-input
                v-model="nodeForm.title"
                maxlength="100"
                :placeholder="$t('m.Admin_Guide_Node_Title_Ph')"
              ></el-input>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item :label="$t('m.Admin_Guide_Node_Brief')">
          <el-input
            v-model="nodeForm.brief"
            maxlength="255"
            :placeholder="$t('m.Admin_Guide_Node_Brief_Ph')"
          ></el-input>
        </el-form-item>

        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item :label="$t('m.Admin_Guide_Difficulty_Label')">
              <el-select
                v-model="nodeForm.difficulty"
                filterable
                allow-create
                default-first-option
                :placeholder="$t('m.Admin_Guide_Difficulty_Ph')"
                style="width: 100%"
              >
                <el-option
                  v-for="opt in difficultyPresets"
                  :key="opt.label"
                  :label="opt.display"
                  :value="opt.label"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="$t('m.Admin_Guide_Est_Hours')">
              <el-input
                v-model="nodeForm.estHours"
                maxlength="32"
                :placeholder="$t('m.Admin_Guide_Est_Hours_Ph')"
              ></el-input>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="$t('m.Admin_Guide_Sort_Status')">
              <el-input-number
                v-model="nodeForm.sortOrder"
                :min="0"
                :max="999"
                style="width: 96px; margin-right: 8px"
              ></el-input-number>
              <el-switch v-model="nodeForm.status"></el-switch>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item :label="$t('m.Admin_Guide_Bind_Public_Training')">
          <el-select
            v-model="nodeForm.trainingId"
            clearable
            filterable
            remote
            :remote-method="searchTrainings"
            :loading="trainingLoading"
            :placeholder="$t('m.Admin_Guide_Bind_Training_Ph')"
            style="width: 100%"
            @focus="handleTrainingSelectFocus"
          >
            <el-option
              v-for="tr in mergedTrainingOptions"
              :key="tr.id"
              :label="formatTrainingLabel(tr)"
              :value="tr.id"
              :disabled="Boolean(tr._disallowBind)"
            ></el-option>
          </el-select>
        </el-form-item>

        <el-form-item :label="$t('m.Admin_Guide_Bind_Problem_Ids')">
          <div class="problem-picker-bar">
            <el-select
              v-model="pickingProblemId"
              filterable
              remote
              clearable
              :remote-method="searchPublicProblems"
              :loading="problemLoading"
              :placeholder="$t('m.Admin_Guide_Search_Problem_Ph')"
              class="problem-search-select"
              @focus="handleProblemSelectFocus"
              @change="handlePickProblem"
            >
              <el-option
                v-for="prob in problemOptions"
                :key="prob.problemId"
                :label="formatProblemOptionLabel(prob)"
                :value="prob.problemId"
                :disabled="nodeProblemIdList.includes(prob.problemId)"
              >
                <div class="problem-option-row">
                  <span class="problem-option-main">
                    <strong class="mono-text">[{{ prob.problemId }}]</strong>
                    <span>{{ prob.title }}</span>
                  </span>
                  <el-tag
                    v-if="getProblemLevel(prob.difficulty)"
                    size="mini"
                    effect="dark"
                    :style="problemLevelStyle(prob.difficulty)"
                  >
                    {{ getProblemLevelName(prob.difficulty) }}
                  </el-tag>
                </div>
              </el-option>
            </el-select>
            <el-input
              v-model="batchProblemInput"
              :placeholder="$t('m.Admin_Guide_Batch_Problem_Ph')"
              class="problem-batch-input"
              @keyup.enter.native="appendBatchProblems"
            >
              <el-button slot="append" @click="appendBatchProblems">
                {{ $t('m.Admin_Guide_Batch_Add_Btn') }}
              </el-button>
            </el-input>
          </div>

          <div v-if="nodeProblemIdList.length > 0" class="bound-problem-list">
            <div
              v-for="(pid, idx) in nodeProblemIdList"
              :key="pid"
              class="bound-problem-row"
            >
              <div class="bound-problem-left">
                <span class="bound-problem-idx">#{{ idx + 1 }}</span>
                <span class="bound-problem-pid mono-text">{{ pid }}</span>
                <span
                  class="bound-problem-title"
                  :class="{ muted: !knownProblemMap[pid] }"
                >
                  {{
                    knownProblemMap[pid]
                      ? knownProblemMap[pid].title
                      : $t('m.Admin_Guide_Problem_Pending_Verify')
                  }}
                </span>
              </div>
              <div class="bound-problem-right">
                <el-tag
                  v-if="knownProblemMap[pid] && getProblemLevel(knownProblemMap[pid].difficulty)"
                  size="mini"
                  effect="dark"
                  :style="problemLevelStyle(knownProblemMap[pid].difficulty)"
                >
                  {{ getProblemLevelName(knownProblemMap[pid].difficulty) }}
                </el-tag>
                <el-button
                  type="text"
                  size="mini"
                  icon="el-icon-top"
                  :disabled="idx === 0"
                  @click="moveBoundProblem(idx, -1)"
                ></el-button>
                <el-button
                  type="text"
                  size="mini"
                  icon="el-icon-bottom"
                  :disabled="idx === nodeProblemIdList.length - 1"
                  @click="moveBoundProblem(idx, 1)"
                ></el-button>
                <el-button
                  type="text"
                  size="mini"
                  icon="el-icon-close"
                  style="color: #f56c6c"
                  @click="removeBoundProblem(idx)"
                ></el-button>
              </div>
            </div>
          </div>
        </el-form-item>

        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item :label="$t('m.Admin_Guide_Bind_Tags')">
              <el-select
                v-model="nodeTagIdList"
                multiple
                filterable
                collapse-tags
                :placeholder="$t('m.Admin_Guide_Bind_Tags_Ph')"
                style="width: 100%"
              >
                <el-option
                  v-for="tag in tagOptions"
                  :key="tag.id"
                  :label="formatTagLabel(tag)"
                  :value="tag.id"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item :label="$t('m.Admin_Guide_Prereq_Nodes')">
              <el-select
                v-model="nodePrereqIdList"
                multiple
                filterable
                collapse-tags
                :placeholder="$t('m.Admin_Guide_Prereq_Nodes_Ph')"
                style="width: 100%"
              >
                <el-option
                  v-for="n in allNodeOptions"
                  :key="n.id"
                  :label="`[#${n.id}] ${n.title}`"
                  :value="n.id"
                  :disabled="isCandidatePrereqDisabled(n.id)"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item :label="$t('m.Admin_Guide_Min_Done_Nodes')">
              <el-input-number v-model="nodeForm.minDoneNodes" :min="0" :max="999" style="width: 112px"></el-input-number>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="$t('m.Admin_Guide_Pass_Threshold')">
              <el-input-number v-model="nodeForm.passThreshold" :min="1" :max="100" style="width: 112px"></el-input-number>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item :label="$t('m.Admin_Guide_Tag_Mastery')">
              <el-input-number v-model="nodeForm.tagMasteryTarget" :min="0" :max="100" style="width: 112px"></el-input-number>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item :label="$t('m.Admin_Guide_Objectives')">
          <el-input
            type="textarea"
            :rows="3"
            v-model="nodeForm.objectives"
            :placeholder="$t('m.Admin_Guide_Objectives_Ph')"
          ></el-input>
        </el-form-item>

        <el-tabs v-model="activeTemplateTab" type="card">
          <el-tab-pane :label="$t('m.Admin_Guide_Tab_Cpp')" name="cpp">
            <el-input type="textarea" :rows="4" v-model="nodeForm.templateCpp" placeholder="C++"></el-input>
          </el-tab-pane>
          <el-tab-pane :label="$t('m.Admin_Guide_Tab_Python')" name="python">
            <el-input type="textarea" :rows="4" v-model="nodeForm.templatePython" placeholder="Python 3"></el-input>
          </el-tab-pane>
          <el-tab-pane :label="$t('m.Admin_Guide_Tab_Java')" name="java">
            <el-input type="textarea" :rows="4" v-model="nodeForm.templateJava" placeholder="Java"></el-input>
          </el-tab-pane>
        </el-tabs>

        <el-form-item :label="$t('m.Admin_Guide_Doc_Links')" style="margin-top: 12px">
          <el-input
            type="textarea"
            :rows="2"
            v-model="nodeForm.docLinks"
            placeholder='[{"title":"OI Wiki - 二分","tag":"外部百科","url":"https://oi-wiki.org/basic/binary/"}]'
          ></el-input>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button size="small" @click="nodeDialogVisible = false">
          {{ $t('m.Admin_Guide_Cancel') }}
        </el-button>
        <el-button type="primary" size="small" :loading="saving" @click="saveNode">
          {{ $t('m.Admin_Guide_Save') }}
        </el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import api from '@/common/api';
import myMessage from '@/common/message';
import { PROBLEM_LEVEL } from '@/common/constants';
import { mapGetters } from 'vuex';

export default {
  name: 'AdminLearningGuide',
  data() {
    return {
      loading: false,
      saving: false,
      trainingLoading: false,
      problemLoading: false,
      stageList: [],
      trainingOptions: [],
      problemOptions: [],
      knownProblemMap: {},
      tagOptions: [],
      stageDialogVisible: false,
      stageForm: {},
      nodeDialogVisible: false,
      nodeForm: {},
      nodeProblemIdList: [],
      pickingProblemId: '',
      batchProblemInput: '',
      nodeTagIdList: [],
      nodePrereqIdList: [],
      activeTemplateTab: 'cpp',
    };
  },
  mounted() {
    if (!this.isSuperAdmin && !this.isProblemAdmin) {
      this.$router.replace('/admin/dashboard');
      return;
    }
    this.loadList();
    this.loadAuxOptions();
  },
  computed: {
    ...mapGetters(['isSuperAdmin', 'isProblemAdmin', 'webLanguage']),
    allNodeOptions() {
      const list = [];
      this.stageList.forEach((item) => {
        (item.nodes || []).forEach((n) => list.push(n));
      });
      return list;
    },
    allNodeIdSet() {
      const set = new Set();
      this.allNodeOptions.forEach((n) => set.add(n.id));
      return set;
    },
    allNodeTitleMap() {
      const map = {};
      this.allNodeOptions.forEach((n) => {
        map[n.id] = n.title;
      });
      return map;
    },
    // 构建反向依赖图：若节点 X 直接或间接前置依赖当前编辑的 nodeForm.id，则禁止将 X 选为当前节点的前置，杜绝环依赖
    dependentNodesOfCurrent() {
      const blocked = new Set();
      const targetId = this.nodeForm && this.nodeForm.id;
      if (!targetId) return blocked;
      blocked.add(targetId);

      const reverseGraph = {};
      this.allNodeOptions.forEach((n) => {
        const prereqs = this.parseCsvIds(n.prerequisiteIds);
        prereqs.forEach((pid) => {
          if (!reverseGraph[pid]) reverseGraph[pid] = [];
          reverseGraph[pid].push(n.id);
        });
      });

      const stack = [targetId];
      while (stack.length > 0) {
        const cur = stack.pop();
        (reverseGraph[cur] || []).forEach((depId) => {
          if (!blocked.has(depId)) {
            blocked.add(depId);
            stack.push(depId);
          }
        });
      }
      return blocked;
    },
    difficultyPresets() {
      return Object.keys(PROBLEM_LEVEL).map((k) => {
        const item = PROBLEM_LEVEL[k];
        const zh = item.name['zh-CN'];
        const localName = item.name[this.webLanguage] || zh;
        return {
          label: zh,
          display: `${localName} (${item.range})`,
          color: item.color,
        };
      });
    },
    difficultyColorMap() {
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
    mergedTrainingOptions() {
      const list = (this.trainingOptions || [])
        .filter((tr) => tr && !tr.isGroup)
        .map((tr) => ({
          ...tr,
          _disallowBind: tr.auth !== 'Public' || !tr.status,
        }));
      const curTid = this.nodeForm && this.nodeForm.trainingId;
      if (curTid && !list.some((tr) => tr.id === curTid)) {
        list.unshift({
          id: curTid,
          title: `#${curTid}`,
          auth: 'Public',
          status: true,
          _fallback: true,
          _disallowBind: false,
        });
      }
      return list;
    },
  },
  methods: {
    loadList() {
      this.loading = true;
      api.admin_getLearningGuideList().then(
        (res) => {
          const list = res.data.data || [];
          this.stageList = list;
          const nextMap = Object.assign({}, this.knownProblemMap);
          list.forEach((item) => {
            const pmap = item && item.problemMap;
            if (pmap) {
              Object.keys(pmap).forEach((pid) => {
                if (pmap[pid]) nextMap[pid] = pmap[pid];
              });
            }
          });
          this.knownProblemMap = nextMap;
          this.loading = false;
        },
        () => {
          this.loading = false;
        }
      );
    },
    loadAuxOptions() {
      this.searchTrainings('');
      this.searchPublicProblems('');
      api.admin_getAllProblemTagList('ALL').then(
        (res) => {
          this.tagOptions = res.data.data || [];
        },
        () => {}
      );
    },
    searchPublicProblems(keyword) {
      this.problemLoading = true;
      api
        .admin_getProblemList({
          limit: 40,
          currentPage: 1,
          keyword: keyword || '',
          auth: 1,
          oj: 'All',
        })
        .then(
          (res) => {
            const data = res.data.data;
            const records = (data && data.records ? data.records : []).filter(
              (p) => p && p.problemId && p.auth === 1 && !p.isGroup
            );
            this.problemOptions = records;
            if (records.length > 0) {
              const nextMap = Object.assign({}, this.knownProblemMap);
              records.forEach((p) => {
                nextMap[p.problemId] = {
                  id: p.id,
                  problemId: p.problemId,
                  title: p.title,
                  difficulty: p.difficulty,
                };
              });
              this.knownProblemMap = nextMap;
            }
            this.problemLoading = false;
          },
          () => {
            this.problemLoading = false;
          }
        );
    },
    handleProblemSelectFocus() {
      if (!this.problemOptions || this.problemOptions.length === 0) {
        this.searchPublicProblems('');
      }
    },
    handlePickProblem(problemId) {
      if (!problemId) return;
      if (!this.nodeProblemIdList.includes(problemId)) {
        this.nodeProblemIdList.push(problemId);
      }
      this.pickingProblemId = '';
    },
    appendBatchProblems() {
      const ids = this.parseStringCsvIds(this.batchProblemInput);
      if (ids.length === 0) {
        this.batchProblemInput = '';
        return;
      }
      const unknownIds = [];
      ids.forEach((pid) => {
        if (!this.nodeProblemIdList.includes(pid)) {
          this.nodeProblemIdList.push(pid);
        }
        if (!this.knownProblemMap[pid]) {
          unknownIds.push(pid);
        }
      });
      this.batchProblemInput = '';
      unknownIds.slice(0, 5).forEach((pid) => {
        api
          .admin_getProblemList({
            limit: 10,
            currentPage: 1,
            keyword: pid,
            auth: 1,
            oj: 'All',
          })
          .then(
            (res) => {
              const records = (res.data.data && res.data.data.records) || [];
              const exact = records.find(
                (p) => p && p.problemId === pid && p.auth === 1 && !p.isGroup
              );
              if (exact) {
                this.$set(this.knownProblemMap, pid, {
                  id: exact.id,
                  problemId: exact.problemId,
                  title: exact.title,
                  difficulty: exact.difficulty,
                });
              }
            },
            () => {}
          );
      });
    },
    moveBoundProblem(index, delta) {
      const target = index + delta;
      if (target < 0 || target >= this.nodeProblemIdList.length) return;
      const list = this.nodeProblemIdList.slice();
      const tmp = list[index];
      list[index] = list[target];
      list[target] = tmp;
      this.nodeProblemIdList = list;
    },
    removeBoundProblem(index) {
      this.nodeProblemIdList.splice(index, 1);
    },
    formatProblemOptionLabel(prob) {
      return `[${prob.problemId}] ${prob.title || ''}`;
    },
    formatBoundProblemTooltip(pid) {
      const meta = this.knownProblemMap[pid];
      return meta && meta.title ? `${pid} · ${meta.title}` : pid;
    },
    getProblemLevel(diff) {
      return diff != null ? PROBLEM_LEVEL[String(diff)] || null : null;
    },
    getProblemLevelName(diff) {
      const level = this.getProblemLevel(diff);
      if (!level) return '';
      return level.name[this.webLanguage] || level.name['zh-CN'];
    },
    problemLevelStyle(diff) {
      const level = this.getProblemLevel(diff);
      const color = level ? level.color : '#909399';
      return {
        backgroundColor: color,
        borderColor: color,
        color: '#fff',
      };
    },
    searchTrainings(keyword) {
      this.trainingLoading = true;
      api.admin_getTrainingList(1, 200, keyword || '').then(
        (res) => {
          const data = res.data.data;
          this.trainingOptions = data && data.records ? data.records : [];
          this.trainingLoading = false;
        },
        () => {
          this.trainingLoading = false;
        }
      );
    },
    handleTrainingSelectFocus() {
      if (!this.trainingOptions || this.trainingOptions.length === 0) {
        this.searchTrainings('');
      }
    },
    formatTrainingLabel(tr) {
      if (tr._fallback) {
        return this.$i18n.t('m.Admin_Guide_Training_Badge', { id: tr.id });
      }
      let label = `#${tr.id} ${tr.title || ''}`;
      if (tr.auth !== 'Public') {
        label += ` ${this.$i18n.t('m.Admin_Guide_Training_Private_Suffix')}`;
      } else if (!tr.status) {
        label += ` ${this.$i18n.t('m.Admin_Guide_Training_Disabled_Suffix')}`;
      }
      return label;
    },
    formatTagLabel(tag) {
      const oj = tag.oj || 'ME';
      return `${tag.name} (${oj})`;
    },
    formatPrereqList(csv) {
      return this.parseCsvIds(csv).map((id) => ({
        id,
        title: this.allNodeTitleMap[id] || `#${id}`,
      }));
    },
    formatDifficultyLabel(diffText) {
      const text = diffText || '入门';
      const meta = this.difficultyColorMap[text];
      if (meta) {
        return meta.name[this.webLanguage] || meta.name['zh-CN'];
      }
      return text;
    },
    difficultyTagStyle(diffText) {
      const meta = this.difficultyColorMap[diffText || '入门'];
      const color = meta ? meta.color : '#606266';
      return {
        backgroundColor: color,
        borderColor: color,
        color: '#fff',
      };
    },
    isCandidatePrereqDisabled(candidateId) {
      return this.dependentNodesOfCurrent.has(candidateId);
    },
    openStageDialog(stage) {
      if (stage) {
        this.stageForm = Object.assign({}, stage);
      } else {
        this.stageForm = {
          code: '',
          title: '',
          subtitle: '',
          sortOrder: this.stageList.length + 1,
          status: true,
        };
      }
      this.stageDialogVisible = true;
    },
    saveStage() {
      this.saving = true;
      const req = this.stageForm.id
        ? api.admin_updateLearningStage(this.stageForm)
        : api.admin_addLearningStage(this.stageForm);
      req.then(
        () => {
          myMessage.success(this.$i18n.t('m.Admin_Guide_Save_Success'));
          this.stageDialogVisible = false;
          this.saving = false;
          this.loadList();
        },
        () => {
          this.saving = false;
        }
      );
    },
    deleteStage(stage) {
      this.$confirm(
        this.$i18n.t('m.Admin_Guide_Confirm_Del_Stage', { code: stage.code, title: stage.title }),
        this.$i18n.t('m.Admin_Guide_Confirm_Title'),
        { type: 'warning' }
      )
        .then(() => {
          api.admin_deleteLearningStage(stage.id).then(
            () => {
              myMessage.success(this.$i18n.t('m.Admin_Guide_Delete_Success'));
              this.loadList();
            },
            () => {}
          );
        })
        .catch(() => {});
    },
    openNodeDialog(stageId, node) {
      this.activeTemplateTab = 'cpp';
      this.pickingProblemId = '';
      this.batchProblemInput = '';
      if (node) {
        this.nodeForm = Object.assign({ minDoneNodes: 0 }, node);
        this.nodeProblemIdList = this.parseStringCsvIds(node.problemIds);
        this.nodeTagIdList = this.parseCsvIds(node.tagIds);
        // 自动剔除已被删除的悬空前置节点 ID
        this.nodePrereqIdList = this.parseCsvIds(node.prerequisiteIds).filter(
          (id) => this.allNodeIdSet.has(id) && id !== node.id
        );
      } else {
        this.nodeForm = {
          stageId,
          title: '',
          brief: '',
          difficulty: '入门',
          estHours: '',
          trainingId: null,
          problemIds: '',
          tagIds: '',
          prerequisiteIds: '',
          minDoneNodes: 0,
          objectives: '',
          templateCpp: '',
          templatePython: '',
          templateJava: '',
          docLinks: '',
          passThreshold: 75,
          tagMasteryTarget: 5,
          sortOrder: 0,
          status: true,
        };
        this.nodeProblemIdList = [];
        this.nodeTagIdList = [];
        this.nodePrereqIdList = [];
      }
      this.nodeDialogVisible = true;
    },
    isSafeDocUrl(url) {
      if (!url || typeof url !== 'string') return false;
      const trimmed = url.trim();
      if (!trimmed || /[\s\x00-\x1f\x7f]/.test(trimmed)) return false;
      return /^(https?:\/\/[^/]|\/(?!\/))/i.test(trimmed);
    },
    validateDocLinksJson(raw) {
      if (!raw || !raw.trim()) return true;
      try {
        const parsed = JSON.parse(raw.trim());
        if (!Array.isArray(parsed)) return false;
        return parsed.every(
          (item) =>
            item &&
            typeof item === 'object' &&
            !Array.isArray(item) &&
            typeof item.title === 'string' &&
            item.title.trim().length > 0 &&
            this.isSafeDocUrl(item.url)
        );
      } catch (e) {
        return false;
      }
    },
    saveNode() {
      if (this.batchProblemInput && this.batchProblemInput.trim()) {
        this.appendBatchProblems();
      }
      if (!this.validateDocLinksJson(this.nodeForm.docLinks)) {
        myMessage.error(this.$i18n.t('m.Admin_Guide_Doc_Json_Invalid'));
        return;
      }
      const cleanProblems = Array.from(new Set(this.nodeProblemIdList));
      const problemCsv = cleanProblems.join(',');
      if (problemCsv.length > 1000) {
        myMessage.error(this.$i18n.t('m.Admin_Guide_Problem_Len_Invalid'));
        return;
      }
      const cleanPrereqs = Array.from(new Set(this.nodePrereqIdList)).filter(
        (id) => !this.isCandidatePrereqDisabled(id) && this.allNodeIdSet.has(id)
      );
      const cleanTags = Array.from(new Set(this.nodeTagIdList));
      const payload = Object.assign({}, this.nodeForm, {
        trainingId: this.nodeForm.trainingId || null,
        problemIds: problemCsv,
        tagIds: cleanTags.join(','),
        prerequisiteIds: cleanPrereqs.join(','),
      });
      this.saving = true;
      const req = payload.id
        ? api.admin_updateLearningNode(payload)
        : api.admin_addLearningNode(payload);
      req.then(
        () => {
          myMessage.success(this.$i18n.t('m.Admin_Guide_Save_Success'));
          this.nodeDialogVisible = false;
          this.saving = false;
          this.loadList();
        },
        () => {
          this.saving = false;
        }
      );
    },
    deleteNode(node) {
      this.$confirm(
        this.$i18n.t('m.Admin_Guide_Confirm_Del_Node', { title: node.title }),
        this.$i18n.t('m.Admin_Guide_Confirm_Title'),
        { type: 'warning' }
      )
        .then(() => {
          api.admin_deleteLearningNode(node.id).then(
            () => {
              myMessage.success(this.$i18n.t('m.Admin_Guide_Delete_Success'));
              this.loadList();
            },
            () => {}
          );
        })
        .catch(() => {});
    },
    parseStringCsvIds(csv) {
      if (!csv) return [];
      const res = [];
      const seen = new Set();
      String(csv)
        .split(/[,，\s]+/)
        .forEach((part) => {
          const trimmed = part.trim();
          if (trimmed && !seen.has(trimmed)) {
            seen.add(trimmed);
            res.push(trimmed);
          }
        });
      return res;
    },
    parseCsvIds(csv) {
      if (!csv) return [];
      const res = [];
      const seen = new Set();
      String(csv)
        .split(/[,，\s]+/)
        .forEach((part) => {
          const v = Number(part.trim());
          if (!Number.isNaN(v) && v > 0 && !seen.has(v)) {
            seen.add(v);
            res.push(v);
          }
        });
      return res;
    },
  },
};
</script>

<style scoped>
.header-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.stage-card {
  margin-bottom: 18px;
}
.stage-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
}
.stage-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.stage-name {
  font-size: 15px;
  color: #303133;
}
.stage-sub {
  font-size: 12px;
  color: #909399;
}
.stage-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}
.mono-text {
  font-family: Consolas, Menlo, monospace;
  font-size: 12px;
}
.muted {
  font-size: 12px;
  color: #909399;
}
.problem-picker-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.problem-search-select {
  flex: 1;
  min-width: 240px;
}
.problem-batch-input {
  width: 240px;
}
.problem-option-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}
.problem-option-main {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
}
.bound-problem-list {
  margin-top: 8px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  max-height: 185px;
  overflow-y: auto;
  background: #fafbfc;
}
.bound-problem-row {
  padding: 4px 10px;
  border-bottom: 1px solid #f0f2f5;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  line-height: 1.6;
}
.bound-problem-row:last-child {
  border-bottom: none;
}
.bound-problem-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  flex: 1;
}
.bound-problem-idx {
  font-size: 12px;
  color: #909399;
  width: 22px;
  flex-shrink: 0;
}
.bound-problem-pid {
  color: #409eff;
  font-weight: 600;
  flex-shrink: 0;
}
.bound-problem-title {
  font-size: 12.5px;
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.bound-problem-right {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-shrink: 0;
}
</style>
