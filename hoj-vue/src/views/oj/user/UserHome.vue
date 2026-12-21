<template>
  <div class="profile-container" v-loading="loading">
    <template v-if="isWideScreen">
      <el-row :gutter="15">
        <el-col :span="24">
          <el-card>
            <el-row style="display: flex">
              <div style="flex: 0 0 auto">
                <div class="flex-display">
                  <!--头像-->
                  <span>
                  <avatar
                      :username="profile.username"
                      :inline="true"
                      :size="130"
                      color="#FFF"
                      :src="profile.avatar"
                  ></avatar>
                </span>
                  <!--基本信息-->
                  <span class="profile-emphasis">
                  <!--用户名-->
                  <span class="username">
                    {{ profile.username }}
                    <!--性别-->
                    <span class="gender-male male" v-if="profile.gender == 'male'">
                      <i class="fa fa-mars"></i>
                    </span>
                    <span class="gender-male female" v-else-if="profile.gender == 'female'">
                      <i class="fa fa-venus"></i>
                    </span>
                  </span>
                  <br>
                    <!--昵称-->
                  <span class="nickname" v-if="profile.nickname">
                    {{ profile.nickname }}
                  </span>
                  <br><br>
                    <!--头衔-->
                  <span v-if="profile.titleName">
                    <el-tag effect="dark" size="small" :color="profile.titleColor">
                      {{ profile.titleName }}
                    </el-tag>
                  </span>
                </span>
                </div>
              </div>
              <div style="flex: 1; margin: 0 20px">
                <!--个人简介-->
                <div class="signature-body">
                  <Markdown
                      v-if="profile.signature"
                      :isAvoidXss="true"
                      :content="profile.signature">
                  </Markdown>
                  <div class="markdown-body" v-else>
                    <p>{{ $t('m.Not_set_yet') }}</p>
                  </div>
                </div>
              </div>
              <div style="margin-left: auto; text-align: right; line-height: 2;">
                <!--最近上线时间-->
                <el-tooltip
                    :content="profile.recentLoginTime | localtime"
                    placement="top"
                >
                  <el-tag type="success" effect="plain" size="medium">
                    <i class="fa fa-circle">
                      {{
                        $t('m.Recent_login_time')
                      }}{{ profile.recentLoginTime | fromNow }}</i
                    >
                  </el-tag>
                </el-tooltip>
                <br>
                <!--学校-->
                <span class="default-info" v-if="profile.school">
                <i class="fa fa-graduation-cap" aria-hidden="true"></i>
                {{ profile.school }}
              </span>
                <br>
                <!--Github-->
                <span id="icons">
                <a
                    :href="profile.github"
                    v-if="profile.github"
                    class="icon"
                    target="_blank"
                >
                  <i class="fa fa-github"> {{ $t('m.Github') }}</i>
                </a>
              </span>
                <br>
                <!--博客-->
                <span id="icons">
              <a
                  :href="profile.blog"
                  v-if="profile.blog"
                  class="icon"
                  target="_blank"
              >
                <i class="fa fa-share-alt-square"> {{ $t('m.Blog') }}</i>
              </a>
            </span>
              </div>
            </el-row>
          </el-card>
        </el-col>
      </el-row>
      <el-row :gutter="15" class="row-margin-top">
        <el-col :span="5">
          <el-card :body-style="{padding:0}">
            <el-row style="margin: 20px 20px 0 20px">
              <el-col :span="24">
                <!--五个矩形-->
                <el-card shadow="always" class="submission">
                  <div style="display: flex; align-items: center;">
                  <span>
                    <i class="fa fa-th" aria-hidden="true"></i>
                    {{ $t('m.UserHome_Submissions') }}
                  </span>
                    <span class="data-number">{{ profile.total }}</span>
                  </div>
                </el-card>
                <el-card shadow="always" class="solved">
                  <div style="display: flex; align-items: center;">
                  <span>
                    <i class="fa fa-check-circle" aria-hidden="true"></i>
                    {{ $t('m.UserHome_Solved') }}
                  </span>
                    <span class="data-number">{{ profile.solvedList.length }}</span>
                  </div>
                </el-card>
                <el-card shadow="always" class="score">
                  <div style="display: flex; align-items: center;">
                  <span>
                    <i class="fa fa-star" aria-hidden="true"></i>
                    {{ $t('m.UserHome_Score') }}
                  </span>
                    <span class="data-number">{{ getSumScore(profile.scoreList) }}</span>
                  </div>
                </el-card>
                <el-card shadow="always" class="rating">
                  <div style="display: flex; align-items: center;">
                  <span>
                    <i class="fa fa-user-secret" aria-hidden="true"></i>
                    {{ $t('m.UserHome_Rating') }}
                  </span>
                  <span class="data-number" style="cursor: pointer;" @click="openRatingProfile">
                    {{ profile.rating ? profile.rating : '--' }}
                  </span>
                  </div>
                </el-card>
                <el-card shadow="always" class="nowcoder_rating">
                  <div style="display: flex; align-items: center;">
                  <span>
                    <i class="fa fa-user-secret" aria-hidden="true"></i>
                    {{ $t('m.UserHome_Nowcoder_Rating') }}
                  </span>
                    <span class="data-number" style="cursor: pointer;" @click="openNowcoderProfile">
                    {{ profile.nowcoderRating ? profile.nowcoderRating : '--' }}
                  </span>
                  </div>
                </el-card>
              </el-col>
            </el-row>
            <el-divider></el-divider>
            <!--能力知识模型-->
            <el-row>
              <el-tooltip
                  style="text-align: center;color: #409EFF"
                  placement="top"
                  effect="light"
                  :content="$t('m.Model_Explain')">
                <h1 style="margin: 0">{{ $t('m.Tags_Capability') }}</h1>
              </el-tooltip>
              <div style="width: 100%; height: 800px; overflow-y: auto">
                <ECharts :options="modelOption" style="width: 100%" :style="modelHeight" :autoresize="true"></ECharts>
              </div>
            </el-row>
          </el-card>
        </el-col>

        <el-col :span="19">
          <el-row>
            <el-col :span="24">
              <el-card>
                <calendar-heatmap
                    v-if="loadingCalendarHeatmap"
                    :values="calendarHeatmapValue"
                    :end-date="calendarHeatmapEndDate"
                    :tooltipUnit="$t('m.Calendar_Tooltip_Uint')"
                    :locale="calendarHeatLocale"
                    :range-color="['rgb(218, 226, 239)', '#9be9a8', '#40c463', '#30a14e', '#216e39']"
                >
                </calendar-heatmap>
              </el-card>
            </el-col>
          </el-row>

          <el-row :gutter="15" class="row-margin-top">
            <el-col :span="14">
              <!--标签难度饼图-->
              <el-card class="uniform-height" :body-style="{padding:0}">
                <div slot="header">
                <span class="panel-title home-title">
                  <i class="el-icon-pie-chart"></i>
                  {{ $t('m.Tags_Difficulty_Statistics') }}
                </span>
                </div>
                <template v-if="tagDifficultyOption.series[0].data.length && tagDifficultyOption.series[1].data.length">
                  <ECharts :options="tagDifficultyOption" style="height: 350px; width: 100%" :autoresize="true"></ECharts>
                </template>
                <template v-else>
                  <el-empty></el-empty>
                </template>
              </el-card>

              <el-card class="row-margin-top uniform-height" :body-style="{padding: 0}">
                <div slot="header">
                <span class="panel-title home-title">
                  <i class="el-icon-data-analysis"></i>
                  {{ $t('m.Contest_Statistics') }}
                  <el-select
                      v-if="contestData && contestData.length"
                      v-model="contestSelect"
                      placeholder="请选择比赛" style="float: right" size="mini"
                      @change="changeContest"
                  >
                    <el-option
                        v-for="c in contestData"
                        :key="c.contestId"
                        :label="c.contestName"
                        :value="c.order">
                    </el-option>
                  </el-select>
                </span>
                </div>
                <el-row v-if="contestData && contestData.length">
                  <!-- OI -->
                  <template v-if="contestData[contestSelect].contestType">
                    <el-table
                        :data="contestData[contestSelect].oistatistic.statistics"
                        border
                        style="border-top-width: 0; width: 100%">
                      <el-table-column
                          v-for="(pid, index) in contestData[contestSelect].oistatistic.pids"
                          :key="index"
                          align="center"
                      >
                        <template slot="header" slot-scope="scope">
                          <el-tooltip placement="top" effect="light" :enterable="false">
                            <div slot="content">
                              <h2 style="margin: 0;">
                                {{ contestData[contestSelect].oistatistic.statistics[0][index].title }}
                                <el-button
                                    size="mini"
                                    :style="utils.getLevelColor(contestData[contestSelect].oistatistic.statistics[0][index].difficulty)"
                                    style="padding: 5px 10px"
                                >
                                  {{ utils.getLevelName(contestData[contestSelect].oistatistic.statistics[0][index].difficulty) }}
                                </el-button>
                              </h2>
                            </div>
                            <div>{{ pid }}</div>
                          </el-tooltip>
                        </template>
                        <template v-if="contestData[contestSelect].oistatistic.statistics[0][index].status > 0">
                          <div style="backgroundColor: #19BE6B; color: #FFFFFF;">
                            {{ contestData[contestSelect].oistatistic.statistics[0][index].score }}
                            <br>
                            {{ contestData[contestSelect].oistatistic.statistics[0][index].time }}ms
                          </div>
                        </template>
                        <template v-else-if="contestData[contestSelect].oistatistic.statistics[0][index].status < 0">
                          <div style="backgroundColor: #E87272; color: #FFFFFF;"
                               v-if="contestData[contestSelect].oistatistic.statistics[0][index].score === 0">
                            {{ contestData[contestSelect].oistatistic.statistics[0][index].score }}
                            <br>
                            --ms
                          </div>
                          <div style="backgroundColor: #2D8CF0; color: #FFFFFF;"
                               v-else>
                            {{ contestData[contestSelect].oistatistic.statistics[0][index].score }}
                            <br>
                            --ms
                          </div>
                        </template>
                      </el-table-column>
                    </el-table>
                  </template>
                  <!-- ACM -->
                  <template v-else>
                    <el-table :data="contestData[contestSelect].acmstatistic.statistics" border
                              style="border-top-width: 0; width: 100%">
                      <el-table-column
                          v-for="(pid, index) in contestData[contestSelect].acmstatistic.pids"
                          :key="index"
                          align="center"
                      >
                        <template slot="header" slot-scope="scope">
                          <el-tooltip placement="top" effect="light">
                            <div slot="content">
                              <h2 style="margin: 0;">
                                {{ contestData[contestSelect].acmstatistic.statistics[0][index].title }}
                                <el-button
                                    size="mini"
                                    :style="utils.getLevelColor(contestData[contestSelect].acmstatistic.statistics[0][index].difficulty)"
                                    style="padding: 5px 10px"
                                >
                                  {{ utils.getLevelName(contestData[contestSelect].acmstatistic.statistics[0][index].difficulty) }}
                                </el-button>
                              </h2>
                            </div>
                            <div>{{ pid }}</div>
                          </el-tooltip>
                        </template>
                        <template v-if="contestData[contestSelect].acmstatistic.statistics[0][index].total > 0">
                          <div style="backgroundColor: #19BE6B; color: #FFFFFF;">
                            +{{ contestData[contestSelect].acmstatistic.statistics[0][index].total }}
                            <br>
                            ( {{ contestData[contestSelect].acmstatistic.statistics[0][index].time }} min )
                          </div>
                        </template>
                        <template v-else-if="contestData[contestSelect].acmstatistic.statistics[0][index].total < 0">
                          <div style="backgroundColor: #E87272; color: #FFFFFF;">
                            {{ contestData[contestSelect].acmstatistic.statistics[0][index].total }}
                            <br>
                            --
                          </div>
                        </template>
                      </el-table-column>
                    </el-table>
                  </template>
                </el-row>
                <el-empty v-else></el-empty>
                <el-row>
                  <ECharts :options="contestOption" :autoresize="true" style="height: 280px;width: 100%"></ECharts>
                </el-row>
              </el-card>
            </el-col>

            <el-col :span="10">
              <!--最近提交-->
              <el-card class="uniform-height" :body-style="{padding:'8px'}">
                <div slot="header">
                <span class="panel-title home-title">
                  <i class="el-icon-finished"></i>
                  {{ $t('m.Recent_Submissions') }}
                </span>
                </div>
                <template v-if="recentSubmission.length">
                  <el-tooltip
                      v-for="({displayPid, title , status, submitTime, submitId},index) of recentSubmission"
                      :key="index"
                      :class="{'odd-submission': index % 2 === 0}"
                      placement="top"
                      effect="light"
                      open-delay="0.5"
                  >
                    <div slot="content">
                      {{ "Run Id: " + submitId }}
                    </div>
                    <div class="recent-submission-row" @click="goSubmission(submitId)">
                      <span style="margin-left: 10px; font-size: 14px; font-weight: bolder">{{ displayPid + '.' }}</span>
                      <span style="margin-left: 5px; font-size: 18px;">{{ title }}</span>
                      <span style="margin-left: 10px; font-size: 12px; color: #8A8A8E">
                    {{ submitTime | fromNow }}
                  </span>
                      <span style="margin-left: auto; margin-right: 10px;" :class="getStatusColor(status)">
                    {{ JUDGE_STATUS[status].short }}
                  </span>
                    </div>
                  </el-tooltip>
                </template>
                <template v-else>
                  <el-empty></el-empty>
                </template>
              </el-card>


              <el-card class="row-margin-top uniform-height" :body-style="{padding: '0'}">
                <!--未涉足的标签-->
                <div slot="header">
                <span class="panel-title home-title">
                  <i class="el-icon-remove-outline"></i>
                  {{ $t('m.Untouched_Tags') }}
                </span>
                </div>
                <template v-if="profile.unsolvedList.length">
                  <div class="tagScroll">
                    <el-collapse v-model="classificationItem" style="border-width: 0" accordion>
                      <el-collapse-item
                          v-for="({classification, tagList}, index) in profile.untouchedTags"
                          :key="index"
                          :name="index"
                          class="tag-collapse">
                        <div slot="title" style="font-weight: bold; font-size: large">
                          {{ classification ? classification.name : $t('m.Unclassified') }}
                        </div>
                        <el-button
                            v-for="(tag, id) in tagList"
                            :key="id"
                            size="mini"
                            :style="'margin-bottom:10px;color:#FFF;background-color:' + (tag.color ? tag.color : '#409eff')">
                          {{ tag.name }}
                        </el-button>
                      </el-collapse-item>
                    </el-collapse>
                  </div>
                </template>
                <template v-else>
                  <el-empty></el-empty>
                </template>
              </el-card>
            </el-col>
          </el-row>

          <el-row class="row-margin-top">
            <el-col :span="24">
              <el-card :body-style="{padding: 0}">
                <el-collapse v-model="problemListName" accordion>
                  <!--个性化题目推荐-->
                  <el-collapse-item v-if="profile.recommendProblems" name="recommend">
                    <div slot="title" class="collapse-title">
                      <i class="el-icon-stopwatch"></i>
                      {{ $t('m.Recommended_Problems') }}
                    </div>
                    <template v-if="profile.recommendProblems && profile.recommendProblems.length">
                      <el-button
                          v-for="problem of profile.recommendProblems"
                          :key="problem.pid"
                          :style="utils.getLevelColor(problem.difficulty)"
                          class="problem-btn"
                          size="small"
                          @click="goProblem(problem.pid)"
                      >
                        {{ problem.title }}
                      </el-button>
                    </template>
                    <template v-else>
                      <el-empty></el-empty>
                    </template>
                  </el-collapse-item>
                  <!--未通过题目-->
                  <el-collapse-item name="unsolved">
                    <div slot="title" class="collapse-title">
                      <i class="el-icon-circle-close"></i>
                      {{ $t('m.Unsolved_Problems') }}
                    </div>
                    <template v-if="profile.unsolvedList.length">
                      <br>
                      <div class="problem-btn tag-collapse" v-for="problemID of profile.unsolvedList" :key="problemID">
                        <el-button round @click="goProblem(problemID)" size="mini">
                          {{ problemID }}
                        </el-button>
                      </div>
                    </template>
                    <template v-else>
                      <el-empty></el-empty>
                    </template>
                  </el-collapse-item>
                  <!--已通过的题目-->
                  <el-collapse-item name="solved">
                    <div slot="title" class="collapse-title">
                      <i class="el-icon-circle-check"></i>
                      {{ $t('m.Solved_Problems') }}
                    </div>
                    <template v-if="profile.solvedList.length">
                      <div class="problem-btn tag-collapse" v-for="problemID of profile.solvedList" :key="problemID">
                        <el-button round @click="goProblem(problemID)" size="mini">
                          {{ problemID }}
                        </el-button>
                      </div>
                    </template>
                    <template v-else>
                      <el-empty :description="$t('m.UserHome_Not_Data')"></el-empty>
                    </template>
                  </el-collapse-item>
                </el-collapse>
              </el-card>
            </el-col>
          </el-row>
        </el-col>
      </el-row>
    </template>
    <template v-else>
      <!--简介-->
      <el-row :gutter="15" style="margin-top: 90px">
        <div class="avatar-container">
          <avatar
              :username="profile.username"
              :inline="true"
              :size="130"
              color="#FFF"
              :src="profile.avatar"
          ></avatar>
        </div>
        <el-card>
          <div class="recent-login">
            <el-tooltip
                :content="profile.recentLoginTime | localtime"
                placement="top"
            >
              <el-tag type="success" effect="plain" size="medium">
                <i class="fa fa-circle">
                  {{ $t('m.Recent_login_time')
                  }}{{ profile.recentLoginTime | fromNow }}</i
                >
              </el-tag>
            </el-tooltip>
          </div>
          <div class="user-info" style="text-align: center">
            <p>
              <span class="emphasis"
              ><i class="fa fa-user-circle-o" aria-hidden="true"></i>
                {{ profile.username }}</span
              >
              <span class="gender-male male" v-if="profile.gender == 'male'">
            <i class="fa fa-mars"></i>
              </span>
                  <span
                      class="gender-male female"
                      v-else-if="profile.gender == 'female'"
                  >
            <i class="fa fa-venus"></i>
          </span>
            </p>
            <p v-if="profile.titleName">
          <span>
            <el-tag effect="dark" size="small" :color="profile.titleColor">
              {{ profile.titleName }}
            </el-tag>
          </span>
            </p>
            <p v-if="profile.nickname">
            <span>
            <el-tag
                effect="plain"
                size="small"
                :type="nicknameColor(profile.nickname)"
            >
              {{ profile.nickname }}
            </el-tag>
          </span>
            </p>
            <span class="default-info" v-if="profile.school"
            ><i class="fa fa-graduation-cap" aria-hidden="true"></i>
          {{ profile.school }}</span>
            <span id="icons">
          <a
              :href="profile.github"
              v-if="profile.github"
              class="icon"
              target="_blank"
          >
            <i class="fa fa-github"> {{ $t('m.Github') }}</i>
          </a>
          <a
              :href="profile.blog"
              v-if="profile.blog"
              class="icon"
              target="_blank"
          >
            <i class="fa fa-share-alt-square"> {{ $t('m.Blog') }}</i>
          </a>
        </span>
        <!--<el-col :span="24">
          <el-card>
            <el-row style="display: flex">
              <div style="flex: 0 0 auto">
                <div class="flex-display">
                  &lt;!&ndash;头像&ndash;&gt;
                  <span>
                  <avatar
                      :username="profile.username"
                      :inline="true"
                      :size="130"
                      color="#FFF"
                      :src="profile.avatar"
                  ></avatar>
                </span>
                  &lt;!&ndash;基本信息&ndash;&gt;
                  <span class="profile-emphasis">
                  &lt;!&ndash;用户名&ndash;&gt;
                  <span class="username">
                    {{ profile.username }}
                    &lt;!&ndash;性别&ndash;&gt;
                    <span class="gender-male male" v-if="profile.gender == 'male'">
                      <i class="fa fa-mars"></i>
                    </span>
                    <span class="gender-male female" v-else-if="profile.gender == 'female'">
                      <i class="fa fa-venus"></i>
                    </span>
                  </span>
                  <br>
                    &lt;!&ndash;昵称&ndash;&gt;
                  <span class="nickname" v-if="profile.nickname">
                    {{ profile.nickname }}
                  </span>
                  <br><br>
                    &lt;!&ndash;头衔&ndash;&gt;
                  <span v-if="profile.titleName">
                    <el-tag effect="dark" size="small" :color="profile.titleColor">
                      {{ profile.titleName }}
                    </el-tag>
                  </span>
                </span>
                </div>
              </div>
              <div style="margin-left: auto; text-align: right; line-height: 2;">
                &lt;!&ndash;最近上线时间&ndash;&gt;
                <el-tooltip
                    :content="profile.recentLoginTime | localtime"
                    placement="top"
                >
                  <el-tag type="success" effect="plain" size="medium">
                    <i class="fa fa-circle">
                      {{
                        $t('m.Recent_login_time')
                      }}{{ profile.recentLoginTime | fromNow }}</i
                    >
                  </el-tag>
                </el-tooltip>
                <br>
                &lt;!&ndash;学校&ndash;&gt;
                <span class="default-info" v-if="profile.school">
                <i class="fa fa-graduation-cap" aria-hidden="true"></i>
                {{ profile.school }}
              </span>
                <br>
                &lt;!&ndash;Github&ndash;&gt;
                <span id="icons">
                <a
                    :href="profile.github"
                    v-if="profile.github"
                    class="icon"
                    target="_blank"
                >
                  <i class="fa fa-github"> {{ $t('m.Github') }}</i>
                </a>
              </span>
                <br>
                &lt;!&ndash;博客&ndash;&gt;
                <span id="icons">
              <a
                  :href="profile.blog"
                  v-if="profile.blog"
                  class="icon"
                  target="_blank"
              >
                <i class="fa fa-share-alt-square"> {{ $t('m.Blog') }}</i>
              </a>
            </span>
              </div>
            </el-row>
          </el-card>
        </el-col>-->
          </div>
        </el-card>
      </el-row>

      <!--个人简介-->
      <el-row :gutter="15" class="row-margin-top">
        <el-col :span="24">
          <el-card>
            <div slot="header">
              <span class="panel-title home-title">
                <i class="el-icon-user"></i>
                {{ $t('m.Personal_Profile') }}
              </span>
            </div>
            <!--个人简介-->
            <div class="signature-body">
              <Markdown
                  v-if="profile.signature"
                  :isAvoidXss="true"
                  :content="profile.signature">
              </Markdown>
              <div class="markdown-body" v-else>
                <p>{{ $t('m.Not_set_yet') }}</p>
              </div>
            </div>
          </el-card>
        </el-col>
      </el-row>

      <!--热力图-->
      <el-row :gutter="15" class="row-margin-top">
        <el-col :span="24">
          <el-card>
            <calendar-heatmap
                v-if="loadingCalendarHeatmap"
                :values="calendarHeatmapValue"
                :end-date="calendarHeatmapEndDate"
                :tooltipUnit="$t('m.Calendar_Tooltip_Uint')"
                :locale="calendarHeatLocale"
                :range-color="['rgb(218, 226, 239)', '#9be9a8', '#40c463', '#30a14e', '#216e39']"
            >
            </calendar-heatmap>
          </el-card>
        </el-col>
      </el-row>

      <!--标签难度统计和比赛统计-->
      <el-row :gutter="15" class="row-margin-top">
        <el-col :span="24">
          <el-card class="uniform-height" :body-style="{padding:0}">
            <div slot="header">
                <span class="panel-title home-title">
                  <i class="el-icon-pie-chart"></i>
                  {{ $t('m.Tags_Difficulty_Statistics') }}
                </span>
            </div>
            <template v-if="tagDifficultyOption.series[0].data.length && tagDifficultyOption.series[1].data.length">
              <ECharts :options="tagDifficultyOption" style="height: 350px; width: 100%" :autoresize="true"></ECharts>
            </template>
            <template v-else>
              <el-empty></el-empty>
            </template>
          </el-card>
          <el-card class="row-margin-top uniform-height" :body-style="{padding: 0}">
            <div slot="header">
              <span class="panel-title home-title">
                <i class="el-icon-data-analysis"></i>
                {{ $t('m.Contest_Statistics') }}
                <el-select
                    v-if="contestData && contestData.length"
                    v-model="contestSelect"
                    placeholder="请选择比赛" style="float: right" size="mini"
                    @change="changeContest"
                >
                  <el-option
                      v-for="c in contestData"
                      :key="c.contestId"
                      :label="c.contestName"
                      :value="c.order">
                  </el-option>
                </el-select>
              </span>
            </div>
            <el-row v-if="contestData && contestData.length">
              <!-- OI -->
              <template v-if="contestData[contestSelect].contestType">
                <el-table
                    :data="contestData[contestSelect].oistatistic.statistics"
                    border
                    style="border-top-width: 0; width: 100%">
                  <el-table-column
                      v-for="(pid, index) in contestData[contestSelect].oistatistic.pids"
                      :key="index"
                      align="center"
                  >
                    <template slot="header" slot-scope="scope">
                      <el-tooltip placement="top" effect="light" :enterable="false">
                        <div slot="content">
                          <h2 style="margin: 0;">
                            {{ contestData[contestSelect].oistatistic.statistics[0][index].title }}
                            <el-button
                                size="mini"
                                :style="utils.getLevelColor(contestData[contestSelect].oistatistic.statistics[0][index].difficulty)"
                                style="padding: 5px 10px"
                            >
                              {{ utils.getLevelName(contestData[contestSelect].oistatistic.statistics[0][index].difficulty) }}
                            </el-button>
                          </h2>
                        </div>
                        <div>{{ pid }}</div>
                      </el-tooltip>
                    </template>
                    <template v-if="contestData[contestSelect].oistatistic.statistics[0][index].status > 0">
                      <div style="backgroundColor: #19BE6B; color: #FFFFFF;">
                        {{ contestData[contestSelect].oistatistic.statistics[0][index].score }}
                        <br>
                        {{ contestData[contestSelect].oistatistic.statistics[0][index].time }}ms
                      </div>
                    </template>
                    <template v-else-if="contestData[contestSelect].oistatistic.statistics[0][index].status < 0">
                      <div style="backgroundColor: #E87272; color: #FFFFFF;"
                           v-if="contestData[contestSelect].oistatistic.statistics[0][index].score === 0">
                        {{ contestData[contestSelect].oistatistic.statistics[0][index].score }}
                        <br>
                        --ms
                      </div>
                      <div style="backgroundColor: #2D8CF0; color: #FFFFFF;"
                           v-else>
                        {{ contestData[contestSelect].oistatistic.statistics[0][index].score }}
                        <br>
                        --ms
                      </div>
                    </template>
                  </el-table-column>
                </el-table>
              </template>
              <!-- ACM -->
              <template v-else>
                <el-table :data="contestData[contestSelect].acmstatistic.statistics" border
                          style="border-top-width: 0; width: 100%">
                  <el-table-column
                      v-for="(pid, index) in contestData[contestSelect].acmstatistic.pids"
                      :key="index"
                      align="center"
                  >
                    <template slot="header" slot-scope="scope">
                      <el-tooltip placement="top" effect="light">
                        <div slot="content">
                          <h2 style="margin: 0;">
                            {{ contestData[contestSelect].acmstatistic.statistics[0][index].title }}
                            <el-button
                                size="mini"
                                :style="utils.getLevelColor(contestData[contestSelect].acmstatistic.statistics[0][index].difficulty)"
                                style="padding: 5px 10px"
                            >
                              {{ utils.getLevelName(contestData[contestSelect].acmstatistic.statistics[0][index].difficulty) }}
                            </el-button>
                          </h2>
                        </div>
                        <div>{{ pid }}</div>
                      </el-tooltip>
                    </template>
                    <template v-if="contestData[contestSelect].acmstatistic.statistics[0][index].total > 0">
                      <div style="backgroundColor: #19BE6B; color: #FFFFFF;">
                        +{{ contestData[contestSelect].acmstatistic.statistics[0][index].total }}
                        <br>
                        ( {{ contestData[contestSelect].acmstatistic.statistics[0][index].time }} min )
                      </div>
                    </template>
                    <template v-else-if="contestData[contestSelect].acmstatistic.statistics[0][index].total < 0">
                      <div style="backgroundColor: #E87272; color: #FFFFFF;">
                        {{ contestData[contestSelect].acmstatistic.statistics[0][index].total }}
                        <br>
                        --
                      </div>
                    </template>
                  </el-table-column>
                </el-table>
              </template>
            </el-row>
            <el-empty v-else></el-empty>
            <el-row>
              <ECharts :options="contestOption" :autoresize="true" style="height: 280px;width: 100%"></ECharts>
            </el-row>
          </el-card>
        </el-col>
      </el-row>

      <!--标签达成度-->
      <el-row :gutter="15" class="row-margin-top">
        <el-col :span="24">
          <el-card :body-style="{padding:0}">
            <el-row style="margin: 20px 20px 0 20px">
              <el-col :span="24">
                <!--四个方块-->
                <el-card shadow="always" class="submission">
                  <div style="display: flex; align-items: center;">
                  <span>
                    <i class="fa fa-th" aria-hidden="true"></i>
                    {{ $t('m.UserHome_Submissions') }}
                  </span>
                    <span class="data-number">{{ profile.total }}</span>
                  </div>
                </el-card>
                <el-card shadow="always" class="solved">
                  <div style="display: flex; align-items: center;">
                  <span>
                    <i class="fa fa-check-circle" aria-hidden="true"></i>
                    {{ $t('m.UserHome_Solved') }}
                  </span>
                    <span class="data-number">{{ profile.solvedList.length }}</span>
                  </div>
                </el-card>
                <el-card shadow="always" class="score">
                  <div style="display: flex; align-items: center;">
                  <span>
                    <i class="fa fa-star" aria-hidden="true"></i>
                    {{ $t('m.UserHome_Score') }}
                  </span>
                    <span class="data-number">{{ getSumScore(profile.scoreList) }}</span>
                  </div>
                </el-card>
                <el-card shadow="always" class="rating">
                  <div style="display: flex; align-items: center;">
                  <span>
                    <i class="fa fa-user-secret" aria-hidden="true"></i>
                    {{ $t('m.UserHome_Rating') }}
                  </span>
                    <span class="data-number" style="cursor: pointer;" @click="openRatingProfile">
                    {{ profile.rating ? profile.rating : '--' }}
                  </span>
                  </div>
                </el-card>
                <el-card shadow="always" class="nowcoder_rating">
                  <div style="display: flex; align-items: center;">
                  <span>
                    <i class="fa fa-user-secret" aria-hidden="true"></i>
                    {{ $t('m.UserHome_Nowcoder_Rating') }}
                  </span>
                  <span class="data-number" style="cursor: pointer;" @click="openNowcoderProfile">
                    {{ profile.nowcoderRating ? profile.nowcoderRating : '--' }}
                  </span>
                  </div>
                </el-card>
              </el-col>
            </el-row>
            <el-divider></el-divider>
            <!--能力知识模型-->
            <el-row>
              <el-tooltip
                  style="text-align: center;color: #409EFF"
                  placement="top"
                  effect="light"
                  :content="$t('m.Model_Explain')">
                <h1 style="margin: 0">{{ $t('m.Tags_Capability') }}</h1>
              </el-tooltip>
              <div style="width: 100%; height: 350px; overflow-y: auto">
                <ECharts :options="modelOption" style="width: 100%" :style="modelHeight" :autoresize="true"></ECharts>
              </div>
            </el-row>
          </el-card>
        </el-col>
      </el-row>

      <!--近期提交+未涉足标签-->
      <el-row :gutter="15" class="row-margin-top">
        <el-col :span="24">
          <el-card class="uniform-height" :body-style="{padding:'8px'}">
            <div slot="header">
            <span class="panel-title home-title">
              <i class="el-icon-finished"></i>
              {{ $t('m.Recent_Submissions') }}
            </span>
            </div>
            <template v-if="recentSubmission.length">
              <el-tooltip
                  v-for="({displayPid, title , status, submitTime, submitId},index) of recentSubmission"
                  :key="index"
                  :class="{'odd-submission': index % 2 === 0}"
                  placement="top"
                  effect="light"
                  open-delay="0.5"
              >
                <div slot="content">
                  {{ "Run Id: " + submitId }}
                </div>
                <div class="recent-submission-row" @click="goSubmission(submitId)">
                  <span style="margin-left: 10px; font-size: 14px; font-weight: bolder">{{ displayPid + '.' }}</span>
                  <span style="margin-left: 5px; font-size: 18px;">{{ title }}</span>
                  <span style="margin-left: 10px; font-size: 12px; color: #8A8A8E">
                {{ submitTime | fromNow }}
              </span>
                  <span style="margin-left: auto; margin-right: 10px;" :class="getStatusColor(status)">
                {{ JUDGE_STATUS[status].short }}
              </span>
                </div>
              </el-tooltip>
            </template>
            <template v-else>
              <el-empty></el-empty>
            </template>
          </el-card>
          <el-card class="row-margin-top uniform-height" :body-style="{padding: '0'}">
                <!--未涉足的标签-->
                <div slot="header">
                <span class="panel-title home-title">
                  <i class="el-icon-remove-outline"></i>
                  {{ $t('m.Untouched_Tags') }}
                </span>
                </div>
                <template v-if="profile.unsolvedList.length">
                  <div class="tagScroll">
                    <el-collapse v-model="classificationItem" style="border-width: 0" accordion>
                      <el-collapse-item
                          v-for="({classification, tagList}, index) in profile.untouchedTags"
                          :key="index"
                          :name="index"
                          class="tag-collapse">
                        <div slot="title" style="font-weight: bold; font-size: large">
                          {{ classification ? classification.name : $t('m.Unclassified') }}
                        </div>
                        <el-button
                            v-for="(tag, id) in tagList"
                            :key="id"
                            size="mini"
                            :style="'margin-bottom:10px;color:#FFF;background-color:' + (tag.color ? tag.color : '#409eff')">
                          {{ tag.name }}
                        </el-button>
                      </el-collapse-item>
                    </el-collapse>
                  </div>
                </template>
                <template v-else>
                  <el-empty></el-empty>
                </template>
              </el-card>
        </el-col>
      </el-row>

      <!--题目列表-->
      <el-row class="row-margin-top">
        <el-col :span="24">
          <el-card :body-style="{padding: 0}">
            <el-collapse v-model="problemListName" accordion>
              <!--个性化题目推荐-->
              <el-collapse-item v-if="profile.recommendProblems" name="recommend">
                <div slot="title" class="collapse-title">
                  <i class="el-icon-stopwatch"></i>
                  {{ $t('m.Recommended_Problems') }}
                </div>
                <template v-if="profile.recommendProblems && profile.recommendProblems.length">
                  <el-button
                      v-for="problem of profile.recommendProblems"
                      :key="problem.pid"
                      :style="utils.getLevelColor(problem.difficulty)"
                      class="problem-btn"
                      size="small"
                      @click="goProblem(problem.pid)"
                  >
                    {{ problem.title }}
                  </el-button>
                </template>
                <template v-else>
                  <el-empty></el-empty>
                </template>
              </el-collapse-item>
              <!--未通过题目-->
              <el-collapse-item name="unsolved">
                <div slot="title" class="collapse-title">
                  <i class="el-icon-circle-close"></i>
                  {{ $t('m.Unsolved_Problems') }}
                </div>
                <template v-if="profile.unsolvedList.length">
                  <br>
                  <div class="problem-btn tag-collapse" v-for="problemID of profile.unsolvedList" :key="problemID">
                    <el-button round @click="goProblem(problemID)" size="mini">
                      {{ problemID }}
                    </el-button>
                  </div>
                </template>
                <template v-else>
                  <el-empty></el-empty>
                </template>
              </el-collapse-item>
              <!--已通过的题目-->
              <el-collapse-item name="solved">
                <div slot="title" class="collapse-title">
                  <i class="el-icon-circle-check"></i>
                  {{ $t('m.Solved_Problems') }}
                </div>
                <template v-if="profile.solvedList.length">
                  <div class="problem-btn tag-collapse" v-for="problemID of profile.solvedList" :key="problemID">
                    <el-button round @click="goProblem(problemID)" size="mini">
                      {{ problemID }}
                    </el-button>
                  </div>
                </template>
                <template v-else>
                  <el-empty :description="$t('m.UserHome_Not_Data')"></el-empty>
                </template>
              </el-collapse-item>
            </el-collapse>
          </el-card>
        </el-col>
      </el-row>
    </template>
  </div>
