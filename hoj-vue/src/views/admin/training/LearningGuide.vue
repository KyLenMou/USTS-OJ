<template>
  <div class="admin-guide">
    <el-card>
      <div slot="header" class="header-bar">
        <span class="panel-title home-title">{{ $t('m.Admin_Learning_Guide') }}</span>
        <div>
          <el-button type="primary" size="small" icon="el-icon-plus" @click="openStageDialog()">
            新增学习阶段
          </el-button>
          <el-button size="small" icon="el-icon-refresh" @click="loadList">刷新</el-button>
        </div>
      </div>

      <div v-loading="loading">
        <el-empty v-if="stageList.length === 0" description="暂无学习阶段，请点击右上角新增"></el-empty>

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
              <el-tag size="mini" type="info">排序 {{ item.stage.sortOrder }}</el-tag>
              <el-tag size="mini" :type="item.stage.status ? 'success' : 'danger'">
                {{ item.stage.status ? '启用' : '隐藏' }}
              </el-tag>
              <span class="stage-sub">{{ item.stage.subtitle }}</span>
            </div>
            <div class="stage-actions">
              <el-button type="primary" plain size="mini" icon="el-icon-plus" @click="openNodeDialog(item.stage.id)">
                新增节点
              </el-button>
              <el-button size="mini" icon="el-icon-edit" @click="openStageDialog(item.stage)">编辑阶段</el-button>
              <el-button type="danger" plain size="mini" icon="el-icon-delete" @click="deleteStage(item.stage)">删除</el-button>
            </div>
          </div>

          <el-table :data="item.nodes" size="small" border style="width: 100%">
            <el-table-column prop="sortOrder" label="排序" width="66" align="center"></el-table-column>
            <el-table-column prop="title" label="节点标题" min-width="160"></el-table-column>
            <el-table-column prop="difficulty" label="难度" width="84" align="center"></el-table-column>
            <el-table-column label="绑定题单 / 题目" min-width="180">
              <template slot-scope="{ row }">
                <el-tag v-if="row.trainingId" size="mini" style="margin-right: 6px">
                  题单 #{{ row.trainingId }}
                </el-tag>
                <span v-if="row.problemIds" class="mono-text">{{ row.problemIds }}</span>
                <span v-if="!row.trainingId && !row.problemIds" class="muted">未绑定</span>
              </template>
            </el-table-column>
            <el-table-column label="通关 / 标签折算" width="145" align="center">
              <template slot-scope="{ row }">
                <span>{{ row.passThreshold }}% / {{ row.tagMasteryTarget }} 题</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="76" align="center">
              <template slot-scope="{ row }">
                <el-tag size="mini" :type="row.status ? 'success' : 'info'">
                  {{ row.status ? '启用' : '隐藏' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" align="center">
              <template slot-scope="{ row }">
                <el-button type="text" size="mini" @click="openNodeDialog(item.stage.id, row)">编辑</el-button>
                <el-button type="text" size="mini" style="color: #f56c6c" @click="deleteNode(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </div>
    </el-card>

    <!-- 阶段编辑弹窗 -->
    <el-dialog
      :title="stageForm.id ? '编辑学习阶段' : '新增学习阶段'"
      :visible.sync="stageDialogVisible"
      width="520px"
    >
      <el-form :model="stageForm" label-width="92px" size="small">
        <el-form-item label="阶段编号" required>
          <el-input v-model="stageForm.code" placeholder="例如 Stage 1"></el-input>
        </el-form-item>
        <el-form-item label="阶段标题" required>
          <el-input v-model="stageForm.title" placeholder="例如 语法与 OJ 入门"></el-input>
        </el-form-item>
        <el-form-item label="阶段简介">
          <el-input v-model="stageForm.subtitle" placeholder="一句话说明本阶段定位"></el-input>
        </el-form-item>
        <el-form-item label="目标方向">
          <el-select v-model="stageForm.targetLevel" style="width: 100%">
            <el-option label="零基础入门 (starter)" value="starter"></el-option>
            <el-option label="课程与算法基础 (algo)" value="algo"></el-option>
            <el-option label="竞赛高阶冲刺 (contest)" value="contest"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="stageForm.sortOrder" :min="0" :max="999"></el-input-number>
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="stageForm.status" active-text="启用" inactive-text="隐藏"></el-switch>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button size="small" @click="stageDialogVisible = false">取消</el-button>
        <el-button type="primary" size="small" :loading="saving" @click="saveStage">保存</el-button>
      </span>
    </el-dialog>

    <!-- 节点编辑弹窗 -->
    <el-dialog
      :title="nodeForm.id ? '编辑知识节点' : '新增知识节点'"
      :visible.sync="nodeDialogVisible"
      width="740px"
      top="5vh"
    >
      <el-form :model="nodeForm" label-width="112px" size="small">
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="所属阶段" required>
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
            <el-form-item label="节点标题" required>
              <el-input v-model="nodeForm.title" placeholder="例如 二分查找与二分答案"></el-input>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="一句话简介">
          <el-input v-model="nodeForm.brief" placeholder="卡片上展示的简短说明"></el-input>
        </el-form-item>

        <el-row :gutter="12">
          <el-col :span="8">
            <el-form-item label="难度标签">
              <el-input v-model="nodeForm.difficulty" placeholder="入门 / 普及 / 提高"></el-input>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="建议耗时">
              <el-input v-model="nodeForm.estHours" placeholder="例如 4 小时"></el-input>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="排序 / 状态">
              <el-input-number v-model="nodeForm.sortOrder" :min="0" :max="999" style="width: 96px; margin-right: 8px"></el-input-number>
              <el-switch v-model="nodeForm.status"></el-switch>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="绑定公开题单">
          <el-select
            v-model="nodeForm.trainingId"
            clearable
            filterable
            placeholder="可选：绑定已有公开训练题单"
            style="width: 100%"
          >
            <el-option
              v-for="tr in trainingOptions"
              :key="tr.id"
              :label="`#${tr.id} ${tr.title}`"
              :value="tr.id"
            ></el-option>
          </el-select>
        </el-form-item>

        <el-form-item label="直接绑定题号">
          <el-input
            v-model="nodeForm.problemIds"
            placeholder="可选：逗号分隔公开题目展示 ID，例如 1000,1001,1002（可与题单互补）"
          ></el-input>
        </el-form-item>

        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="关联算法标签">
              <el-select
                v-model="nodeTagIdList"
                multiple
                filterable
                collapse-tags
                placeholder="用于全站过题折算与薄弱点提醒"
                style="width: 100%"
              >
                <el-option
                  v-for="tag in tagOptions"
                  :key="tag.id"
                  :label="tag.name"
                  :value="tag.id"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="前置知识节点">
              <el-select
                v-model="nodePrereqIdList"
                multiple
                filterable
                collapse-tags
                placeholder="可选：建议先修节点"
                style="width: 100%"
              >
                <el-option
                  v-for="n in allNodeOptions"
                  :key="n.id"
                  :label="n.title"
                  :value="n.id"
                  :disabled="n.id === nodeForm.id"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="通关阈值 (%)">
              <el-input-number v-model="nodeForm.passThreshold" :min="1" :max="100"></el-input-number>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="标签掌握题数">
              <el-input-number v-model="nodeForm.tagMasteryTarget" :min="0" :max="100"></el-input-number>
              <span class="muted" style="margin-left: 6px">0 表示关闭</span>
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="学习要点">
          <el-input
            type="textarea"
            :rows="3"
            v-model="nodeForm.objectives"
            placeholder="每行一条学习要点"
          ></el-input>
        </el-form-item>

        <el-tabs v-model="activeTemplateTab" type="card">
          <el-tab-pane label="C++ 模板" name="cpp">
            <el-input type="textarea" :rows="4" v-model="nodeForm.templateCpp" placeholder="C++ 参考模板"></el-input>
          </el-tab-pane>
          <el-tab-pane label="Python 模板" name="python">
            <el-input type="textarea" :rows="4" v-model="nodeForm.templatePython" placeholder="Python 3 参考模板"></el-input>
          </el-tab-pane>
          <el-tab-pane label="Java 模板" name="java">
            <el-input type="textarea" :rows="4" v-model="nodeForm.templateJava" placeholder="Java 参考模板"></el-input>
          </el-tab-pane>
        </el-tabs>

        <el-form-item label="参考资料 JSON" style="margin-top: 12px">
          <el-input
            type="textarea"
            :rows="2"
            v-model="nodeForm.docLinks"
            placeholder='[{"title":"OI Wiki - 二分","tag":"外部百科","url":"https://oi-wiki.org/basic/binary/"}]'
          ></el-input>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button size="small" @click="nodeDialogVisible = false">取消</el-button>
        <el-button type="primary" size="small" :loading="saving" @click="saveNode">保存</el-button>
      </span>
    </el-dialog>
  </div>
</template>

<script>
import api from '@/common/api';
import myMessage from '@/common/message';

export default {
  name: 'AdminLearningGuide',
  data() {
    return {
      loading: false,
      saving: false,
      stageList: [],
      trainingOptions: [],
      tagOptions: [],
      stageDialogVisible: false,
      stageForm: {},
      nodeDialogVisible: false,
      nodeForm: {},
      nodeTagIdList: [],
      nodePrereqIdList: [],
      activeTemplateTab: 'cpp',
    };
  },
  mounted() {
    this.loadList();
    this.loadAuxOptions();
  },
  computed: {
    allNodeOptions() {
      const list = [];
      this.stageList.forEach((item) => {
        (item.nodes || []).forEach((n) => list.push(n));
      });
      return list;
    },
  },
  methods: {
    loadList() {
      this.loading = true;
      api.admin_getLearningGuideList().then(
        (res) => {
          this.stageList = res.data.data || [];
          this.loading = false;
        },
        () => {
          this.loading = false;
        }
      );
    },
    loadAuxOptions() {
      api.admin_getTrainingList(1, 200, '').then(
        (res) => {
          const data = res.data.data;
          this.trainingOptions = data && data.records ? data.records : [];
        },
        () => {}
      );
      api.admin_getAllProblemTagList('ALL').then(
        (res) => {
          this.tagOptions = res.data.data || [];
        },
        () => {}
      );
    },
    openStageDialog(stage) {
      if (stage) {
        this.stageForm = Object.assign({}, stage);
      } else {
        this.stageForm = {
          code: `Stage ${this.stageList.length + 1}`,
          title: '',
          subtitle: '',
          targetLevel: 'starter',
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
          myMessage.success('保存成功');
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
      this.$confirm(`确定删除阶段「${stage.code} · ${stage.title}」及其下属全部知识节点？`, '提示', {
        type: 'warning',
      }).then(() => {
        api.admin_deleteLearningStage(stage.id).then(() => {
          myMessage.success('已删除');
          this.loadList();
        });
      }).catch(() => {});
    },
    openNodeDialog(stageId, node) {
      this.activeTemplateTab = 'cpp';
      if (node) {
        this.nodeForm = Object.assign({}, node);
        this.nodeTagIdList = this.parseCsvIds(node.tagIds);
        this.nodePrereqIdList = this.parseCsvIds(node.prerequisiteIds);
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
        this.nodeTagIdList = [];
        this.nodePrereqIdList = [];
      }
      this.nodeDialogVisible = true;
    },
    saveNode() {
      if (this.nodeForm.docLinks && this.nodeForm.docLinks.trim()) {
        try {
          JSON.parse(this.nodeForm.docLinks);
        } catch (e) {
          myMessage.error('参考资料 JSON 格式有误，请检查');
          return;
        }
      }
      const payload = Object.assign({}, this.nodeForm, {
        trainingId: this.nodeForm.trainingId || null,
        tagIds: this.nodeTagIdList.join(','),
        prerequisiteIds: this.nodePrereqIdList.join(','),
      });
      this.saving = true;
      const req = payload.id
        ? api.admin_updateLearningNode(payload)
        : api.admin_addLearningNode(payload);
      req.then(
        () => {
          myMessage.success('保存成功');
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
      this.$confirm(`确定删除知识节点「${node.title}」？`, '提示', {
        type: 'warning',
      }).then(() => {
        api.admin_deleteLearningNode(node.id).then(() => {
          myMessage.success('已删除');
          this.loadList();
        });
      }).catch(() => {});
    },
    parseCsvIds(csv) {
      if (!csv) return [];
      return csv
        .split(',')
        .map((v) => Number(v.trim()))
        .filter((v) => !Number.isNaN(v) && v > 0);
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
</style>
