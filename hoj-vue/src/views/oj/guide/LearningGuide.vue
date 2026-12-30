<template>
  <div class="guide-page" v-loading="loading">
    <!-- 1. 顶部精简 Hero：当前技能树进度 + 下一步精准推荐 -->
    <el-card class="guide-card hero-card" shadow="never" :body-style="{ padding: 0 }">
      <div class="hero-bar">
        <div class="hero-left">
          <div class="hero-meta-row">
            <el-tag size="mini" effect="light">
              {{ websiteConfig.shortName || 'USTS-OJ' }} {{ $t('m.Guide_Skill_Tree_Tag') }}
            </el-tag>
            <span class="muted-text">
              <template v-if="guide.authenticated">
                {{
                  $t('m.Guide_Skill_Hero_Stats', {
                    done: guide.doneNodeCount,
                    total: guide.totalNodeCount,
                    ac: guide.totalAcCount,
                  })
                }}
              </template>
              <template v-else>
                {{ $t('m.Guide_Skill_Hero_Guest_Stats', { total: guide.totalNodeCount }) }}
              </template>
            </span>
          </div>
          <h1 class="hero-title">{{ heroTitle }}</h1>
          <p class="hero-sub">
            <template v-if="heroRecommendedProblem">
              {{
                $t('m.Guide_Skill_Hero_Sub_Problem', {
                  pid: heroRecommendedProblem.problemId,
                  title: heroRecommendedProblem.title,
                })
              }}
            </template>
            <template v-else-if="guide.authenticated">
              {{ $t('m.Guide_Skill_Hero_Sub_Node') }}
            </template>
            <template v-else>
              {{ $t('m.Guide_Skill_Hero_Sub_Guest') }}
            </template>
          </p>
          <div class="hero-progress-row" v-if="guide.totalNodeCount > 0">
            <div class="slim-track">
              <div
                class="slim-fill"
                :class="{ 'is-done': litPct >= 75 }"
                :style="{ width: litPct + '%' }"
              ></div>
            </div>
            <span class="muted-text nowrap">
              {{ $t('m.Guide_Skill_Progress_Pct', { pct: litPct }) }}
            </span>
          </div>
        </div>

        <div class="hero-right">
          <div class="hero-cta-row">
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
            <el-button type="primary" size="small" @click="handleHeroPrimaryAction">
              {{ heroPrimaryBtnText }}
            </el-button>
          </div>
          <span class="muted-text">{{ $t('m.Guide_Skill_Hero_Hover_Hint') }}</span>
        </div>
      </div>
    </el-card>

    <!-- 2. 轻量常用速查工具（默认折叠，不占首屏高度） -->
    <el-card class="guide-card" shadow="never" :body-style="{ padding: 0 }">
      <div class="tool-row">
        <span class="tool-row-title">{{ $t('m.Guide_Quick_Tools_Title') }}</span>
        <div class="tool-btn-group">
          <el-button
            size="small"
            :type="openToolKey === 'judge' ? 'primary' : ''"
            @click="toggleTool('judge')"
          >
            {{ $t('m.Guide_Quick_Tool_Judge') }}
          </el-button>
          <el-button
            size="small"
            :type="openToolKey === 'io' ? 'primary' : ''"
            @click="toggleTool('io')"
          >
            {{ $t('m.Guide_Quick_Tool_Io') }}
          </el-button>
          <el-button
            size="small"
            :type="openToolKey === 'rules' ? 'primary' : ''"
            @click="toggleTool('rules')"
          >
            {{ $t('m.Guide_Quick_Tool_Rules') }}
          </el-button>
        </div>
      </div>

      <!-- 展开区：评测排错速查 -->
      <div v-if="openToolKey === 'judge'" class="tool-drawer-box">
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
        <div v-if="activeJudgeInfo" class="judge-detail-box">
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

      <!-- 展开区：C++ / Python / Java 输入输出模板 -->
      <div v-else-if="openToolKey === 'io'" class="tool-drawer-box">
        <div class="io-toolbar">
          <div class="io-btn-group">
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
        <pre class="code-pre"><code>{{ currentIoCode }}</code></pre>
      </div>

      <!-- 展开区：ACM / OI 赛制规则 -->
      <div v-else-if="openToolKey === 'rules'" class="tool-drawer-box">
        <div class="rules-grid">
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

    <!-- 3. 核心：RimWorld 风格横向可拖拽交互式算法技能树 -->
    <el-card class="guide-card tree-card" shadow="never" :body-style="{ padding: 0 }">
      <div class="tree-header">
        <div class="tree-header-left">
          <el-input
            v-model="searchKeyword"
            size="mini"
            clearable
            prefix-icon="el-icon-search"
            :placeholder="$t('m.Guide_Skill_Search_Ph')"
            class="tree-search-input"
            @keyup.enter.native="jumpToNextSearchMatch"
          ></el-input>

          <el-tag
            v-if="activeBranchTrack"
            size="small"
            closable
            effect="light"
            @close="selectBranch('all')"
          >
            {{ activeBranchTrack.title }}
          </el-tag>

          <div class="tree-legend">
            <span class="legend-item">
              <span class="legend-dot" style="background: #19be6b"></span>
              {{ $t('m.Guide_Skill_Legend_Done') }}
            </span>
            <span class="legend-item">
              <span class="legend-dot" style="background: #409eff"></span>
              {{ $t('m.Guide_Skill_Legend_Active') }}
            </span>
            <span class="legend-item">
              <span class="legend-dot" style="background: #cfd6e2"></span>
              {{ $t('m.Guide_Skill_Legend_Locked') }}
            </span>
            <span class="legend-item">
              <span class="legend-dot" style="background: #e6a23c"></span>
              {{ $t('m.Guide_Skill_Legend_Weak') }}
            </span>
          </div>
        </div>

        <div class="tree-controls">
          <el-button-group class="zoom-group">
            <el-button size="mini" icon="el-icon-minus" @click="stepZoom(-0.12)"></el-button>
            <el-button
              size="mini"
              class="zoom-pct-btn"
              :title="$t('m.Guide_Skill_Reset_Zoom')"
              @click="resetZoom"
            >
              {{ Math.round(zoom * 100) }}%
            </el-button>
            <el-button size="mini" icon="el-icon-plus" @click="stepZoom(0.12)"></el-button>
          </el-button-group>
          <el-button size="mini" icon="el-icon-full-screen" @click="fitAllToViewport">
            {{ $t('m.Guide_Skill_Fit_View') }}
          </el-button>
          <el-button
            v-if="recommendedNode"
            size="mini"
            type="primary"
            plain
            icon="el-icon-aim"
            @click="focusRecommended"
          >
            {{ $t('m.Guide_Skill_Focus_Rec') }}
          </el-button>
        </div>
      </div>

      <div v-if="guide.stages.length === 0 || treeLayout.positionedNodes.length === 0" class="empty-wrap">
        <el-empty :description="$t('m.Guide_Empty_Roadmap')"></el-empty>
      </div>

      <!-- 可拖拽 / 缩放画布视口 -->
      <div
        v-else
        ref="treeViewport"
        class="tree-viewport"
        :class="{ 'is-grabbing': isDragging }"
        @mousedown="onViewportMouseDown"
        @touchstart.passive="onViewportTouchStart"
        @touchmove="onViewportTouchMove"
        @touchend="onViewportTouchEnd"
        @wheel="onViewportWheel"
      >
        <div
          class="tree-stage"
          :class="{ 'is-smooth': smoothTransform, 'is-compact-zoom': isCompactZoom }"
          :style="stageTransformStyle"
        >
          <!-- 1) 纵向层级时代交替底带 -->
          <div
            v-for="band in treeLayout.colBands"
            :key="'col-' + band.col"
            class="col-band"
            :class="{ 'is-even': band.isEven, 'is-frontier': band.isFrontier }"
            :style="{
              left: band.left + 'px',
              width: band.width + 'px',
              height: treeLayout.canvasHeight + 'px',
            }"
          ></div>

          <!-- 2) 顶部时代/层级列头标签 -->
          <div
            v-for="tier in treeLayout.tierHeaders"
            :key="'tier-' + tier.col"
            class="tier-header"
            :class="{ 'is-frontier': tier.isFrontier }"
            :style="{ left: tier.left + 'px', width: tier.width + 'px' }"
          >
            {{ tier.label }}
          </div>

          <!-- 3) 横向专题泳道底衬 + 左侧分支卡 -->
          <div
            v-for="track in treeLayout.tracks"
            :key="'track-' + track.id"
            class="track-band"
            :class="{
              'is-track-focus': activeBranch === track.stageKey,
              'is-track-dim': activeBranch !== 'all' && activeBranch !== track.stageKey,
            }"
            :style="{
              top: track.top + 'px',
              height: track.height + 'px',
              width: treeLayout.canvasWidth - 32 + 'px',
              borderLeftColor: track.theme.accent,
            }"
          >
            <div
              class="track-label-box"
              :style="{ backgroundColor: track.theme.softBg, borderRightColor: track.theme.softBorder }"
              @click.stop="handleTrackLabelClick(track.stageKey)"
            >
              <div class="track-label-title" :style="{ color: track.theme.accent }">
                {{ track.title }}
              </div>
              <div class="track-label-progress">
                <div class="track-mini-bar">
                  <div
                    class="track-mini-fill"
                    :style="{
                      width: (track.nodeCount ? Math.round((track.doneCount / track.nodeCount) * 100) : 0) + '%',
                      backgroundColor: track.theme.accent,
                    }"
                  ></div>
                </div>
                <span class="track-label-stat">{{ track.doneCount }}/{{ track.nodeCount }}</span>
              </div>
            </div>
          </div>

          <!-- 4) SVG 直角圆角连线（分普通层与高亮层，确保悬停追溯线路绝不被压盖） -->
          <svg
            class="tree-svg"
            :width="treeLayout.canvasWidth"
            :height="treeLayout.canvasHeight"
            :viewBox="`0 0 ${treeLayout.canvasWidth} ${treeLayout.canvasHeight}`"
          >
            <defs>
              <marker id="arrow-done" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="5" markerHeight="5" orient="auto">
                <path d="M 0 1 L 10 5 L 0 9 z" fill="#19be6b" />
              </marker>
              <marker id="arrow-unlocked" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="5" markerHeight="5" orient="auto">
                <path d="M 0 1 L 10 5 L 0 9 z" fill="#409eff" />
              </marker>
              <marker id="arrow-locked" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="5" markerHeight="5" orient="auto">
                <path d="M 0 1 L 10 5 L 0 9 z" fill="#c0c8d6" />
              </marker>
              <marker id="arrow-child" viewBox="0 0 10 10" refX="8" refY="5" markerWidth="5" markerHeight="5" orient="auto">
                <path d="M 0 1 L 10 5 L 0 9 z" fill="#67c23a" />
              </marker>
            </defs>

            <!-- 基础层连线 -->
            <path
              v-for="edge in baseEdges"
              :key="edge.key"
              :d="edge.d"
              :marker-end="edge.baseMarker"
              class="tree-edge"
              :class="[
                edge.statusClass,
                {
                  'is-cross-track': !edge.sameTrack,
                  'is-branch-dim': !isEdgeInBranch(edge),
                  'is-hover-dim': hoveredId != null,
                },
              ]"
            />

            <!-- 延伸虚线 -->
            <path
              v-for="ray in treeLayout.frontierRays"
              :key="ray.key"
              :d="ray.d"
              class="frontier-ray"
              :class="{
                'is-lit': ray.isLit,
                'is-hover-active': hoveredId != null && hoveredId === ray.parentId,
                'is-branch-dim': activeBranch !== 'all' && activeBranch !== ray.stageKey,
                'is-hover-dim': hoveredId != null && hoveredId !== ray.parentId,
              }"
            />

            <!-- 高亮层连线（始终置顶） -->
            <path
              v-for="edge in highlightedEdges"
              :key="'hi-' + edge.key"
              :d="edge.d"
              :marker-end="getHighlightedEdgeMarker(edge)"
              class="tree-edge is-edge-highlighted"
              :class="getHighlightedEdgeClass(edge)"
            />
          </svg>

          <!-- 5) RimWorld 风格紧凑科技节点卡片 -->
          <div
            v-for="node in treeLayout.positionedNodes"
            :key="node.id"
            class="skill-node"
            :class="[
              'state-' + node.visualStatus,
              {
                'is-recommended': isRecommendedNode(node),
                'is-branch-dim': !branchRelatedIds.has(node.id),
                'is-search-match': searchMatchIdSet.has(node.id),
                'is-search-dim': hasActiveSearch && !searchMatchIdSet.has(node.id),
                'is-self-hover': hoveredId === node.id,
                'is-ancestor-hi': hoverRelations.ancestorNodes.has(node.id),
                'is-child-hi': hoverRelations.childNodes.has(node.id),
                'is-hover-dim':
                  hoveredId != null &&
                  hoveredId !== node.id &&
                  !hoverRelations.ancestorNodes.has(node.id) &&
                  !hoverRelations.childNodes.has(node.id),
              },
            ]"
            :style="{
              left: node.x + 'px',
              top: node.y + 'px',
              width: node.w + 'px',
              height: node.h + 'px',
            }"
            @mouseenter="setHover(node.id)"
            @mouseleave="setHover(null)"
            @click="handleNodeClick(node)"
          >
            <span v-if="node.weakHint" class="node-float-badge badge-weak">
              {{ $t('m.Guide_Badge_Weak') }}
            </span>
            <span v-else-if="isRecommendedNode(node)" class="node-float-badge badge-rec">
              {{ $t('m.Guide_Skill_Badge_Rec') }}
            </span>

            <div class="node-top">
              <div class="node-name" :title="node.title">{{ node.title }}</div>
              <span class="node-status-icon" :class="'icon-' + node.visualStatus">
                <template v-if="node.visualStatus === 'done'">✓</template>
                <template v-else-if="node.visualStatus === 'doing'">●</template>
                <template v-else-if="node.visualStatus === 'unlocked'">→</template>
                <template v-else>🔒</template>
              </span>
            </div>

            <div class="node-bottom">
              <div class="node-mini-bar">
                <div class="node-mini-fill" :style="{ width: (node.progress || 0) + '%' }"></div>
              </div>
              <span
                v-if="node.minDoneNodes > 0 && !isMinDoneMet(node)"
                class="node-gate-pill is-unmet"
                :title="$t('m.Guide_Skill_Min_Done_Unmet', { done: guide.doneNodeCount || 0, req: node.minDoneNodes, rem: Math.max(0, node.minDoneNodes - (guide.doneNodeCount || 0)) })"
              >
                {{ $t('m.Guide_Skill_Min_Done_Badge', { count: node.minDoneNodes }) }}
              </span>
              <span v-else class="node-meta-num">{{ formatNodeCounter(node) }}</span>
            </div>
          </div>

          <!-- 6) 最右侧虚线进阶延伸卡片 -->
          <div
            v-for="fr in treeLayout.frontierNodes"
            :key="fr.id"
            class="frontier-node"
            :class="{
              'is-parent-done': fr.parentDone,
              'is-branch-dim': activeBranch !== 'all' && activeBranch !== fr.stageKey,
              'is-hover-dim': hoveredId != null && !fr.parentIds.includes(hoveredId),
            }"
            :style="{
              left: fr.x + 'px',
              top: fr.y + 'px',
              width: fr.w + 'px',
              height: fr.h + 'px',
            }"
            @click="handleFrontierClick(fr)"
          >
            <div class="frontier-top">
              <div class="frontier-primary">{{ fr.primaryLabel }}</div>
              <span class="frontier-more-icon">…</span>
            </div>
            <div class="frontier-secondary">{{ fr.secondaryLabel }}</div>
          </div>
        </div>

        <!-- 左下角 RimWorld 风格实时悬停情报条 -->
        <transition name="el-fade-in-linear">
          <div v-if="hoveredNode && !isDragging" class="hover-hud">
            <div class="hover-hud-head">
              <span
                class="hover-hud-track"
                :style="{
                  color: hoveredNode.trackTheme.accent,
                  backgroundColor: hoveredNode.trackTheme.badgeBg,
                }"
              >
                {{ hoveredNode.stageTitle }}
              </span>
              <strong class="hover-hud-title">{{ hoveredNode.title }}</strong>
              <el-tag
                size="mini"
                :type="visualStatusTagType(hoveredNode.visualStatus)"
                effect="light"
              >
                {{ visualStatusText(hoveredNode.visualStatus) }}
              </el-tag>
            </div>
            <div v-if="hoveredNode.brief" class="hover-hud-brief">{{ hoveredNode.brief }}</div>
            <div class="hover-hud-meta">
              <span>
                <strong>{{ $t('m.Guide_Skill_Hover_Prereq') }}</strong>
                <template v-if="hoveredNodePrereqs.length > 0">
                  <span
                    v-for="(p, idx) in hoveredNodePrereqs"
                    :key="p.id"
                    class="hud-rel-item"
                    :class="{ 'is-done': p.visualStatus === 'done' }"
                  >
                    {{ p.visualStatus === 'done' ? '✓' : '○' }}{{ p.title }}<template v-if="idx < hoveredNodePrereqs.length - 1">、</template>
                  </span>
                </template>
                <span v-else class="muted-text">{{ $t('m.Guide_Skill_Hover_No_Prereq') }}</span>
              </span>

              <span
                v-if="hoveredNode.minDoneNodes > 0"
                class="hud-gate"
                :class="{ 'is-met': isMinDoneMet(hoveredNode) }"
              >
                · {{ $t('m.Guide_Skill_Min_Done_Label') }}
                {{ effectiveDoneForNode(hoveredNode) }}/{{ hoveredNode.minDoneNodes }}
              </span>

              <span v-if="hoveredNodeChildren.length > 0">
                · <strong>{{ $t('m.Guide_Skill_Hover_Next') }}</strong>
                <span v-for="(c, idx) in hoveredNodeChildren.slice(0, 4)" :key="c.id" class="hud-child-item">
                  {{ c.title }}<template v-if="idx < Math.min(4, hoveredNodeChildren.length) - 1">、</template>
                </span>
                <span v-if="hoveredNodeChildren.length > 4" class="muted-text">
                  +{{ hoveredNodeChildren.length - 4 }}
                </span>
              </span>
            </div>
          </div>
        </transition>

        <!-- 右下角极简操作提示 -->
        <div class="viewport-hint">
          {{ $t('m.Guide_Skill_Pan_Hint') }}
        </div>
      </div>
    </el-card>

    <!-- 4. 节点详情 / 进阶延伸抽屉 -->
    <el-drawer
      class="guide-drawer-wrapper"
      :visible.sync="drawerVisible"
      :size="drawerSize"
      :with-header="false"
      append-to-body
    >
      <!-- A. 技能节点详情抽屉 -->
      <div class="drawer-shell" v-if="drawerMode === 'node' && activeNode">
        <div class="drawer-header">
          <div>
            <div class="drawer-meta">
              <el-tag
                size="mini"
                effect="dark"
                :style="nodeDifficultyTagStyle(activeNode.difficulty)"
              >
                {{ formatNodeDifficulty(activeNode.difficulty) }}
              </el-tag>
              <el-tag
                size="mini"
                :type="visualStatusTagType(activeNode.visualStatus)"
                effect="light"
              >
                {{ visualStatusText(activeNode.visualStatus) }}
              </el-tag>
              <el-tag
                v-if="activeNode.masteredByTags"
                size="mini"
                type="success"
                effect="plain"
              >
                {{ $t('m.Guide_Badge_Tag_Mastered') }}
              </el-tag>
              <el-tag v-if="activeNode.trainingId" size="mini" type="info" effect="plain">
                {{ $t('m.Guide_Training_Tag', { id: activeNode.trainingId }) }}
              </el-tag>
              <span v-if="activeNode.estHours" class="muted-text">{{ activeNode.estHours }}</span>
            </div>
            <h3 class="drawer-title">{{ activeNode.title }}</h3>
          </div>
          <el-button icon="el-icon-close" circle size="mini" @click="closeDrawer"></el-button>
        </div>

        <div class="drawer-body">
          <!-- 上下游依赖与解锁门槛 -->
          <div class="chain-box">
            <div class="chain-progress-top">
              <strong class="chain-summary-text">{{ activeNodeMasterySummary }}</strong>
              <span class="chain-pct">{{ activeNode.progress || 0 }}%</span>
            </div>
            <div class="slim-track">
              <div
                class="slim-fill"
                :class="{ 'is-done': activeNode.visualStatus === 'done' }"
                :style="{ width: (activeNode.progress || 0) + '%' }"
              ></div>
            </div>

            <div
              v-if="hasBoundTags(activeNode) && activeNode.tagMasteryTarget > 0 && activeNode.totalCount > 0"
              class="muted-text"
            >
              {{
                $t('m.Guide_Drawer_Tag_Mastery', {
                  ac: activeNode.tagAcCount || 0,
                  target: activeNode.tagMasteryTarget,
                })
              }}
            </div>

            <div class="chain-line">
              <span class="muted-text">{{ $t('m.Guide_Drawer_Prereq') }}</span>
              <span v-if="activeNodePrerequisites.length === 0" class="root-prereq-ok">
                {{ $t('m.Guide_Skill_Chain_No_Prereq') }}
              </span>
              <span
                v-for="pre in activeNodePrerequisites"
                :key="pre.id"
                class="chain-chip"
                :class="{ 'is-done': pre.visualStatus === 'done' }"
                @click="openNodeDrawer(pre)"
              >
                {{ pre.visualStatus === 'done' ? '✓ ' : '○ ' }}{{ pre.title }}
              </span>
            </div>

            <div v-if="activeNode.minDoneNodes > 0" class="chain-line">
              <span class="muted-text">{{ $t('m.Guide_Skill_Min_Done_Label') }}</span>
              <span
                class="gate-status-badge"
                :class="isMinDoneMet(activeNode) ? 'is-met' : 'is-unmet'"
              >
                <template v-if="isMinDoneMet(activeNode)">
                  ✓
                  {{
                    $t('m.Guide_Skill_Min_Done_Met', {
                      done: effectiveDoneForNode(activeNode),
                      req: activeNode.minDoneNodes,
                    })
                  }}
                </template>
                <template v-else>
                  🔒
                  {{
                    $t('m.Guide_Skill_Min_Done_Unmet', {
                      done: effectiveDoneForNode(activeNode),
                      req: activeNode.minDoneNodes,
                      rem: Math.max(0, activeNode.minDoneNodes - effectiveDoneForNode(activeNode)),
                    })
                  }}
                </template>
              </span>
            </div>

            <div class="chain-line">
              <span class="muted-text">{{ $t('m.Guide_Skill_Chain_Next') }}</span>
              <template v-if="activeNodeChildren.length > 0">
                <span
                  v-for="child in activeNodeChildren"
                  :key="child.id"
                  class="chain-chip"
                  :class="{ 'is-done': child.visualStatus === 'done' }"
                  @click="openNodeDrawer(child)"
                >
                  → {{ child.title }}
                </span>
              </template>
              <template v-else-if="activeNodeFrontier">
                <span
                  class="chain-chip is-frontier-chip"
                  @click="openFrontierDrawer(activeNodeFrontier)"
                >
                  → {{ activeNodeFrontier.shortTopics }}
                </span>
              </template>
              <template v-else>
                <span class="muted-text">{{ $t('m.Guide_Skill_Chain_Next_Leaf') }}</span>
              </template>
            </div>
          </div>

          <!-- 推荐练习题单 -->
          <div>
            <div class="drawer-block-head">
              <span class="drawer-block-title">{{ $t('m.Guide_Drawer_Problems') }}</span>
              <span class="muted-text">{{ $t('m.Guide_Drawer_Problems_Sync') }}</span>
            </div>

            <div v-if="activeNode.problems && activeNode.problems.length > 0" class="tier-group">
              <div
                v-for="prob in activeNode.problems"
                :key="prob.id"
                class="prob-row"
              >
                <div class="prob-left" @click="goProblem(prob.problemId, prob.trainingId)">
                  <el-tag
                    v-if="prob.userStatus === 'ac'"
                    size="mini"
                    type="success"
                    effect="dark"
                    class="prob-status-tag"
                  >
                    AC
                  </el-tag>
                  <el-tag
                    v-else-if="prob.userStatus === 'attempted'"
                    size="mini"
                    type="warning"
                    effect="light"
                    class="prob-status-tag"
                  >
                    {{ $t('m.Guide_Status_Attempted') }}
                  </el-tag>
                  <span v-else class="prob-status-dot">○</span>

                  <span class="prob-pid">{{ prob.problemId }}</span>
                  <span
                    class="prob-title"
                    :class="{ 'is-ac': prob.userStatus === 'ac' }"
                    :title="prob.title"
                  >
                    {{ prob.title }}
                  </span>
                </div>

                <div class="prob-right">
                  <el-tag
                    v-if="getProblemLevel(prob.difficulty)"
                    size="mini"
                    effect="dark"
                    :style="{
                      backgroundColor: getProblemLevel(prob.difficulty).color,
                      borderColor: getProblemLevel(prob.difficulty).color,
                      color: '#fff',
                    }"
                  >
                    {{ getProblemLevelName(prob.difficulty) }}
                  </el-tag>
                  <el-button
                    type="text"
                    size="mini"
                    @click="goProblem(prob.problemId, prob.trainingId)"
                  >
                    {{ $t('m.Guide_Action_Solve') }}
                  </el-button>
                </div>
              </div>
            </div>
            <div v-else class="empty-problem-tip">
              {{ $t('m.Guide_No_Node_Problems') }}
            </div>
          </div>

          <!-- 学习要点 -->
          <div v-if="activeNodeParsedObjectives.learningPoints.length > 0">
            <div class="drawer-block-title">{{ $t('m.Guide_Drawer_Objectives') }}</div>
            <ul class="objectives-list">
              <li v-for="(obj, i) in activeNodeParsedObjectives.learningPoints" :key="i">{{ obj }}</li>
            </ul>
          </div>

          <!-- 常见避坑提醒 -->
          <div v-if="activeNodeParsedObjectives.pitfalls.length > 0" class="pitfall-box">
            <div v-for="(tip, idx) in activeNodeParsedObjectives.pitfalls" :key="idx">
              <strong class="pitfall-label">{{ $t('m.Guide_Skill_Pitfall_Label') }}</strong>{{ tip }}
            </div>
          </div>

          <!-- 核心参考模板 -->
          <div v-if="availableNodeTemplateLangs.length > 0">
            <div class="drawer-block-head">
              <span class="drawer-block-title">
                {{ $t('m.Guide_Drawer_Template', { lang: effectiveNodeTemplateLangName }) }}
              </span>
              <div class="template-actions">
                <el-button-group>
                  <el-button
                    v-for="lang in ['cpp', 'python', 'java']"
                    :key="lang"
                    size="mini"
                    :type="effectiveNodeTemplateLang === lang ? 'primary' : ''"
                    :disabled="!availableNodeTemplateLangs.includes(lang)"
                    @click="setLang(lang)"
                  >
                    {{ formatLangDisplayName(lang) }}
                  </el-button>
                </el-button-group>
                <el-button
                  size="mini"
                  icon="el-icon-document-copy"
                  @click="copyText(activeNodeTemplate)"
                >
                  {{ $t('m.Guide_Copy_Code') }}
                </el-button>
              </div>
            </div>
            <pre class="code-pre" style="margin-top: 8px"><code>{{ activeNodeTemplate }}</code></pre>
          </div>

          <!-- 配套参考资料 -->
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
          <el-button size="small" @click="closeDrawer">
            {{ $t('m.Guide_Skill_Return_Tree') }}
          </el-button>
          <el-button
            v-if="activeNode.trainingId"
            type="primary"
            size="small"
            @click="goTraining(activeNode.trainingId)"
          >
            {{ $t('m.Guide_Skill_Go_Training', { id: activeNode.trainingId }) }}
          </el-button>
        </div>
      </div>

      <!-- B. 进阶延伸抽屉 -->
      <div class="drawer-shell" v-else-if="drawerMode === 'frontier' && activeFrontier">
        <div class="drawer-header">
          <div>
            <div class="drawer-meta">
              <el-tag size="mini" effect="light">{{ $t('m.Guide_Frontier_Tag') }}</el-tag>
              <el-tag size="mini" type="info" effect="plain">{{ $t('m.Guide_Frontier_Free_Tag') }}</el-tag>
            </div>
            <h3 class="drawer-title">{{ activeFrontier.title }}</h3>
          </div>
          <el-button icon="el-icon-close" circle size="mini" @click="closeDrawer"></el-button>
        </div>

        <div class="drawer-body">
          <div class="chain-box frontier-lead-box">
            <div class="frontier-lead-text">{{ activeFrontier.lead }}</div>
            <div v-if="activeFrontierParentNode" class="chain-line">
              <span class="muted-text">{{ $t('m.Guide_Frontier_Parent_Label') }}</span>
              <span
                class="chain-chip"
                :class="{ 'is-done': activeFrontierParentNode.visualStatus === 'done' }"
                @click="openNodeDrawer(activeFrontierParentNode)"
              >
                {{ activeFrontierParentNode.visualStatus === 'done' ? '✓ ' : '○ ' }}{{ activeFrontierParentNode.title }}
              </span>
              <span class="muted-text">
                {{
                  activeFrontierParentNode.visualStatus === 'done'
                    ? $t('m.Guide_Frontier_Parent_Done')
                    : $t('m.Guide_Frontier_Parent_Todo')
                }}
              </span>
            </div>
          </div>

          <div class="frontier-dir-list">
            <div class="drawer-block-title">{{ $t('m.Guide_Frontier_Directions_Title') }}</div>
            <div
              v-for="(dir, idx) in activeFrontier.directions"
              :key="idx"
              class="frontier-dir-card"
            >
              <span class="frontier-dir-num">{{ idx + 1 }}</span>
              <div>
                <div class="frontier-dir-name">{{ dir.name }}</div>
                <div class="frontier-dir-desc">{{ dir.desc }}</div>
              </div>
            </div>
          </div>

          <div class="frontier-how-box">
            <strong class="frontier-how-title">{{ $t('m.Guide_Frontier_How_Title') }}</strong>
            <div>{{ $t('m.Guide_Frontier_How_Step1', { tag: activeFrontier.problemTag }) }}</div>
            <div>{{ $t('m.Guide_Frontier_How_Step2') }}</div>
          </div>
        </div>

        <div class="drawer-footer">
          <el-button size="small" @click="closeDrawer">
            {{ $t('m.Guide_Skill_Return_Tree') }}
          </el-button>
          <el-button type="primary" size="small" @click="goProblemBank">
            {{ $t('m.Guide_Frontier_Go_Problems') }}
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
import {
  buildSkillTreeLayout,
  computeBranchRelatedIds,
  computeHoverRelations,
  parseObjectivesAndPitfalls,
} from './skillTreeConfig';