</template>

<script>
import { mapActions } from 'vuex';
import api from '@/common/api';
import myMessage from '@/common/message';
import { addCodeBtn } from '@/common/codeblock';
import Avatar from 'vue-avatar';
import 'vue-calendar-heatmap/dist/vue-calendar-heatmap.css'
import { CalendarHeatmap } from 'vue-calendar-heatmap'
import utils from '@/common/utils';
import Markdown from '@/components/oj/common/Markdown';
import {
  JUDGE_STATUS,
  CONTEST_STATUS,
  JUDGE_STATUS_RESERVE,
  RULE_TYPE,
  PROBLEM_LEVEL
} from "@/common/constants";

export default {
  components: {
    Avatar,
    CalendarHeatmap,
    Markdown
  },
  destroyed() {
    // 组件销毁时移除监听器
    window.removeEventListener('resize', this.checkScreenWidth);
  },
  methods: {
    openRatingProfile() {
      // 这里替换为你需要打开的 URL
      window.open('https://mirror.codeforces.com/profile/' + this.profile.cfUsername, '_blank');
    },
    openNowcoderProfile() {
      window.open('https://ac.nowcoder.com/acm/contest/profile/' + this.profile.nowcoderId, '_blank');
    },
    // 页面宽度
    checkScreenWidth() {
      this.isWideScreen = window.innerWidth >= 1050;
    },
    ...mapActions(['changeDomTitle']),
    changeContest() {
      this.changeContestOption();
    },
    initModelOption() {
      this.modelOption.yAxis.data = this.profile.modelData.yaxisData;
      this.modelOption.series[0].data = this.profile.modelData.data.map((item) => {
        return [item.x, item.y, item.rate];
      });
    },
    changeContestOption() {
      // 排名
      this.contestOption.title[2].text = `击败${(this.contestData[this.contestSelect].beatPercent.toFixed(3) * 100).toFixed(1)}%参赛者`;
      this.contestOption.series[2].data[0].value = this.contestData[this.contestSelect].beatPercent.toFixed(3) * 100;
      this.contestOption.series[2].data[0].name= `排名${this.contestData[this.contestSelect].rank}`;
      // 提交次数 / 做题数量
      const totalSubmission = Object.values(this.contestData[this.contestSelect].submitStatistic).reduce((a, b) => a + b);
      let pieData = [];
      if (this.contestData[this.contestSelect].contestType) {
        this.contestOption.title[1].text = `做题数量: ${totalSubmission}`;
        for (let key in this.contestData[this.contestSelect].submitStatistic) {
          pieData.push({
            value: this.contestData[this.contestSelect].submitStatistic[key],
            name: key === '1' ? 'Accepted' : (key === '0' ? 'Partial Accepted' : 'Unaccepted'),
            itemStyle: {
              color: key === '1' ? JUDGE_STATUS['0'].rgb : (key === '0' ? JUDGE_STATUS['8'].rgb : JUDGE_STATUS['-1'].rgb)
            }
          });
        }
      } else {
        this.contestOption.title[1].text = `提交次数: ${totalSubmission}`;
        for (let key in this.contestData[this.contestSelect].submitStatistic) {
          pieData.push({
            value: this.contestData[this.contestSelect].submitStatistic[key],
            name: key === '1' ? 'Accepted' : 'Unaccepted',
            itemStyle: {
              color: key === '0' ? JUDGE_STATUS['-1'].rgb : JUDGE_STATUS['0'].rgb
            }
          });
        }
      }
      this.contestOption.series[1].data = pieData;
      // 比赛表现
      let acRate = 0;
      if (this.contestData[this.contestSelect].submitStatistic['1']) acRate = this.contestData[this.contestSelect].submitStatistic['1'] / totalSubmission;
      let total = 0;
      if (this.contestData[this.contestSelect].contestType) {
        total = this.contestData[this.contestSelect].oistatistic.statistics[0].length;
      } else {
        total = this.contestData[this.contestSelect].acmstatistic.statistics[0].length;
      }
      this.contestOption.radar.indicator[2].max = total;

      let maxTime = 0;
      if (this.contestData[this.contestSelect].contestType) {
        maxTime = this.contestData[this.contestSelect].oistatistic.statistics[0].reduce((a, b) => a.time > b.time ? a : b).time;
      } else {
        maxTime = this.contestData[this.contestSelect].acmstatistic.statistics[0].reduce((a, b) => a.time > b.time ? a : b).time;
      }
      this.contestOption.radar.indicator[1].max = maxTime;

      let acTotal = 0;
      let acTime = 0;
      if (this.contestData[this.contestSelect].contestType) {
        acTotal = this.contestData[this.contestSelect].oistatistic.statistics[0].filter((item) => item.status === 1).length;
        acTime = this.contestData[this.contestSelect].oistatistic.statistics[0].filter((item) => item.status === 1).reduce((a, b) => a + b.time, 0);
      } else {
        acTotal = this.contestData[this.contestSelect].acmstatistic.statistics[0].filter((item) => item.total > 0).length;
        acTime = this.contestData[this.contestSelect].acmstatistic.statistics[0].filter((item) => item.total > 0).reduce((a, b) => a + b.time, 0);
      }
      acTime = acTime / acTotal;
      if (this.contestData[this.contestSelect].contestType) this.contestOption.radar.indicator[1].name = '平均运行时间\n(总运行时间/过题数)';
      else this.contestOption.radar.indicator[1].name = '平均过题时间\n(罚时/过题数)';
      this.contestOption.series[0].data[0].value = [
        acRate.toFixed(2),
        acTime.toFixed(1),
        acTotal
      ];
    },
    getUserCalendarHeatmap() {
      const uid = this.$route.query.uid;
      const username = this.$route.query.username;
      api.getUserCalendarHeatmap(uid, username).then((res) => {
        this.calendarHeatmapValue = res.data.data.dataList;
        this.calendarHeatmapEndDate = res.data.data.endDate;
        this.loadingCalendarHeatmap = true
      });
      this.PROBLEM_LEVEL = Object.assign({}, PROBLEM_LEVEL);
    },
    handleTagDifficultyOption() {
      // 标签难度统计
      if (this.profile.tagDifficultyStatistic.difficultyStatistics === null ||
          this.profile.tagDifficultyStatistic.tagStatistics === null) {
        return;
      }
      const sortedDifficultyKeys = Object.keys(this.profile.tagDifficultyStatistic.difficultyStatistics).sort((a, b) => Number(a) - Number(b));
      this.tagDifficultyOption.legend[0].data = sortedDifficultyKeys.map((key) => {
        return utils.getLevelName(key);
      });
      this.tagDifficultyOption.series[0].data = sortedDifficultyKeys.map((key) => {
        return {
          name: utils.getLevelName(key),
          value: this.profile.tagDifficultyStatistic.difficultyStatistics[key],
          itemStyle: {
            color: utils.getLevelPureColor(key)
          }
        }
      });
      this.tagDifficultyOption.legend[1].data = Object.keys(this.profile.tagDifficultyStatistic.tagStatistics);
      this.tagDifficultyOption.series[1].data = Object.entries(this.profile.tagDifficultyStatistic.tagStatistics).map(([key, value]) => {
        return {
          name: key,
          value: value
        }
      });
    },
    getRecentSubmission() {
      const uid = this.$route.query.uid;
      const username = this.$route.query.username;
      let onlyMine = false;
      if (uid == null || username == null) onlyMine = true;
      api.getSubmissionList(8, {
        uid: uid,
        username: username,
        onlyMine: onlyMine,
        currentPage: 1
      }).then((res) => {
        this.recentSubmission = res.data.data.records;
      })
    },
    nicknameColor(nickname) {
      let typeArr = ['', 'success', 'info', 'danger', 'warning'];
      let index = nickname.length % 5;
      return typeArr[index];
    },
    getStatusColor(status) {
      return "el-tag el-tag--medium status-" + JUDGE_STATUS[status]["color"];
    },
    init() {
      const uid = this.$route.query.uid;
      const username = this.$route.query.username;
      this.profile.loading = true;
      api.getUserInfo(uid, username).then((res) => {
        this.changeDomTitle({title: res.data.username});
        this.profile = res.data.data;
        this.contestData = res.data.data.contestData;
        if (this.contestData && this.contestData.length) {
          this.contestSelect = this.contestData[0].order;
          this.changeContestOption();
        }
        this.initModelOption();
        this.handleTagDifficultyOption();
        if (this.profile.recommendProblems && this.profile.recommendProblems.length) {
          this.problemListName = 'recommend';
        }
        this.$nextTick((_) => {
          addCodeBtn();
        });
        this.profile.loading = false;
      }, (_) => {
        this.profile.loading = false;
      });
      this.getRecentSubmission();
    },
    goProblem(problemID) {
      this.$router.push({
        name: 'ProblemDetails',
        params: {problemID: problemID},
      });
    },
    goSubmission(submitId) {
      this.$router.push({
        name: "SubmissionDetails",
        params: {submitID: submitId},
      })
    },
    getSumScore(scoreList) {
      if (scoreList) {
        var sum = 0;
        for (let i = 0; i < scoreList.length; i++) {
          sum += scoreList[i];
        }
        return sum;
      }
    },
  },
  computed: {
    utils() {
      return utils
    },
    modelHeight() {
      let h = 90;
      if (this.profile.modelData.yaxisData) h += this.profile.modelData.yaxisData.length * 30;
      return {height: h + 'px'};
    },
    JUDGE_STATUS() {
      return JUDGE_STATUS
    },
  },
  data() {
    return {
      isWideScreen: true, // 默认为宽屏
      problemListName: 'unsolved',
      classificationItem: 0,
      collapseItem: 'untouchedTagsItem',
      tagDifficultyOption: {
        tooltip: {
          trigger: 'item',
          formatter: function (params) {
            const dot = `<span style="display:inline-block;margin-right:5px;border-radius:50%;width:10px;height:10px;background-color:${params.color};"></span>`;
            return `${dot}${params.name}: ${params.value} (${params.percent}%)`;
          }
        },
        legend: [
          {
            orient: 'vertical',
            left: 0,
            data: [],
            textStyle: {
              textBorderColor: "#FFFFFF",
              textBorderWidth: 3,
              fontWeight: 'bolder',
            }
          },
          {
            type: 'scroll',
            orient: 'vertical',
            top: 0,
            right: 0,
            data: [],
            textStyle: {
              textBorderColor: "#FFFFFF",
              textBorderWidth: 3,
              fontWeight: 'bolder',
            }
          }
        ],
        series: [
          {
            right: '15%',
            top: '5%',
            type: 'pie',
            selectedMode: 'single',
            radius: [0, '35%'],
            label: {
              show: false
            },
            data: [],
            itemStyle: {
              borderColor: "#FFFFFF",
              borderRadius: 5,
              borderWidth: 2
            },
          },
          {
            right: '15%',
            top: '5%',
            type: 'pie',
            radius: ['53%', '77%'],
            selectedMode: 'single',
            label: {
              show: true,
              fontWeight: 'bolder'
            },
            labelLine: {
              lineStyle: {
                width: 2
              }
            },
            data: [],
            itemStyle: {
              borderColor: "#FFFFFF",
              borderRadius: 5,
              borderWidth: 1
            },
          }
        ]
      },
      modelOption: {
        tooltip: {
          position: 'top'
        },
        grid: {
          containLabel: true,
          height: 'auto',
          left: 10,
          right: 20,
          top: 10,
          bottom: 0
        },
        xAxis: {
          type: 'category',
          data: ['初级', '中级', '高级', '通过率', '解题量'],
          position: 'top',
          axisLabel: {
            show: true,
            formatter: function (value) {
              return value.split("").join("\n");
            },
            fontWeight: 'bold',
            fontSize: 14
          },
          axisTick: {
            show: false
          },
          axisLine: {
            show: false
          },
          axisPointer: {
            show: true,
            type: "line",
            label: {
              show: false
            },
            triggerTooltip: false
          }
        },
        yAxis: {
          type: 'category',
          data: [],
          splitArea: {
            show: true,
            areaStyle: {
              color: ['#F6F6F6', '#FFFFFF']
            }
          },
          axisTick: {
            show: false
          },
          axisLine: {
            show: false
          },
          axisLabel: {
            show: true,
          },
          axisPointer: {
            show: true,
            type: "line",
            label: {
              show: false
            },
            triggerTooltip: false
          }
        },
        visualMap: {
          min: 0,
          max: 1,
          show: false,
        },
        series: [
          {
            type: 'effectScatter',
            data: [],
            tooltip: {
              formatter: function (params) {
                const dot = `<span style="display:inline-block;margin-right:5px;border-radius:50%;width:10px;height:10px;background-color:${params.color};"></span>`
                const percentage = (params.value[2] * 100).toFixed(1);
                return `${dot}${percentage}%`;
              },
              extraCssText: 'height: 25px;',
              padding: [2, 5]
            }
          }
        ]
      },
      contestOption: {
        title: [
          {
            text: '比赛表现',
            left: 'center',
            top: 60
          },
          {
            text: "提交次数: --",
            left: '80%',
            textAlign: "center",
            top: 180,
          },
          {
            text: "击败--%参赛者",
            left: '20%',
            textAlign: "center",
            top: 180,
          }
        ],
        // 必须是单个对象: 写成数组会在同一 ECharts 实例里创建多个 tooltip 组件视图,
        // 触发 hideTip 无限互推(_pendingActions 永不排空), 鼠标悬停时整个页面卡死
        tooltip: {
          trigger: 'item',
          // confine: true, // 将tooltip框限制在图表的区域内
          appendToBody: true,
        },
        radar: {
          indicator: [
            {name: '通过率\n(过题数/过题总提交数)', max: 1},
            {name: '平均--时间\n(罚时/过题数)', max: 100},
            {name: '过题数', max: 100},
          ],
          radius: ['0', '80'],
          center: ['50%', 200],
          startAngle: 210,
        },
        series: [
          {
            type: 'radar',
            tooltip: {
              trigger: 'item',
            },
            areaStyle: {},
            label: {
              show: false
            },
            data: [
              {
                value: [0.6, 51, 6],
                name: '比赛表现',
                itemStyle: { //该数值区域样式设置
                  color: 'rgba(96,220,18,0.7)',
                },
              }
            ],
          },
          {
            type: 'pie',
            top: 10,
            center: ['80%', 90],
            radius: ['40', '70'],
            avoidLabelOverlap: false,
            itemStyle: {
              borderRadius: 5,
              borderColor: '#FFFFFF',
              borderWidth: 2
            },
            label: {
              show: false,
              position: 'center'
            },
            tooltip: {
              show: false
            },
            emphasis: {
              label: {
                show: true,
                fontSize: 14,
                fontWeight: 'bold',
                formatter: '{b}\n{c} 次'
              }
            },
            data: []
          },
          {
            type: "gauge",
            center: ['20%', 100],
            radius: '70',
            detail: {
              show: false
            },
            data: [
              {
                value: 50,
                name: '排名--',
                title: {
                  offsetCenter: ['0%', '40%']
                },
              },
            ],
            tooltip: {
              show: false
            },
            progress: {
              show: true,
              roundCap: true, // 圆角
              itemStyle: {
                color: {
                  type: 'linear',
                  x: 1,
                  y: 0,
                  x2: 0,
                  y2: 1,
                  colorStops: [
                    {
                      offset: 0,
                      color: '#4EC5FF' // 0% 处的颜色
                    },
                    {
                      offset: 1,
                      color: '#2D8CF0' // 100% 处的颜色
                    }
                  ],
                  global: false // 缺省为 false
                }
              }
            },
            pointer: {
              show: true, //是否显示指针
              itemStyle: {
                color: '#A80D11'
              }
            },
            axisLine: {
              roundCap: true // 圆角
            },
            splitLine: {
              show: false // 大刻度
            },
            axisTick: {
              show: true, // 刻度
              splitNumber: 1,
              distance: 0
            },
            axisLabel: {
              show: false, // 刻度值
            },
            anchor: {
              show: true, // 轴心
              showAbove: true
            },
          }
        ]
      },
      contestSelect: null,
      contestData: [],
      recentSubmission: [],
      profile: {
        username: '',
        nickname: '',
        avatar: '',
        school: '',
        signature: '',
        total: 0,
        rating: 0,
        // cf用户名
        cfUsername: '',
        // 牛客id
        nowcoderId: '',
        // 牛客分数
        nowcoderRating: 0,
        score: 0,
        solvedList: [],
        scoreList: [],
        // solvedGroupByDifficulty: null,
        calendarHeatLocale: null,
        calendarHeatmapValue: [],
        calendarHeatmapEndDate: '',
        loadingCalendarHeatmap: false,
        loading: false,
        // 以下为新增
        untouchedTags: [],
        unsolvedList: [],
        tagDifficultyStatistic: {
          tagStatistics: {},
          difficultyStatistics: {}
        },
        modelData: {
          yaxisData: [],
          data: []
        },
        recommendProblems: []
      },
      PROBLEM_LEVEL: {},
    };
  },
  created() {
    this.getUserCalendarHeatmap();
  },
  mounted() {
    this.calendarHeatLocale = {
      months: [
        this.$i18n.t('m.Jan'),
        this.$i18n.t('m.Feb'),
        this.$i18n.t('m.Mar'),
        this.$i18n.t('m.Apr'),
        this.$i18n.t('m.May'),
        this.$i18n.t('m.Jun'),
        this.$i18n.t('m.Jul'),
        this.$i18n.t('m.Aug'),
        this.$i18n.t('m.Sep'),
        this.$i18n.t('m.Oct'),
        this.$i18n.t('m.Nov'),
        this.$i18n.t('m.Dec')
      ],
      days: [
        this.$i18n.t('m.Sun'),
        this.$i18n.t('m.Mon'),
        this.$i18n.t('m.Tue'),
        this.$i18n.t('m.Wed'),
        this.$i18n.t('m.Thu'),
        this.$i18n.t('m.Fri'),
        this.$i18n.t('m.Sat')
      ],
      on: this.$i18n.t('m.on'),
      less: this.$i18n.t('m.Less'),
      more: this.$i18n.t('m.More')
    }
    this.init();
    this.JUDGE_STATUS = Object.assign({}, JUDGE_STATUS);
    this.JUDGE_STATUS_LIST = Object.assign({}, JUDGE_STATUS);
    this.JUDGE_STATUS_RESERVE = Object.assign({}, JUDGE_STATUS_RESERVE);
    this.CONTEST_STATUS = Object.assign({}, CONTEST_STATUS);
    this.RULE_TYPE = Object.assign({}, RULE_TYPE);
    // 页面加载时判断页面宽度
    this.checkScreenWidth();
    // 监听窗口大小变化，动态判断页面宽度
    window.addEventListener('resize', this.checkScreenWidth);
  },
  watch: {
    $route(newVal, oldVal) {
      if (newVal !== oldVal) {
        this.init();
      }
    },
    "$store.state.language"(newVal, oldVal) {
      console.log(newVal, oldVal)
      this.calendarHeatLocale = {
        months: [
          this.$i18n.t('m.Jan'),
          this.$i18n.t('m.Feb'),
          this.$i18n.t('m.Mar'),
          this.$i18n.t('m.Apr'),
          this.$i18n.t('m.May'),
          this.$i18n.t('m.Jun'),
          this.$i18n.t('m.Jul'),
          this.$i18n.t('m.Aug'),
          this.$i18n.t('m.Sep'),
          this.$i18n.t('m.Oct'),
          this.$i18n.t('m.Nov'),
          this.$i18n.t('m.Dec')
        ],
        days: [
          this.$i18n.t('m.Sun'),
          this.$i18n.t('m.Mon'),
          this.$i18n.t('m.Tue'),
          this.$i18n.t('m.Wed'),
          this.$i18n.t('m.Thu'),
          this.$i18n.t('m.Fri'),
          this.$i18n.t('m.Sat')
        ],
        on: this.$i18n.t('m.on'),
        less: this.$i18n.t('m.Less'),
        more: this.$i18n.t('m.More')
      }
    }
  },
};
</script>
<style scoped>
.el-divider--horizontal {
  margin-left: 10%;
  margin-right: 10%;
  width: 80%;
}
.tagScroll {
  overflow: auto;
  max-height: 350px
}

/deep/ .el-table .cell {
  padding: 0 !important;
}

/deep/ .el-table th {
  padding: 0 !important;
}

/deep/ .el-table td {
  padding: 0 !important;
}

.el-card {
  border-radius: .5rem !important;
}

/deep/ .el-card__header {
  padding: 0.6rem 1.25rem !important;
}

.row-margin-top {
  margin-top: 15px;
}

.submission {
  background: skyblue;
  color: #fff;
  font-size: 14px;
}

.solved {
  margin-top: 10px;
  background: #67c23a;
  color: #fff;
  font-size: 14px;
}

.score {
  margin-top: 10px;
  background: #e6a23c;
  color: #fff;
  font-size: 14px;
}

.rating {
  margin-top: 10px;
  background: #dd6161;
  color: #fff;
  font-size: 14px;
}

.nowcoder_rating {
  margin-top: 10px;
  background: #409EFF;
  color: #fff;
  font-size: 14px;

}

.default-info {
  font-size: 13px;
  padding-right: 5px;
}

.data-number {
  font-size: 20px;
  font-weight: 600;
  flex: 1;
  text-align: center;
}

.profile-container p {
  margin-top: 8px;
  margin-bottom: 8px;
}

@media screen and (max-width: 1440px) {
  .profile-container {
    position: relative;
    width: 100%;
    margin-top: 15px;
    //text-align: center;
  }

  .profile-container .avatar-container {
    position: absolute;
    left: 50%;
    transform: translate(-50%);
    z-index: 1;
    margin-top: -80px;
  }

  .profile-container .recent-login {
    text-align: center;
    margin-top: 30px;
  }
}