const GUIDE_LANG_STORAGE_KEY = 'USTS_OJ_GUIDE_LANG';
const MIN_ZOOM = 0.28;
const MAX_ZOOM = 1.25;
const DRAG_THRESHOLD_PX = 5;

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
        doneNodeCount: 0,
        totalNodeCount: 0,
        nextAction: null,
        stages: [],
      },
      selectedLang: localStorage.getItem(GUIDE_LANG_STORAGE_KEY) || 'cpp',
      activeBranch: 'all',
      searchKeyword: '',
      searchMatchCursor: 0,
      hoveredId: null,
      openToolKey: null,
      selectedJudgeCode: 'WA',
      selectedIoScenario: 'single',
      drawerVisible: false,
      drawerMode: 'node',
      activeNodeId: null,
      activeFrontierStageId: null,
      // RimWorld pan & zoom state
      panX: 12,
      panY: 10,
      zoom: 0.9,
      isDragging: false,
      smoothTransform: false,
      pointerDown: false,
      dragStartX: 0,
      dragStartY: 0,
      originPanX: 0,
      originPanY: 0,
      suppressNextClick: false,
      smoothTimer: null,
      initialViewApplied: false,
      judgeStatuses: [
        {
          code: 'AC',
          name: 'Accepted',
          cls: 'status-green',
          meaning: '程序通过全部测试点。',
          meaningEn: 'Your solution passed all test cases.',
          tip: '系统已自动同步本题 AC 进度到技能树。',
          tipEn: 'Your AC progress is automatically synced to the skill tree.',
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
          cpp: "#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    cin >> a >> b;\n    cout << a << ' ' << b << '\\n';\n    return 0;\n}",
          python: 'a, b = map(int, input().split())\nprint(a, b)',
          java: 'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        System.out.println(sc.nextLong() + " " + sc.nextLong());\n    }\n}',
        },
        multiT: {
          labelKey: 'm.Guide_Io_MultiT',
          cpp: "#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    int T;\n    cin >> T;\n    while (T--)\n    {\n        cin >> a >> b;\n        cout << a << ' ' << b << '\\n';\n    }\n    return 0;\n}",
          python: 'import sys\ninput = sys.stdin.readline\nfor _ in range(int(input())):\n    a, b = map(int, input().split())\n    print(a, b)',
          java: 'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        int T = sc.nextInt();\n        while (T-- > 0) {\n            System.out.println(sc.nextLong() + " " + sc.nextLong());\n        }\n    }\n}',
        },
        eof: {
          labelKey: 'm.Guide_Io_Eof',
          cpp: "#include <bits/stdc++.h>\nusing namespace std;\nlong long a, b;\nint main()\n{\n    ios::sync_with_stdio(false);\n    cin.tie(nullptr);\n    while (cin >> a >> b)\n    {\n        cout << a << ' ' << b << '\\n';\n    }\n    return 0;\n}",
          python: 'import sys\nfor line in sys.stdin:\n    if not line.strip():\n        continue\n    a, b = map(int, line.split())\n    print(a, b)',
          java: 'import java.util.*;\npublic class Main {\n    public static void main(String[] args) {\n        Scanner sc = new Scanner(System.in);\n        while (sc.hasNextLong()) {\n            System.out.println(sc.nextLong() + " " + sc.nextLong());\n        }\n    }\n}',
        },
      },
    };
  },
  mounted() {
    window.addEventListener('resize', this.handleWindowResize);
    window.addEventListener('mousemove', this.onWindowMouseMove);
    window.addEventListener('mouseup', this.onWindowMouseUp);
    this.fetchLearningGuide();
  },
  beforeDestroy() {
    window.removeEventListener('resize', this.handleWindowResize);
    window.removeEventListener('mousemove', this.onWindowMouseMove);
    window.removeEventListener('mouseup', this.onWindowMouseUp);
    if (this.smoothTimer) clearTimeout(this.smoothTimer);
  },
  computed: {
    ...mapState(['websiteConfig']),
    ...mapGetters(['isAuthenticated', 'webLanguage']),
    isEnglish() {
      return this.webLanguage === 'en-US';
    },
    drawerSize() {
      return this.viewportWidth < 768 ? '100%' : '600px';
    },
    treeLayout() {
      return buildSkillTreeLayout(this.guide.stages, this.isEnglish);
    },
    isCompactZoom() {
      return this.zoom < 0.7;
    },
    stageTransformStyle() {
      return {
        width: `${this.treeLayout.canvasWidth}px`,
        height: `${this.treeLayout.canvasHeight}px`,
        transform: `translate3d(${this.panX}px, ${this.panY}px, 0) scale(${this.zoom})`,
      };
    },
    branchRelatedIds() {
      return computeBranchRelatedIds(
        this.activeBranch,
        this.treeLayout.positionedNodes,
        this.treeLayout.nodeById
      );
    },
    activeBranchTrack() {
      if (this.activeBranch === 'all') return null;
      return this.treeLayout.tracks.find((t) => t.stageKey === this.activeBranch) || null;
    },
    trimmedSearch() {
      return String(this.searchKeyword || '').trim().toLowerCase();
    },
    hasActiveSearch() {
      return this.trimmedSearch.length > 0;
    },
    searchMatchedNodes() {
      if (!this.hasActiveSearch) return [];
      const kw = this.trimmedSearch;
      return this.treeLayout.positionedNodes.filter((n) => {
        const title = String(n.title || '').toLowerCase();
        const brief = String(n.brief || '').toLowerCase();
        return title.includes(kw) || brief.includes(kw);
      });
    },
    searchMatchIdSet() {
      return new Set(this.searchMatchedNodes.map((n) => n.id));
    },
    hoveredNode() {
      return this.hoveredId != null ? this.treeLayout.nodeById[this.hoveredId] || null : null;
    },
    hoverRelations() {
      return computeHoverRelations(
        this.hoveredId,
        this.treeLayout.nodeById,
        this.treeLayout.childrenById
      );
    },
    hoveredNodePrereqs() {
      if (!this.hoveredNode || !this.hoveredNode.prerequisiteIds) return [];
      return this.hoveredNode.prerequisiteIds
        .map((id) => this.treeLayout.nodeById[id])
        .filter(Boolean);
    },
    hoveredNodeChildren() {
      if (!this.hoveredNode) return [];
      const childIds = this.treeLayout.childrenById[this.hoveredNode.id] || [];
      return childIds.map((id) => this.treeLayout.nodeById[id]).filter(Boolean);
    },
    baseEdges() {
      // 常态隐藏从「编程根基」连向其他专题的跨泳道管线，消除纵向干线杂乱；悬停任意节点时仍在 highlightedEdges 中完整高亮
      const visibleBase = this.treeLayout.edges.filter((e) => !(e.fromBasics && !e.sameTrack));
      if (this.hoveredId == null) return visibleBase;
      return visibleBase.filter(
        (e) => !this.hoverRelations.ancestorEdges.has(e.key) && !this.hoverRelations.childEdges.has(e.key)
      );
    },
    highlightedEdges() {
      if (this.hoveredId == null) return [];
      return this.treeLayout.edges.filter(
        (e) => this.hoverRelations.ancestorEdges.has(e.key) || this.hoverRelations.childEdges.has(e.key)
      );
    },
    litPct() {
      if (!this.guide.totalNodeCount) return 0;
      return Math.round((this.guide.doneNodeCount / this.guide.totalNodeCount) * 100);
    },
    recommendedNode() {
      const next = this.guide.nextAction;
      if (next && next.nodeId && this.treeLayout.nodeById[next.nodeId]) {
        return this.treeLayout.nodeById[next.nodeId];
      }
      if (next && next.reason === 'all_done') {
        return null;
      }
      return (
        this.treeLayout.positionedNodes.find((n) => n.visualStatus === 'doing') ||
        this.treeLayout.positionedNodes.find((n) => n.visualStatus === 'unlocked') ||
        null
      );
    },
    heroRecommendedProblem() {
      const next = this.guide.nextAction;
      if (next && next.problemId) {
        return {
          problemId: next.problemId,
          title: next.problemTitle || '',
          trainingId: next.trainingId,
        };
      }
      if (this.recommendedNode && this.recommendedNode.problems && this.recommendedNode.problems.length > 0) {
        const picked =
          this.recommendedNode.problems.find((p) => p.userStatus === 'attempted') ||
          this.recommendedNode.problems.find((p) => p.userStatus !== 'ac') ||
          this.recommendedNode.problems[0];
        return picked
          ? { problemId: picked.problemId, title: picked.title, trainingId: picked.trainingId }
          : null;
      }
      return null;
    },
    heroTitle() {
      if (!this.guide.authenticated) {
        if (this.recommendedNode) {
          return this.$i18n.t('m.Guide_Skill_Hero_Start_Title', {
            title: this.recommendedNode.title,
          });
        }
        return this.$i18n.t('m.Guide_Skill_Hero_Guest_Title');
      }
      if (this.guide.nextAction && this.guide.nextAction.reason === 'all_done') {
        return this.$i18n.t('m.Guide_Skill_Hero_All_Done');
      }
      if (this.guide.doneNodeCount === 0 && this.recommendedNode) {
        return this.$i18n.t('m.Guide_Skill_Hero_Start_Title', {
          title: this.recommendedNode.title,
        });
      }
      if (this.recommendedNode) {
        const rem = this.getRemainingCount(this.recommendedNode);
        if (rem > 0) {
          return this.$i18n.t('m.Guide_Skill_Hero_Next_With_Rem', {
            title: this.recommendedNode.title,
            rem,
          });
        }
        return this.$i18n.t('m.Guide_Skill_Hero_Next_Title', {
          title: this.recommendedNode.title,
        });
      }
      return this.$i18n.t('m.Guide_Skill_Hero_Guest_Title');
    },
    heroPrimaryBtnText() {
      if (!this.guide.authenticated) {
        return this.$i18n.t('m.Guide_Btn_Login_Sync');
      }
      if (this.recommendedNode) {
        return this.$i18n.t('m.Guide_Skill_Hero_Cta', { title: this.recommendedNode.title });
      }
      return this.$i18n.t('m.Guide_Btn_Go_Problem_Bank');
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
    activeJudgeInfo() {
      return this.judgeStatuses.find((j) => j.code === this.selectedJudgeCode) || this.judgeStatuses[1];
    },
    langDisplayName() {
      return this.formatLangDisplayName(this.selectedLang);
    },
    currentIoCode() {
      const sc = this.ioTemplates[this.selectedIoScenario] || this.ioTemplates.single;
      return sc[this.selectedLang] || sc.cpp;
    },
    activeNode() {
      return this.activeNodeId != null ? this.treeLayout.nodeById[this.activeNodeId] || null : null;
    },
    activeFrontier() {
      return this.activeFrontierStageId != null
        ? this.treeLayout.frontierByStageId[this.activeFrontierStageId] || null
        : null;
    },
    activeFrontierParentNode() {
      return this.activeFrontier
        ? this.treeLayout.nodeById[this.activeFrontier.parentId] || null
        : null;
    },
    activeNodePrerequisites() {
      if (!this.activeNode || !this.activeNode.prerequisiteIds) return [];
      return this.activeNode.prerequisiteIds
        .map((id) => this.treeLayout.nodeById[id])
        .filter(Boolean);
    },
    activeNodeChildren() {
      if (!this.activeNode) return [];
      const childIds = this.treeLayout.childrenById[this.activeNode.id] || [];
      return childIds.map((id) => this.treeLayout.nodeById[id]).filter(Boolean);
    },
    activeNodeFrontier() {
      if (!this.activeNode) return null;
      return (
        this.treeLayout.frontierByParentId[this.activeNode.id] ||
        this.treeLayout.frontierByStageId[this.activeNode.stageId] ||
        null
      );
    },
    activeNodeParsedObjectives() {
      return parseObjectivesAndPitfalls(this.activeNode ? this.activeNode.objectives : []);
    },
    activeNodeMasterySummary() {
      const node = this.activeNode;
      if (!node) return '';
      if (node.visualStatus === 'done') {
        return this.$i18n.t('m.Guide_Skill_Chain_Done');
      }
      if (node.visualStatus === 'locked') {
        return this.$i18n.t('m.Guide_Skill_Status_Locked');
      }
      if (node.totalCount > 0) {
        const need = this.getRequiredCount(node);
        const rem = Math.max(0, need - (node.acCount || 0));
        return this.$i18n.t('m.Guide_Skill_Chain_Need', {
          rem,
          ac: node.acCount || 0,
          need,
        });
      }
      if (this.hasBoundTags(node) && node.tagMasteryTarget > 0) {
        return this.$i18n.t('m.Guide_Skill_Chain_Tag_Need', {
          ac: node.tagAcCount || 0,
          target: node.tagMasteryTarget,
        });
      }
      return this.$i18n.t('m.Guide_Node_Unbound');
    },
    availableNodeTemplateLangs() {
      if (!this.activeNode) return [];
      const langs = [];
      if (this.hasTemplateContent(this.activeNode.templateCpp)) langs.push('cpp');
      if (this.hasTemplateContent(this.activeNode.templatePython)) langs.push('python');
      if (this.hasTemplateContent(this.activeNode.templateJava)) langs.push('java');
      return langs;
    },
    effectiveNodeTemplateLang() {
      if (this.availableNodeTemplateLangs.length === 0) return null;
      if (this.availableNodeTemplateLangs.includes(this.selectedLang)) {
        return this.selectedLang;
      }
      return this.availableNodeTemplateLangs[0];
    },
    effectiveNodeTemplateLangName() {
      return this.formatLangDisplayName(this.effectiveNodeTemplateLang || this.selectedLang);
    },
    activeNodeTemplate() {
      if (!this.activeNode || !this.effectiveNodeTemplateLang) return '';
      if (this.effectiveNodeTemplateLang === 'python') {
        return this.activeNode.templatePython || '';
      }
      if (this.effectiveNodeTemplateLang === 'java') {
        return this.activeNode.templateJava || '';
      }
      return this.activeNode.templateCpp || '';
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
    searchKeyword() {
      this.searchMatchCursor = 0;
    },
    '$route.query.node'() {
      if (this.treeLayout.positionedNodes.length > 0) {
        this.consumeRouteTargetNode();
      }
    },
  },
  methods: {
    handleWindowResize() {
      this.viewportWidth = window.innerWidth;
      this.clampPan();
    },
    fetchLearningGuide() {
      this.loading = true;
      api.getLearningGuide().then(
        (res) => {
          const data = res.data.data || {};
          this.guide = Object.assign({}, this.guide, data);
          if (this.activeBranch !== 'all') {
            const exists = (this.guide.stages || []).some((s) => String(s.id) === this.activeBranch);
            if (!exists) this.activeBranch = 'all';
          }
          if (
            this.drawerMode === 'node' &&
            this.activeNodeId != null &&
            !this.treeLayout.nodeById[this.activeNodeId]
          ) {
            this.closeDrawer();
          }
          this.$nextTick(() => {
            if (!this.initialViewApplied && this.treeLayout.positionedNodes.length > 0) {
              this.initialViewApplied = true;
              this.panX = 12;
              this.panY = 10;
              this.zoom = this.viewportWidth < 768 ? 0.68 : 0.88;
              this.clampPan();
            }
            this.consumeRouteTargetNode();
          });
          this.loading = false;
        },
        () => {
          this.loading = false;
        }
      );
    },
    // ==================== Pan & Zoom Camera ====================
    triggerSmoothTransform() {
      this.smoothTransform = true;
      if (this.smoothTimer) clearTimeout(this.smoothTimer);
      this.smoothTimer = setTimeout(() => {
        this.smoothTransform = false;
      }, 260);
    },
    clampPan(nextX = this.panX, nextY = this.panY, targetZoom = this.zoom) {
      const vp = this.$refs.treeViewport;
      if (!vp) {
        this.panX = nextX;
        this.panY = nextY;
        return;
      }
      const vw = vp.clientWidth;
      const vh = vp.clientHeight;
      const cw = this.treeLayout.canvasWidth * targetZoom;
      const ch = this.treeLayout.canvasHeight * targetZoom;
      const pad = 96;
      const minX = Math.min(pad, vw - cw - pad);
      const maxX = Math.max(pad, vw - cw > 0 ? Math.round((vw - cw) / 2) + pad : pad);
      const minY = Math.min(pad, vh - ch - pad);
      const maxY = Math.max(pad, vh - ch > 0 ? Math.round((vh - ch) / 2) + pad : pad);
      this.panX = Math.round(Math.max(minX, Math.min(maxX, nextX)));
      this.panY = Math.round(Math.max(minY, Math.min(maxY, nextY)));
    },
    onViewportMouseDown(e) {
      if (e.button !== 0) return;
      this.smoothTransform = false;
      this.pointerDown = true;
      this.isDragging = false;
      this.dragStartX = e.clientX;
      this.dragStartY = e.clientY;
      this.originPanX = this.panX;
      this.originPanY = this.panY;
    },
    onWindowMouseMove(e) {
      if (!this.pointerDown) return;
      const dx = e.clientX - this.dragStartX;
      const dy = e.clientY - this.dragStartY;
      if (!this.isDragging && Math.hypot(dx, dy) > DRAG_THRESHOLD_PX) {
        this.isDragging = true;
        this.hoveredId = null;
      }
      if (this.isDragging) {
        this.clampPan(this.originPanX + dx, this.originPanY + dy, this.zoom);
      }
    },
    onWindowMouseUp() {
      if (!this.pointerDown) return;
      const dragged = this.isDragging;
      this.pointerDown = false;
      this.isDragging = false;
      if (dragged) {
        this.suppressNextClick = true;
        setTimeout(() => {
          this.suppressNextClick = false;
        }, 0);
      }
    },
    onViewportTouchStart(e) {
      if (!e.touches || e.touches.length !== 1) return;
      this.smoothTransform = false;
      this.pointerDown = true;
      this.isDragging = false;
      this.dragStartX = e.touches[0].clientX;
      this.dragStartY = e.touches[0].clientY;
      this.originPanX = this.panX;
      this.originPanY = this.panY;
    },
    onViewportTouchMove(e) {
      if (!this.pointerDown || !e.touches || e.touches.length !== 1) return;
      const dx = e.touches[0].clientX - this.dragStartX;
      const dy = e.touches[0].clientY - this.dragStartY;
      if (!this.isDragging && Math.hypot(dx, dy) > DRAG_THRESHOLD_PX) {
        this.isDragging = true;
        this.hoveredId = null;
      }
      if (this.isDragging) {
        e.preventDefault();
        this.clampPan(this.originPanX + dx, this.originPanY + dy, this.zoom);
      }
    },
    onViewportTouchEnd() {
      this.onWindowMouseUp();
    },
    onViewportWheel(e) {
      if (e.ctrlKey || e.metaKey) {
        e.preventDefault();
        const vp = this.$refs.treeViewport;
        if (!vp) return;
        const rect = vp.getBoundingClientRect();
        const mx = e.clientX - rect.left;
        const my = e.clientY - rect.top;
        const factor = e.deltaY < 0 ? 1.1 : 0.91;
        this.applyZoomAround(this.zoom * factor, mx, my, false);
      } else if (e.shiftKey) {
        e.preventDefault();
        this.smoothTransform = false;
        this.clampPan(this.panX - e.deltaY, this.panY, this.zoom);
      }
    },
    applyZoomAround(nextZoom, anchorX, anchorY, animate = true) {
      const clamped = Math.max(MIN_ZOOM, Math.min(MAX_ZOOM, Number(nextZoom.toFixed(3))));
      if (Math.abs(clamped - this.zoom) < 0.001) return;
      const worldX = (anchorX - this.panX) / this.zoom;
      const worldY = (anchorY - this.panY) / this.zoom;
      const newPanX = anchorX - worldX * clamped;
      const newPanY = anchorY - worldY * clamped;
      if (animate) this.triggerSmoothTransform();
      else this.smoothTransform = false;
      this.zoom = clamped;
      this.clampPan(newPanX, newPanY, clamped);
    },
    stepZoom(delta) {
      const vp = this.$refs.treeViewport;
      const cx = vp ? vp.clientWidth / 2 : 500;
      const cy = vp ? vp.clientHeight / 2 : 300;
      this.applyZoomAround(this.zoom + delta, cx, cy, true);
    },
    resetZoom() {
      const vp = this.$refs.treeViewport;
      const cx = vp ? vp.clientWidth / 2 : 500;
      const cy = vp ? vp.clientHeight / 2 : 300;
      this.applyZoomAround(1.0, cx, cy, true);
    },
    fitAllToViewport() {
      const vp = this.$refs.treeViewport;
      if (!vp) return;
      const vw = vp.clientWidth;
      const vh = vp.clientHeight;
      const padX = 16;
      const topReserve = 12;
      const bottomReserve = this.viewportWidth < 768 ? 14 : 36;
      const availW = Math.max(200, vw - padX * 2);
      const availH = Math.max(200, vh - topReserve - bottomReserve);
      const scaleX = availW / this.treeLayout.canvasWidth;
      const scaleY = availH / this.treeLayout.canvasHeight;
      const targetZoom = Math.max(MIN_ZOOM, Math.min(1.0, Math.min(scaleX, scaleY)));
      this.triggerSmoothTransform();
      this.zoom = Number(targetZoom.toFixed(3));
      const scaledW = this.treeLayout.canvasWidth * this.zoom;
      const scaledH = this.treeLayout.canvasHeight * this.zoom;
      this.panX = Math.round((vw - scaledW) / 2);
      this.panY = Math.round(topReserve + (availH - scaledH) / 2);
    },
    panToCanvasPoint(worldX, worldY, targetZoom = null) {
      const vp = this.$refs.treeViewport;
      if (!vp) return;
      const z = targetZoom != null ? targetZoom : Math.max(0.82, this.zoom);
      this.triggerSmoothTransform();
      this.zoom = z;
      const targetX = vp.clientWidth / 2 - worldX * z;
      const targetY = vp.clientHeight / 2 - worldY * z;
      this.clampPan(targetX, targetY, z);
    },
    panToNode(node, targetZoom = 0.96) {
      if (!node) return;
      this.panToCanvasPoint(node.x + node.w / 2, node.y + node.h / 2, targetZoom);
    },
    jumpToNextSearchMatch() {
      if (!this.hasActiveSearch) return;
      const matches = this.searchMatchedNodes;
      if (matches.length === 0) {
        myMessage.info(this.$i18n.t('m.Guide_Skill_Search_Not_Found', { kw: this.searchKeyword }));
        return;
      }
      const target = matches[this.searchMatchCursor % matches.length];
      this.searchMatchCursor = (this.searchMatchCursor + 1) % matches.length;
      this.activeBranch = 'all';
      this.panToNode(target, 0.96);
    },
    // ==================== Node & Unlock Helpers ====================
    effectiveDoneForNode(node) {
      const total = this.guide.doneNodeCount || 0;
      if (!node) return total;
      return node.visualStatus === 'done' ? Math.max(0, total - 1) : total;
    },
    isMinDoneMet(node) {
      if (!node || !(node.minDoneNodes > 0)) return true;
      return this.effectiveDoneForNode(node) >= node.minDoneNodes;
    },
    hasTemplateContent(tpl) {
      return Boolean(tpl && String(tpl).trim().length > 0);
    },
    formatLangDisplayName(lang) {
      return lang === 'cpp' ? 'C++' : lang === 'python' ? 'Python' : 'Java';
    },
    hasBoundTags(node) {
      return Boolean(node && node.tagIds && String(node.tagIds).trim().length > 0);
    },
    getRequiredCount(node) {
      if (!node) return 0;
      if (typeof node.requiredCount === 'number' && node.requiredCount >= 0) {
        return node.requiredCount;
      }
      if (node.totalCount > 0) {
        const threshold = node.passThreshold || 75;
        for (let k = 1; k <= node.totalCount; k++) {
          if (Math.min(100, Math.round((k * 100) / node.totalCount)) >= threshold) {
            return k;
          }
        }
        return node.totalCount;
      }
      return this.hasBoundTags(node) ? node.tagMasteryTarget || 0 : 0;
    },
    getRemainingCount(node) {
      if (!node || node.visualStatus === 'done') return 0;
      if (node.totalCount > 0) {
        return Math.max(0, this.getRequiredCount(node) - (node.acCount || 0));
      }
      if (this.hasBoundTags(node) && node.tagMasteryTarget > 0) {
        return Math.max(0, node.tagMasteryTarget - (node.tagAcCount || 0));
      }
      return 0;
    },
    formatNodeCounter(node) {
      if (node.totalCount > 0) {
        return `${node.acCount || 0}/${node.totalCount}`;
      }
      if (this.hasBoundTags(node) && node.tagMasteryTarget > 0) {
        return `${node.tagAcCount || 0}/${node.tagMasteryTarget}`;
      }
      return '0/0';
    },
    isRecommendedNode(node) {
      return Boolean(
        this.recommendedNode &&
          this.recommendedNode.id === node.id &&
          node.visualStatus !== 'done'
      );
    },
    isEdgeInBranch(edge) {
      return this.branchRelatedIds.has(edge.fromId) && this.branchRelatedIds.has(edge.toId);
    },
    getHighlightedEdgeClass(edge) {
      if (this.hoverRelations.childEdges.has(edge.key)) {
        return 'is-child-edge';
      }
      return edge.statusClass === 'edge-done' ? 'is-ancestor-done-edge' : 'is-ancestor-edge';
    },
    getHighlightedEdgeMarker(edge) {
      if (this.hoverRelations.childEdges.has(edge.key)) {
        return 'url(#arrow-child)';
      }
      return edge.statusClass === 'edge-done' ? 'url(#arrow-done)' : 'url(#arrow-unlocked)';
    },
    selectBranch(branchKey) {
      this.activeBranch = branchKey;
      if (branchKey === 'all') return;
      const track = this.treeLayout.tracks.find((t) => t.stageKey === branchKey);
      if (!track) return;
      const trackNodes = this.treeLayout.positionedNodes.filter((n) => n.stageKey === branchKey);
      const minX = trackNodes.length > 0 ? Math.min(...trackNodes.map((n) => n.x)) : 200;
      const maxX = trackNodes.length > 0 ? Math.max(...trackNodes.map((n) => n.x + n.w)) : 800;
      this.panToCanvasPoint((minX + maxX) / 2, track.top + track.height / 2, Math.max(0.84, this.zoom));
    },
    handleTrackLabelClick(stageKey) {
      if (this.suppressNextClick) return;
      this.selectBranch(this.activeBranch === stageKey ? 'all' : stageKey);
    },
    setHover(nodeId) {
      if (this.isDragging) return;
      this.hoveredId = nodeId;
    },
    handleNodeClick(node) {
      if (this.suppressNextClick) return;
      this.openNodeDrawer(node);
    },
    handleFrontierClick(frontier) {
      if (this.suppressNextClick) return;
      this.openFrontierDrawer(frontier);
    },
    toggleTool(key) {
      this.openToolKey = this.openToolKey === key ? null : key;
    },
    handleLangChange(lang) {
      localStorage.setItem(GUIDE_LANG_STORAGE_KEY, lang);
    },
    setLang(lang) {
      this.selectedLang = lang;
      localStorage.setItem(GUIDE_LANG_STORAGE_KEY, lang);
    },
    handleHeroPrimaryAction() {
      if (!this.guide.authenticated) {
        this.$store.dispatch('changeModalStatus', { visible: true });
        return;
      }
      if (this.recommendedNode) {
        this.openNodeDrawer(this.recommendedNode);
        return;
      }
      this.goProblemBank();
    },
    focusRecommended() {
      if (!this.recommendedNode) return;
      this.activeBranch = 'all';
      this.panToNode(this.recommendedNode, 0.96);
      myMessage.success(
        this.$i18n.t('m.Guide_Skill_Focused_Msg', { title: this.recommendedNode.title })
      );
    },
    openNodeDrawer(node) {
      if (!node) return;
      this.drawerMode = 'node';
      this.activeNodeId = node.id;
      this.activeFrontierStageId = null;
      this.drawerVisible = true;
    },
    openFrontierDrawer(frontier) {
      if (!frontier) return;
      this.drawerMode = 'frontier';
      this.activeFrontierStageId = frontier.stageId;
      this.activeNodeId = null;
      this.drawerVisible = true;
    },
    closeDrawer() {
      this.drawerVisible = false;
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
    visualStatusTagType(status) {
      if (status === 'done') return 'success';
      if (status === 'doing' || status === 'unlocked') return '';
      return 'info';
    },
    visualStatusText(status) {
      if (status === 'done') return this.$i18n.t('m.Guide_Skill_Status_Done');
      if (status === 'doing') return this.$i18n.t('m.Guide_Skill_Status_Doing');
      if (status === 'unlocked') return this.$i18n.t('m.Guide_Skill_Status_Unlocked');
      return this.$i18n.t('m.Guide_Skill_Status_Locked');
    },
    consumeRouteTargetNode() {
      const rawNode = this.$route && this.$route.query && this.$route.query.node;
      if (!rawNode) return;
      const targetId = Number(rawNode);
      const targetNode =
        !Number.isNaN(targetId) && targetId > 0 ? this.treeLayout.nodeById[targetId] : null;
      const nextQuery = Object.assign({}, this.$route.query);
      delete nextQuery.node;
      this.$router.replace({ path: this.$route.path, query: nextQuery }).catch(() => {});
      if (!targetNode) return;
      this.panToNode(targetNode, 0.96);
      this.openNodeDrawer(targetNode);
    },
    goProblem(problemId, trainingId, nodeId) {
      const resolvedNodeId = nodeId != null ? nodeId : this.activeNode && this.activeNode.id;
      const query = resolvedNodeId ? { guideNode: String(resolvedNodeId) } : undefined;
      if (trainingId && this.isAuthenticated) {
        this.$router.push({
          name: 'TrainingProblemDetails',
          params: { trainingID: trainingId, problemID: problemId },
          query,
        });
      } else {
        this.$router.push({
          name: 'ProblemDetails',
          params: { problemID: problemId },
          query,
        });
      }
    },
    goTraining(trainingId) {
      if (!this.isAuthenticated) {
        this.closeDrawer();
        myMessage.warning(this.$i18n.t('m.Please_login_first'));
        this.$store.dispatch('changeModalStatus', { visible: true });
        return;
      }
      this.closeDrawer();
      this.$router.push({
        name: 'TrainingDetails',
        params: { trainingID: trainingId },
      });
    },
    goProblemBank() {
      this.closeDrawer();
      this.$router.push('/problem');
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
  max-width: 1320px;
  margin: 0 auto 36px auto;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.guide-card {
  border-radius: 8px !important;
  border: 1px solid #ebeef5;
  box-shadow: 0 2px 10px 0 rgba(0, 0, 0, 0.05) !important;
  overflow: hidden;
}

/* ---------------- 1. 顶部精简 Hero ---------------- */
.hero-bar {
  padding: 20px 26px;
  background: linear-gradient(125deg, #ffffff 65%, #f3f9ff 100%);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
}

.hero-left {
  flex: 1;
  min-width: 260px;
}

.hero-meta-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.hero-title {
  margin: 8px 0 4px 0;
  font-size: 20px;
  font-weight: 600;
  color: #303133;
  line-height: 1.4;
}

.hero-sub {
  margin: 0 0 12px 0;
  font-size: 13px;
  color: #606266;
  line-height: 1.55;
}

.hero-progress-row {
  display: flex;
  align-items: center;
  gap: 12px;
  max-width: 440px;
}

.slim-track {
  flex: 1;
  height: 7px;
  border-radius: 99px;
  background: #ebeef5;
  overflow: hidden;
}

.slim-fill {
  height: 100%;
  border-radius: 99px;
  background: #409eff;
  transition: width 0.3s ease;
}

.slim-fill.is-done {
  background: #19be6b;
}

.hero-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.hero-cta-row {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.muted-text {
  font-size: 12px;
  color: #909399;
}

.nowrap {
  white-space: nowrap;
}

/* ---------------- 2. 常用速查工具 ---------------- */
.tool-row {
  padding: 13px 22px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.tool-row-title {
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}

.tool-btn-group {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.tool-drawer-box {
  padding: 16px 22px 20px 22px;
  border-top: 1px solid #ebeef5;
  background: #fafbfc;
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
  background: #ffffff;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 12px 14px;
}

.judge-detail-head {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 6px;
  font-size: 13px;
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

.io-btn-group {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.code-pre {
  margin: 0;
  padding: 12px 14px;
  background: #f8f8f9;
  border: 1px solid #dcdfe6;
  border-radius: 5px;
  font-family: Consolas, Menlo, Courier, monospace;
  font-size: 13px;
  line-height: 1.55;
  overflow-x: auto;
  color: #303133;
}

.rules-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
}

.rule-card {
  border-radius: 6px;
  padding: 12px 14px;
}

.rule-acm {
  background: #f9fcfa;
  border: 1px solid #d8f5e5;
}

.rule-acm .rule-title {
  color: #19be6b;
  font-weight: 600;
  margin-bottom: 6px;
  font-size: 13px;
}

.rule-oi {
  background: #fffbf4;
  border: 1px solid #faecd8;
}

.rule-oi .rule-title {
  color: #e6a23c;
  font-weight: 600;
  margin-bottom: 6px;
  font-size: 13px;
}

.rule-body {
  margin: 0;
  font-size: 13px;
  color: #606266;
  line-height: 1.65;
}

/* ---------------- 3. RimWorld 风格横向可拖拽技能树 ---------------- */
.tree-header {
  padding: 12px 20px;
  border-bottom: 1px solid #ebeef5;
  background: #ffffff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.tree-header-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.tree-search-input {
  width: 220px;
}

.tree-legend {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  font-size: 12px;
  color: #909399;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.legend-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  display: inline-block;
}

.tree-controls {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.zoom-pct-btn {
  min-width: 54px;
  font-family: Consolas, Menlo, monospace;
}

.empty-wrap {
  padding: 32px 24px;
}

/* 可平移缩放视口 */
.tree-viewport {
  position: relative;
  height: 940px;
  overflow: hidden;
  background-color: #f8fafd;
  background-image: radial-gradient(#dce4ef 1px, transparent 1px);
  background-size: 20px 20px;
  cursor: grab;
  user-select: none;
  touch-action: none;
}

.tree-viewport.is-grabbing {
  cursor: grabbing;
}

.tree-stage {
  position: absolute;
  top: 0;
  left: 0;
  transform-origin: 0 0;
  will-change: transform;
}

.tree-stage.is-smooth {
  transition: transform 0.24s cubic-bezier(0.22, 1, 0.36, 1);
}

/* 纵向时代列背景带 */
.col-band {
  position: absolute;
  top: 0;
  pointer-events: none;
  border-right: 1px dashed rgba(203, 213, 225, 0.55);
}

.col-band.is-even {
  background: rgba(238, 244, 252, 0.42);
}

.col-band.is-frontier {
  background: linear-gradient(90deg, rgba(236, 245, 255, 0.32) 0%, rgba(236, 245, 255, 0) 100%);
  border-right: none;
}

/* 顶部时代列头 */
.tier-header {
  position: absolute;
  top: 12px;
  height: 28px;
  line-height: 26px;
  text-align: center;
  font-size: 12px;
  font-weight: 600;
  color: #495060;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid #dfe6f0;
  border-radius: 6px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.03);
  pointer-events: none;
  box-sizing: border-box;
}

.tier-header.is-frontier {
  border-style: dashed;
  border-color: #a6c9ee;
  color: #409eff;
  background: rgba(244, 249, 255, 0.92);
}

/* 横向专题泳道 */
.track-band {
  position: absolute;
  left: 16px;
  border-radius: 8px;
  background: rgba(255, 255, 255, 0.58);
  border: 1px solid #e6ecf4;
  border-left-width: 3.5px;
  box-sizing: border-box;
  transition: opacity 0.18s ease, border-color 0.18s ease, background-color 0.18s ease;
  pointer-events: none;
}

.track-band.is-track-focus {
  background: rgba(244, 249, 255, 0.72);
  border-color: #b3d8ff;
}

.track-band.is-track-dim {
  opacity: 0.38;
}

.track-label-box {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 136px;
  padding: 10px 12px;
  border-right: 1px solid #e6ecf4;
  border-radius: 4px 0 0 4px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 8px;
  pointer-events: auto;
  cursor: pointer;
  transition: filter 0.15s ease;
}

.track-label-box:hover {
  filter: brightness(0.97);
}

.track-label-title {
  font-size: 13px;
  font-weight: 600;
  line-height: 1.35;
}

.track-label-progress {
  display: flex;
  align-items: center;
  gap: 6px;
}

.track-mini-bar {
  flex: 1;
  height: 4px;
  border-radius: 99px;
  background: rgba(144, 147, 153, 0.2);
  overflow: hidden;
}

.track-mini-fill {
  height: 100%;
  border-radius: 99px;
  transition: width 0.25s ease;
}

.track-label-stat {
  font-size: 11px;
  font-family: Consolas, Menlo, monospace;
  color: #606266;
}

/* SVG 依赖连线 */
.tree-svg {
  position: absolute;
  top: 0;
  left: 0;
  pointer-events: none;
  overflow: visible;
}

.tree-edge {
  fill: none;
  stroke-width: 1.8;
  stroke-linecap: round;
  stroke-linejoin: round;
  transition: opacity 0.16s ease, stroke-width 0.16s ease, stroke 0.16s ease;
}

.tree-edge.edge-done {
  stroke: #19be6b;
  opacity: 0.78;
}

.tree-edge.edge-unlocked {
  stroke: #409eff;
  opacity: 0.72;
}

.tree-edge.edge-locked {
  stroke: #c4cddb;
  stroke-dasharray: 4 3;
  opacity: 0.46;
}

.tree-edge.is-cross-track {
  stroke-width: 1.4;
  opacity: 0.28;
}

.tree-edge.edge-done.is-cross-track {
  opacity: 0.42;
}

.tree-edge.is-branch-dim {
  opacity: 0.08 !important;
}

.tree-edge.is-hover-dim {
  opacity: 0.08 !important;
}

.tree-edge.is-edge-highlighted {
  stroke-dasharray: none !important;
  stroke-width: 2.6;
  opacity: 1 !important;
}

.tree-edge.is-ancestor-edge {
  stroke: #409eff;
}

.tree-edge.is-ancestor-done-edge {
  stroke: #19be6b;
}

.tree-edge.is-child-edge {
  stroke: #67c23a;
}

.frontier-ray {
  fill: none;
  stroke: #b5c6da;
  stroke-width: 1.5;
  stroke-dasharray: 4 4;
  opacity: 0.55;
  transition: opacity 0.16s ease, stroke 0.16s ease;
}

.frontier-ray.is-lit {
  stroke: #73cf9e;
  opacity: 0.8;
}

.frontier-ray.is-hover-active {
  stroke: #409eff;
  stroke-width: 2.2;
  opacity: 1 !important;
}

.frontier-ray.is-branch-dim,
.frontier-ray.is-hover-dim {
  opacity: 0.1 !important;
}

/* RimWorld 风格紧凑科技卡片 */
.skill-node {
  position: absolute;
  box-sizing: border-box;
  background: #ffffff;
  border: 1.5px solid #dcdfe6;
  border-left-width: 3.5px;
  border-radius: 6px;
  padding: 7px 10px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  box-shadow: 0 1px 4px rgba(15, 23, 42, 0.05);
  transition:
    transform 0.14s ease,
    box-shadow 0.14s ease,
    border-color 0.14s ease,
    opacity 0.16s ease,
    background-color 0.16s ease;
  user-select: none;
}

.skill-node.state-done {
  border-color: #7bd6a8;
  border-left-color: #19be6b;
  background: #f4fcf7;
}

.skill-node.state-doing {
  border-color: #79bbff;
  border-left-color: #409eff;
  background: #f2f8ff;
}

.skill-node.state-unlocked {
  border-color: #b3d8ff;
  border-left-color: #409eff;
  background: #ffffff;
}

.skill-node.state-locked {
  border-style: dashed;
  border-left-style: solid;
  border-color: #cfd6e2;
  border-left-color: #b8c2d0;
  background: #f5f7fa;
  opacity: 0.68;
}

.skill-node.is-recommended {
  border-color: #409eff;
  box-shadow: 0 0 0 2.5px rgba(64, 158, 255, 0.22);
}

.skill-node.is-branch-dim {
  opacity: 0.18 !important;
}

.skill-node.is-search-dim {
  opacity: 0.22 !important;
}

.skill-node.is-search-match {
  opacity: 1 !important;
  border-color: #e6a23c !important;
  box-shadow: 0 0 0 3px rgba(230, 162, 60, 0.34);
  z-index: 9;
}

.skill-node.is-hover-dim {
  opacity: 0.24 !important;
}

.skill-node.is-self-hover {
  transform: translateY(-2px);
  opacity: 1 !important;
  z-index: 14;
  border-style: solid;
  border-color: #409eff;
  box-shadow: 0 6px 16px rgba(64, 158, 255, 0.24);
}

.skill-node.state-done.is-self-hover {
  border-color: #19be6b;
  box-shadow: 0 6px 16px rgba(25, 190, 107, 0.24);
}

.skill-node.state-locked.is-self-hover {
  background: #ffffff;
}

.skill-node.is-ancestor-hi {
  opacity: 1 !important;
  border-style: solid !important;
  border-color: #409eff !important;
  background: #f2f8ff !important;
  box-shadow: 0 0 0 2.5px rgba(64, 158, 255, 0.24);
  z-index: 11;
}

.skill-node.state-done.is-ancestor-hi {
  border-color: #19be6b !important;
  background: #eefbf3 !important;
  box-shadow: 0 0 0 2.5px rgba(25, 190, 107, 0.24);
}

.skill-node.is-child-hi {
  opacity: 1 !important;
  border-style: solid !important;
  border-color: #67c23a !important;
  box-shadow: 0 0 0 2px rgba(103, 194, 58, 0.22);
  z-index: 10;
}

.node-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.node-name {
  font-size: 12.5px;
  font-weight: 600;
  color: #303133;
  line-height: 1.3;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.skill-node.state-locked .node-name {
  color: #707885;
  font-weight: 500;
}

.node-status-icon {
  width: 17px;
  height: 17px;
  border-radius: 50%;
  flex-shrink: 0;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-size: 10.5px;
  font-weight: 700;
}

.icon-done {
  background: #19be6b;
  color: #fff;
}

.icon-doing {
  background: #409eff;
  color: #fff;
}

.icon-unlocked {
  background: #ecf5ff;
  color: #409eff;
  border: 1px solid #b3d8ff;
}

.icon-locked {
  background: #eef1f6;
  color: #a8b2c0;
  font-size: 9.5px;
}

.node-bottom {
  display: flex;
  align-items: center;
  gap: 7px;
}

.node-mini-bar {
  flex: 1;
  height: 4px;
  border-radius: 99px;
  background: #ebeef5;
  overflow: hidden;
}

.node-mini-fill {
  height: 100%;
  border-radius: 99px;
  background: #409eff;
  transition: width 0.25s;
}

.skill-node.state-done .node-mini-fill {
  background: #19be6b;
}

.node-meta-num {
  font-size: 11px;
  color: #909399;
  font-family: Consolas, Menlo, monospace;
  white-space: nowrap;
}

.node-gate-pill {
  font-size: 10.5px;
  padding: 0 5px;
  line-height: 16px;
  border-radius: 4px;
  white-space: nowrap;
  font-weight: 500;
}

.node-gate-pill.is-unmet {
  background: #fdf6ec;
  border: 1px solid #f5dab1;
  color: #cf8c25;
}

.node-float-badge {
  position: absolute;
  top: -9px;
  right: 8px;
  font-size: 10.5px;
  font-weight: 600;
  padding: 0 6px;
  border-radius: 99px;
  line-height: 16px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.1);
}

.badge-rec {
  background: #409eff;
  color: #ffffff;
}

.badge-weak {
  background: #e6a23c;
  color: #ffffff;
}

/* 最右侧进阶延伸卡片 */
.frontier-node {
  position: absolute;
  box-sizing: border-box;
  padding: 8px 11px;
  border-radius: 6px;
  border: 1.5px dashed #b9cde2;
  background: rgba(255, 255, 255, 0.78);
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  cursor: pointer;
  transition: transform 0.15s ease, border-color 0.15s ease, box-shadow 0.15s ease, opacity 0.16s ease;
  user-select: none;
}

.frontier-node:hover {
  transform: translateY(-2px);
  border-color: #409eff;
  background: #ffffff;
  box-shadow: 0 5px 14px rgba(64, 158, 255, 0.14);
}

.frontier-node.is-parent-done {
  border-color: #7bd6a8;
  background: rgba(244, 252, 247, 0.88);
}

.frontier-node.is-branch-dim,
.frontier-node.is-hover-dim {
  opacity: 0.2 !important;
}

.frontier-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.frontier-primary {
  font-size: 12px;
  font-weight: 600;
  color: #495060;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.frontier-more-icon {
  width: 17px;
  height: 17px;
  border-radius: 50%;
  border: 1px dashed #c0cedd;
  color: #909399;
  font-size: 10.5px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.frontier-secondary {
  font-size: 11px;
  color: #909399;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

/* 缩放比例 < 70% 语义降噪模式：隐藏进度条，放大知识点标题提升小比例可读性 */
.tree-stage.is-compact-zoom .skill-node {
  justify-content: center;
  padding: 4px 8px;
}

.tree-stage.is-compact-zoom .skill-node .node-bottom {
  display: none;
}

.tree-stage.is-compact-zoom .skill-node .node-top {
  align-items: center;
  gap: 5px;
}

.tree-stage.is-compact-zoom .skill-node .node-name {
  font-size: 17px;
  font-weight: 700;
  line-height: 1.22;
  white-space: normal;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: break-word;
}

.tree-stage.is-compact-zoom .skill-node .node-status-icon {
  width: 20px;
  height: 20px;
  font-size: 12px;
}

.tree-stage.is-compact-zoom .node-float-badge {
  font-size: 12px;
  padding: 1px 8px;
  top: -11px;
}

.tree-stage.is-compact-zoom .frontier-node {
  justify-content: center;
  padding: 4px 8px;
}

.tree-stage.is-compact-zoom .frontier-secondary {
  display: none;
}

.tree-stage.is-compact-zoom .frontier-primary {
  font-size: 16px;
  font-weight: 600;
  line-height: 1.22;
  white-space: normal;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.tree-stage.is-compact-zoom .track-label-title {
  font-size: 17px;
  line-height: 1.25;
}

.tree-stage.is-compact-zoom .track-label-progress {
  display: none;
}

.tree-stage.is-compact-zoom .tier-header {
  font-size: 15px;
}

/* 左下角 RimWorld 风格实时悬停情报条 */
.hover-hud {
  position: absolute;
  left: 16px;
  bottom: 16px;
  max-width: min(640px, calc(100% - 32px));
  background: rgba(255, 255, 255, 0.96);
  border: 1px solid #d9e6f5;
  border-radius: 8px;
  padding: 10px 14px;
  box-shadow: 0 6px 20px rgba(15, 23, 42, 0.1);
  pointer-events: none;
  z-index: 30;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.hover-hud-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.hover-hud-track {
  font-size: 11px;
  font-weight: 600;
  padding: 1px 7px;
  border-radius: 4px;
}

.hover-hud-title {
  font-size: 13.5px;
  color: #303133;
}

.hover-hud-brief {
  font-size: 12px;
  color: #606266;
}

.hover-hud-meta {
  font-size: 12px;
  color: #606266;
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
}

.hud-rel-item {
  color: #409eff;
}

.hud-rel-item.is-done {
  color: #19be6b;
}

.hud-gate {
  color: #cf8c25;
  font-weight: 500;
}

.hud-gate.is-met {
  color: #19be6b;
}

.hud-child-item {
  color: #67c23a;
}

/* 右下角画布操作提示 */
.viewport-hint {
  position: absolute;
  right: 14px;
  bottom: 12px;
  padding: 4px 10px;
  border-radius: 99px;
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid #e4e7ed;
  font-size: 11.5px;
  color: #909399;
  pointer-events: none;
  z-index: 20;
}

/* ---------------- 4. 节点 & 进阶延伸抽屉 ---------------- */
.drawer-shell {
  height: 100%;
  display: flex;
  flex-direction: column;
}

.drawer-header {
  flex-shrink: 0;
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
  flex-wrap: wrap;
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
  min-height: 0;
  overflow-y: auto;
  padding: 20px 22px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.drawer-body > * {
  flex-shrink: 0;
}

.drawer-footer {
  flex-shrink: 0;
  padding: 12px 22px;
  border-top: 1px solid #ebeef5;
  background: #fafbfc;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.chain-box {
  background: #f8fbff;
  border: 1px solid #d9ecff;
  border-radius: 6px;
  padding: 12px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 12px;
}

.chain-progress-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
}

.chain-summary-text {
  color: #303133;
  font-size: 13px;
}

.chain-pct {
  font-family: Consolas, Menlo, monospace;
  color: #409eff;
  font-weight: 600;
}

.chain-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 2px;
}

.root-prereq-ok {
  color: #19be6b;
  font-weight: 500;
}

.gate-status-badge {
  padding: 2px 8px;
  border-radius: 4px;
  font-weight: 500;
}

.gate-status-badge.is-met {
  background: #f0f9eb;
  border: 1px solid #b7ebcf;
  color: #19be6b;
}

.gate-status-badge.is-unmet {
  background: #fdf6ec;
  border: 1px solid #f5dab1;
  color: #cf8c25;
}

.chain-chip {
  padding: 2px 8px;
  border-radius: 4px;
  cursor: pointer;
  border: 1px solid #dcdfe6;
  background: #fff;
  color: #495060;
  transition: all 0.15s;
}

.chain-chip:hover {
  border-color: #409eff;
  color: #409eff;
}

.chain-chip.is-done {
  border-color: #b7ebcf;
  background: #f0f9eb;
  color: #19be6b;
}

.chain-chip.is-frontier-chip {
  border-style: dashed;
  border-color: #8cc5ff;
  background: #f5faff;
  color: #409eff;
}

.drawer-block-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 8px;
}

.drawer-block-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 6px;
}

.drawer-block-head .drawer-block-title {
  margin-bottom: 0;
}

.tier-group {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  overflow: hidden;
}

.prob-row {
  padding: 10px 12px;
  border-bottom: 1px solid #f2f4f7;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 13px;
}

.prob-row:last-child {
  border-bottom: none;
}

.prob-row:hover {
  background: #f5faff;
}

.prob-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
  flex: 1;
  cursor: pointer;
}

.prob-status-tag {
  flex-shrink: 0;
}

.prob-status-dot {
  color: #c0c4cc;
  font-size: 13px;
  width: 24px;
  text-align: center;
  flex-shrink: 0;
}

.prob-pid {
  font-family: Consolas, Menlo, monospace;
  color: #409eff;
  font-weight: 600;
  flex-shrink: 0;
}

.prob-title {
  color: #303133;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.prob-title.is-ac {
  color: #19be6b;
}

.prob-right {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.empty-problem-tip {
  font-size: 12.5px;
  color: #909399;
  padding: 12px 14px;
  border: 1px dashed #dcdfe6;
  border-radius: 6px;
  background: #fafbfc;
}

.objectives-list {
  margin: 0;
  padding-left: 18px;
  font-size: 13px;
  color: #606266;
  line-height: 1.8;
}

.pitfall-box {
  background: #fffbf4;
  border: 1px solid #faecd8;
  border-radius: 6px;
  padding: 10px 14px;
  font-size: 13px;
  color: #606266;
  line-height: 1.65;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.pitfall-label {
  color: #e6a23c;
}

.template-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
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

/* Frontier drawer styles */
.frontier-lead-box {
  background: linear-gradient(135deg, #f6faff 0%, #eef6ff 100%);
}

.frontier-lead-text {
  font-size: 13px;
  color: #495060;
  line-height: 1.65;
}

.frontier-dir-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.frontier-dir-card {
  padding: 12px 14px;
  border: 1px solid #e6eef8;
  border-radius: 8px;
  background: #fafcff;
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.frontier-dir-num {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #ecf5ff;
  color: #409eff;
  font-size: 12px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.frontier-dir-name {
  font-size: 13.5px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 2px;
}

.frontier-dir-desc {
  font-size: 12.5px;
  color: #606266;
  line-height: 1.5;
}

.frontier-how-box {
  background: #f8fafc;
  border: 1px dashed #cbdcf0;
  border-radius: 8px;
  padding: 12px 14px;
  font-size: 12.5px;
  color: #606266;
  line-height: 1.7;
}

.frontier-how-title {
  color: #409eff;
  display: block;
  margin-bottom: 4px;
}

@media screen and (max-width: 768px) {
  .hero-bar {
    padding: 16px 18px;
  }
  .hero-right {
    align-items: flex-start;
  }
  .rules-grid {
    grid-template-columns: 1fr;
  }
  .tree-viewport {
    height: 620px;
  }
  .tree-search-input {
    width: 100%;
  }
  .viewport-hint {
    display: none;
  }
}
</style>

<style>
.guide-drawer-wrapper {
  z-index: 2600 !important;
}

.guide-drawer-wrapper .el-drawer__body {
  height: 100%;
  min-height: 0;
  overflow: hidden;
}
</style>