@media screen and (min-width: 1440px) {
  .profile-container {
    position: relative;
    width: 70%;
    left: 15%;
    margin-top: 15px;
    //text-align: center;
  }

  .profile-container .avatar-container {
    position: absolute;
    left: 50%;
    transform: translate(-50%);
    z-index: 1;
    margin-top: -8%;
  }

  .profile-container .recent-login {
    text-align: right;
    position: absolute;
    right: 1rem;
    top: 0.5rem;
  }

  .profile-container .user-info {
    margin-top: 50px;
  }
}

.profile-container .avatar {
  width: 140px;
  height: 140px;
  border-radius: 50%;
  box-shadow: 0 1px 1px 0;
}

.username {
  font-size: 32px;
  font-weight: 700;
  color: #409EFF;
}

.nickname {
  font-weight: 500;
  color: gray;
}

.flex-display .titleName {
  position: absolute;
  bottom: 0;
  left: 0;
}

#problems {
  padding-left: 30px;
  padding-right: 30px;
  font-size: 18px;
}

.level-card {
  width: calc(45% - 0.5em);
  margin: 1rem auto;
}

@media (max-width: 768px) {
  .level-card {
    margin: 1em 0;
    width: 100%;
  }

  #problems {
    padding-left: 0px;
    padding-right: 0px;
  }
}

.card-p-count {
  float: right;
  font-size: 1.1em;
  font-weight: bolder;
}

.problem-btn {
  display: inline-block;
  margin-left: 10px;
  margin-top: 10px;
}

#icons .icon {
  font-size: 13px !important;
  padding: 0 10px;
  color: #2196f3;
}

.signature-body {
  max-height: 200px; /* 你可以根据需要调整这个值 */
  overflow-y: auto;
  background: #fff;
  width: 100%;
  padding: 10px 10px;
  text-align: left;
  font-size: 14px;
  line-height: 1.6;
}

.gender-male {
  font-size: 16px;
  margin-left: 5px;
  color: white;
  border-radius: 4px;
  padding: 2px;
}

.male {
  background-color: #409eff;
}

.female {
  background-color: pink;
}

.card-title {
  font-size: 1.2rem;
  font-weight: 500;
  align-items: center;
  text-align: left;
  margin-bottom: 10px;
}

/deep/ .vch__day__square {
  cursor: pointer !important;
  transition: all .2s ease-in-out !important;
}

/deep/ .vch__day__square:hover {
  height: 11px !important;
  width: 11px !important;
}

/deep/ svg.vch__wrapper rect.vch__day__square:hover {
  stroke: rgb(115, 179, 243) !important;
}

/deep/ svg.vch__wrapper .vch__months__labels__wrapper text.vch__month__label,
/deep/ svg.vch__wrapper .vch__days__labels__wrapper text.vch__day__label,
/deep/ svg.vch__wrapper .vch__legend__wrapper text {
  font-size: 0.5rem !important;
  font-weight: 600 !important;
}

/deep/ rect {
  rx: 2;
  ry: 2;
}

.flex-display {
  display: flex;
  align-items: center;
}

.profile-emphasis {
  margin-left: 15px;
  display: block;
}

.uniform-height {
  height: 400px;
}

.odd-submission {
  background-color: #F7F7F8;
}

.recent-submission-row {
  height: 40px;
  margin-bottom: 3px;
  border-radius: 5px;
  transition: box-shadow 0.3s ease;
  display: flex;
  align-items: center;
}

.recent-submission-row:hover {
  cursor: pointer;
  box-shadow: 0 0 10px rgba(0, 0, 0, 0.1); /* 添加阴影效果 */
}

.collapse-title {
  color: #409eff;
  font-family: "Raleway";
  font-size: 21px;
  font-weight: 500;
  margin-left: 10px;
}

.tag-collapse {
  margin: 0 10px 10px 10px;
}

</style>
