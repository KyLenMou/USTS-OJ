<template>
  <div class="contest-body">
    <el-row>
      <el-col :xs="24" :md="24" :lg="24">
        <el-card shadow>
          <div class="contest-title">
            <div slot="header">
              <span class="panel-title">{{ contest.title }}</span>
            </div>
          </div>
          <el-row style="margin-top: 10px;">
            <el-col :span="14" class="text-align:left">
              <el-tooltip
                v-if="contest.auth != null && contest.auth != undefined"
                :content="$t('m.' + CONTEST_TYPE_REVERSE[contest.auth]['tips'])"
                placement="top"
              >
                <el-tag
                  :type.sync="CONTEST_TYPE_REVERSE[contest.auth]['color']"
                  effect="plain"
                  style="font-size:13px"
                >
                  <i class="el-icon-collection-tag"></i>
                  {{ $t('m.' + CONTEST_TYPE_REVERSE[contest.auth]['name']) }}
                </el-tag>
              </el-tooltip>
              <el-tooltip
                v-if="contest.gid != null"
                :content="$t('m.Go_To_Group_Contest_List')"
                style="margin-left:10px;"
                placement="top"
              >
                <el-button
                  size="small"
                  type="primary"
                  @click="toGroupContestList(contest.gid)"
                >
                  <i class="fa fa-users"></i>
                  {{ $t('m.Group_Contest_Tag') }}
                </el-button>
              </el-tooltip>
            </el-col>
            <el-col :span="10" style="text-align:right">
              <el-button size="small" plain v-if="contest.count != null">
                <i
                  class="el-icon-user-solid"
                  style="color:rgb(48, 145, 242);"
                ></i
                >x{{ contest.count }}
              </el-button>
              <template v-if="contest.type == 0">
                <el-button size="small" :type="'primary'">
                  <i class="fa fa-trophy"></i>
                  {{ contest.type | parseContestType }}
                </el-button>
              </template>
              <template v-else>
                <el-tooltip
                  :content="
                    $t('m.Contest_Rank') +
                      '：' +
                      (contest.oiRankScoreType == 'Recent'
                        ? $t(
                            'm.Based_on_The_Recent_Score_Submitted_Of_Each_Problem'
                          )
                        : $t(
                            'm.Based_on_The_Highest_Score_Submitted_For_Each_Problem'
                          ))
                  "
                  placement="top"
                >
                  <el-button size="small" :type="'warning'">
                    <i class="fa fa-trophy"></i>
                    {{ contest.type | parseContestType }}
                  </el-button>
                </el-tooltip>
              </template>
            </el-col>
          </el-row>
          <div class="contest-time">
            <el-row>
              <el-col :xs="24" :md="12" class="left">
                <p>
                  <i class="fa fa-hourglass-start" aria-hidden="true"></i>
                  {{ $t('m.StartAt') }}：{{
                    (isVpRunning || isVpScheduled ? vpInfo.startTime : contest.startTime)
                      | localtime
                  }}
                </p>
              </el-col>
              <el-col :xs="24" :md="12" class="right">
                <p>
                  <i class="fa fa-hourglass-end" aria-hidden="true"></i>
                  {{ $t('m.EndAt') }}：{{
                    (isVpRunning || isVpScheduled ? vpInfo.endTime : contest.endTime)
                      | localtime
                  }}
                </p>
              </el-col>
            </el-row>
          </div>
          <div class="slider">
            <el-slider
              v-model="progressValue"
              :format-tooltip="formatTooltip"
              :step="timeStep"
            ></el-slider>
          </div>
          <el-row>
            <el-col :span="24" style="text-align:center">
              <el-tag effect="dark" size="medium" :style="countdownColor">
                <i class="fa fa-circle" aria-hidden="true"></i>
                {{ countdown }}
              </el-tag>
            </el-col>
          </el-row>

          <!-- 比赛虚拟参赛(VP)状态与操作栏 -->
          <div class="vp-banner" v-if="showVpPanel">
            <template v-if="isVpRunning">
              <div class="vp-banner-inner is-running">
                <div class="vp-banner-info">
                  <span class="vp-badge is-running">
                    <i class="el-icon-video-camera-solid"></i>
                    {{ $t('m.VP_Running_Tag') }}
                  </span>
                  <span v-if="isVpSealed" class="vp-badge is-sealed">
                    <i class="el-icon-lock"></i>
                    {{ $t('m.VP_Seal_Simulated_Tag') }}
                  </span>
                  <span class="vp-banner-desc">{{ $t('m.VP_Running_Desc') }}</span>
                </div>
                <div class="vp-banner-actions">
                  <el-button
                    size="small"
                    type="warning"
                    plain
                    :loading="vpLoading"
                    @click="confirmStopVp"
                  >
                    {{ $t('m.VP_Early_Stop_Btn') }}
                  </el-button>
                </div>
              </div>
            </template>

            <template v-else-if="isVpScheduled">
              <div class="vp-banner-inner is-scheduled">
                <div class="vp-banner-info">
                  <span class="vp-badge is-scheduled">
                    <i class="el-icon-time"></i>
                    {{ $t('m.VP_Scheduled_Tag') }}
                  </span>
                  <span class="vp-banner-desc">
                    {{ $t('m.VP_Scheduled_At') }}：{{ vpInfo.startTime | localtime }}
                  </span>
                </div>
                <div class="vp-banner-actions">
                  <el-button
                    size="small"
                    type="primary"
                    :loading="vpLoading"
                    @click="startVpImmediately"
                  >
                    {{ $t('m.VP_Start_Now_Btn') }}
                  </el-button>
                  <el-button
                    size="small"
                    type="danger"
                    plain
                    :loading="vpLoading"
                    @click="cancelScheduledVp"
                  >
                    {{ $t('m.VP_Cancel_Schedule_Btn') }}
                  </el-button>
                </div>
              </div>
            </template>

            <template v-else>
              <div class="vp-banner-inner is-idle">
                <div class="vp-banner-info" v-if="isVpEnded">
                  <span class="vp-badge is-ended">
                    <i class="el-icon-circle-check"></i>
                    {{ $t('m.VP_Completed_Tag') }}
                  </span>
                  <span class="vp-banner-desc">{{ $t('m.VP_Completed_Desc') }}</span>
                </div>
                <div class="vp-banner-info" v-else>
                  <span class="vp-banner-desc">{{ $t('m.VP_Idle_Desc') }}</span>
                </div>
                <div class="vp-banner-actions">
                  <el-button
                    size="small"
                    type="primary"
                    :plain="isVpEnded"
                    icon="el-icon-video-play"
                    @click="openVpDialog"
                  >
                    {{ isVpEnded ? $t('m.VP_Restart_Btn') : $t('m.VP_Start_Btn') }}
                  </el-button>
                </div>
              </div>
            </template>
          </div>

          <div class="contest-config" v-if="isShowContestSetting">
            <el-popover trigger="hover" placement="left-start">
              <el-button round size="small" slot="reference">
                {{ $t('m.Contest_Setting') }}
              </el-button>
              <div class="contest-config-switches">
                <p v-if="contest.allowEndSubmit">
                  <span>{{ $t('m.Contains_Submission_After_Contest') }}</span>
                  <el-switch v-model="isContainsAfterContestJudge"></el-switch>
                </p>
                <p v-if="contest.allowVp !== false">
                  <span>{{ $t('m.Include_VP_In_Rank') }}</span>
                  <el-switch v-model="includeVp"></el-switch>
                </p>
              </div>
            </el-popover>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 开启虚拟参赛弹窗 -->
    <el-dialog
      :title="$t('m.VP_Dialog_Title')"
      :visible.sync="vpDialogVisible"
      width="460px"
      :close-on-click-modal="false"
    >
      <div class="vp-dialog-rules">
        <p>• {{ $t('m.VP_Rule_Duration', { duration: formattedDuration }) }}</p>
        <p>• {{ $t('m.VP_Rule_Replay') }}</p>
        <p>• {{ $t('m.VP_Rule_Isolation') }}</p>
      </div>
      <el-form label-position="top" size="small" style="margin-top: 12px;">
        <el-form-item :label="$t('m.VP_Start_Mode_Label')">
          <el-radio-group v-model="vpStartMode">
            <el-radio label="now">{{ $t('m.VP_Mode_Immediate') }}</el-radio>
            <el-radio label="schedule">{{ $t('m.VP_Mode_Schedule') }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item
          v-if="vpStartMode === 'schedule'"
          :label="$t('m.VP_Schedule_Time_Label')"
        >
          <el-date-picker
            v-model="vpScheduleTime"
            type="datetime"
            style="width: 100%;"
            :placeholder="$t('m.VP_Schedule_Time_Placeholder')"
            :picker-options="vpPickerOptions"
          ></el-date-picker>
        </el-form-item>
      </el-form>
      <span slot="footer">
        <el-button size="small" @click="vpDialogVisible = false">
          {{ $t('m.Cancel') }}
        </el-button>
        <el-button
          size="small"
          type="primary"
          :loading="vpLoading"
          @click="submitStartVp"
        >
          {{ $t('m.VP_Confirm_Start_Btn') }}
        </el-button>
      </span>
    </el-dialog>

    <div class="sub-menu">
      <!-- 判断是否需要密码验证 -->

      <el-tabs @tab-click="tabClick" v-model="route_name">
        <el-tab-pane name="ContestDetails" lazy>
          <span slot="label"
            ><i class="el-icon-s-home"></i>&nbsp;{{ $t('m.Overview') }}</span
          >
          <el-card
            v-if="passwordFormVisible"
            class="password-form-card"
            style="text-align:center;margin-bottom:15px"
          >
            <div slot="header">
              <span class="panel-title" style="color: #e6a23c;"
                ><i class="el-icon-warning">
                  {{ $t('m.Password_Required') }}</i
                ></span
              >
            </div>
            <p class="password-form-tips">
              {{ $t('m.To_Enter_Need_Password') }}
            </p>
            <el-form>
              <el-input
                v-model="contestPassword"
                type="password"
                :placeholder="$t('m.Enter_the_contest_password')"
                @keydown.enter.native="checkPassword"
                style="width:70%"
              />
              <el-button
                type="primary"
                @click="checkPassword"
                style="float:right;"
                >{{ $t('m.Enter') }}</el-button
              >
            </el-form>
          </el-card>
          <el-card class="box-card">
            <Markdown
              :isAvoidXss="contest.gid != null"
              :content="contest.description"
            >
            </Markdown>
          </el-card>
        </el-tab-pane>

        <el-tab-pane
          name="ContestProblemList"
          lazy
          :disabled="contestMenuDisabled"
        >
          <span slot="label"
            ><i class="fa fa-list" aria-hidden="true"></i>&nbsp;{{
              $t('m.Problem')
            }}</span
          >
          <transition name="el-zoom-in-bottom">
            <router-view
              v-if="route_name === 'ContestProblemList'"
            ></router-view>
          </transition>
        </el-tab-pane>

        <el-tab-pane
          name="ContestSubmissionList"
          lazy
          :disabled="contestMenuDisabled"
        >
          <span slot="label"
            ><i class="el-icon-menu"></i>&nbsp;{{ $t('m.Status') }}</span
          >
          <transition name="el-zoom-in-bottom">
            <router-view
              v-if="route_name === 'ContestSubmissionList'"
            ></router-view>
          </transition>
        </el-tab-pane>

        <el-tab-pane name="ContestRank" lazy :disabled="contestMenuDisabled">
          <span slot="label"
            ><i class="fa fa-bar-chart" aria-hidden="true"></i>&nbsp;{{
              $t('m.NavBar_Rank')
            }}</span
          >
          <transition name="el-zoom-in-bottom">
            <router-view v-if="route_name === 'ContestRank'"></router-view>
          </transition>
        </el-tab-pane>

        <el-tab-pane
          name="ContestAnnouncementList"
          lazy
          :disabled="contestMenuDisabled"
        >
          <span slot="label"
            ><i class="fa fa-bullhorn" aria-hidden="true"></i>&nbsp;{{
              $t('m.Announcement')
            }}</span
          >
          <transition name="el-zoom-in-bottom">
            <router-view
              v-if="route_name === 'ContestAnnouncementList'"
            ></router-view>
          </transition>
        </el-tab-pane>

        <el-tab-pane
          name="ContestComment"
          lazy
          :disabled="contestMenuDisabled"
          v-if="websiteConfig.openContestComment"
        >
          <span slot="label"
            ><i class="fa fa-commenting" aria-hidden="true"></i>&nbsp;{{
              $t('m.Comment')
            }}</span
          >
          <transition name="el-zoom-in-bottom">
            <router-view v-if="route_name === 'ContestComment'"></router-view>
          </transition>
        </el-tab-pane>

        <el-tab-pane
          name="ContestPrint"
          lazy
          :disabled="contestMenuDisabled"
          v-if="contest.openPrint"
        >
          <span slot="label"
            ><i class="el-icon-printer"></i>&nbsp;{{ $t('m.Print') }}</span
          >
          <transition name="el-zoom-in-bottom">
            <router-view v-if="route_name === 'ContestPrint'"></router-view>
          </transition>
        </el-tab-pane>

        <el-tab-pane
          name="ContestACInfo"
          lazy
          :disabled="contestMenuDisabled"
          v-if="showAdminHelper"
        >
          <span slot="label"
            ><i class="el-icon-s-help" aria-hidden="true"></i>&nbsp;{{
              $t('m.Admin_Helper')
            }}</span
          >
          <transition name="el-zoom-in-bottom">
            <router-view v-if="route_name === 'ContestACInfo'"></router-view>
          </transition>
        </el-tab-pane>

        <el-tab-pane
          name="ContestAdminPrint"
          lazy
          :disabled="contestMenuDisabled"
          v-if="isContestAdmin && contest.openPrint && !isVpRunning"
        >
          <span slot="label"
            ><i class="el-icon-printer"></i>&nbsp;{{
              $t('m.Admin_Print')
            }}</span
          >
          <transition name="el-zoom-in-bottom">
            <router-view
              v-if="route_name === 'ContestAdminPrint'"
            ></router-view>
          </transition>
        </el-tab-pane>

        <el-tab-pane
          name="ContestRejudgeAdmin"
          lazy
          :disabled="contestMenuDisabled"
          v-if="isSuperAdmin && !isVpRunning"
        >
          <span slot="label"
            ><i class="el-icon-refresh" aria-hidden="true"></i>&nbsp;{{
              $t('m.Rejudge')
            }}</span
          >
          <transition name="el-zoom-in-bottom">
            <router-view
              v-if="route_name === 'ContestRejudgeAdmin'"
            ></router-view>
          </transition>
        </el-tab-pane>

        <el-tab-pane
          name="ScrollBoard"
          lazy
          :disabled="contestMenuDisabled"
          v-if="showScrollBoard"
        >
          <span slot="label"
            ><i class="el-icon-video-camera-solid" aria-hidden="true"></i>&nbsp;{{
              $t('m.ScrollBoard')
            }}</span
          >
          <transition name="el-zoom-in-bottom">
            <router-view v-if="route_name === 'ScrollBoard'"></router-view>
          </transition>
        </el-tab-pane>
      </el-tabs>
    </div>
  </div>
</template>
<script>
import time from '@/common/time';
import moment from 'moment';
import api from '@/common/api';
import { mapState, mapGetters, mapActions } from 'vuex';
import { addCodeBtn } from '@/common/codeblock';
import {
  CONTEST_STATUS_REVERSE,
  CONTEST_STATUS,
  CONTEST_TYPE_REVERSE,
  RULE_TYPE,
  buildContestAnnounceKey,
} from '@/common/constants';
import myMessage from '@/common/message';
import storage from '@/common/storage';
import Markdown from '@/components/oj/common/Markdown';
export default {
  name: 'ContestDetails',
  components: {
    Markdown,
  },
  data() {
    return {
      route_name: 'contestDetails',
      timer: null,
      announceTimer: null,
      CONTEST_STATUS: {},
      CONTEST_STATUS_REVERSE: {},
      CONTEST_TYPE_REVERSE: {},
      RULE_TYPE: {},
      btnLoading: false,
      contestPassword: '',
      vpDialogVisible: false,
      vpStartMode: 'now',
      vpScheduleTime: null,
      vpLoading: false,
      vpPickerOptions: {
        disabledDate(date) {
          return date.getTime() < Date.now() - 24 * 3600 * 1000;
        },
      },
    };
  },
  created() {
    this.contestID = this.$route.params.contestID;
    this.route_name = this.$route.name;
    if (this.route_name == 'ContestProblemDetails') {
      this.route_name = 'ContestProblemList';
    }
    if (this.route_name == 'ContestSubmissionDetails') {
      this.route_name = 'ContestSubmissionList';
    }
    this.CONTEST_TYPE_REVERSE = Object.assign({}, CONTEST_TYPE_REVERSE);
    this.CONTEST_STATUS = Object.assign({}, CONTEST_STATUS);
    this.CONTEST_STATUS_REVERSE = Object.assign({}, CONTEST_STATUS_REVERSE);
    this.RULE_TYPE = Object.assign({}, RULE_TYPE);
    this.$store.dispatch('getContest').then((res) => {
      this.changeDomTitle({ title: res.data.data.title });
      let data = res.data.data;
      let endTime = moment(data.endTime);
      this.ensureTimerRunning();
      // 如果当前时间还是在正式比赛结束前的时间，开启获取比赛公告的定时器
      if (endTime.isAfter(moment(data.now))) {
        this.announceTimer = setInterval(() => {
          let key = buildContestAnnounceKey(this.userInfo.uid, this.contestID);
          let readAnnouncementList = storage.get(key) || [];
          let reqData = {
            cid: this.contestID,
            readAnnouncementList: readAnnouncementList,
          };

          api.getContestUserNotReadAnnouncement(reqData).then((announceRes) => {
            let newAnnounceList = announceRes.data.data;
            for (let i = 0; i < newAnnounceList.length; i++) {
              readAnnouncementList.push(newAnnounceList[i].id);
              this.$notify({
                title: newAnnounceList[i].title,
                message:
                  '<p style="text-align:center;"><i class="el-icon-time"> ' +
                  time.utcToLocal(newAnnounceList[i].gmtCreate) +
                  '</i></p>' +
                  '<p style="text-align:center;color:#409eff">' +
                  this.$i18n.t(
                    'm.Please_check_the_contest_announcement_for_details'
                  ) +
                  '</p>',
                type: 'warning',
                dangerouslyUseHTMLString: true,
                duration: 0,
              });
            }
            storage.set(key, readAnnouncementList);
          });
        }, 60 * 1000);
      }

      if (this.isVpScheduled && this.$route.name !== 'ContestDetails') {
        this.$router.replace({
          name: 'ContestDetails',
          params: { contestID: this.contestID },
        });
      }

      this.$nextTick((_) => {
        addCodeBtn();
      });
    });
  },
  methods: {
    ...mapActions(['changeDomTitle']),
    ensureTimerRunning() {
      const contestActive =
        this.contest &&
        this.contest.endTime &&
        moment(this.contest.endTime).isAfter(this.now);
      if ((contestActive || this.isVpScheduled || this.isVpRunning) && !this.timer) {
        this.timer = setInterval(() => {
          this.$store.commit('nowAdd1s');
        }, 1000);
      }
    },
    formatTooltip() {
      if (this.isVpScheduled) {
        return '00:00:00';
      }
      if (this.isVpRunning) {
        return time.secondFormat(this.BeginToNowDuration);
      }
      if (this.contest.status == -1) {
        return '00:00:00';
      } else if (this.contest.status == 0) {
        return time.secondFormat(this.BeginToNowDuration);
      } else {
        return time.secondFormat(this.contest.duration);
      }
    },
    openVpDialog() {
      this.vpStartMode = 'now';
      this.vpScheduleTime = moment()
        .add(10, 'minutes')
        .seconds(0)
        .milliseconds(0)
        .toDate();
      this.vpDialogVisible = true;
    },
    submitStartVp() {
      let startTime = null;
      if (this.vpStartMode === 'schedule') {
        if (!this.vpScheduleTime) {
          myMessage.warning(this.$i18n.t('m.VP_Schedule_Time_Placeholder'));
          return;
        }
        startTime = this.vpScheduleTime;
      }
      this.doStartVp(startTime);
    },
    startVpImmediately() {
      this.doStartVp(null);
    },
    doStartVp(startTime) {
      this.vpLoading = true;
      api
        .startContestVp({
          cid: Number(this.contestID),
          startTime: startTime,
        })
        .then(
          (res) => {
            this.vpLoading = false;
            this.vpDialogVisible = false;
            const vpInfo = res.data.data;
            this.$store.commit('now', { now: moment() });
            this.$store.commit('changeVpInfo', { vpInfo });
            this.ensureTimerRunning();
            if (vpInfo && vpInfo.status === CONTEST_STATUS.SCHEDULED) {
              myMessage.success(this.$i18n.t('m.VP_Scheduled_Toast'));
              if (this.$route.name !== 'ContestDetails') {
                this.$router.push({
                  name: 'ContestDetails',
                  params: { contestID: this.contestID },
                });
              }
            } else {
              myMessage.success(this.$i18n.t('m.VP_Started_Toast'));
              this.$store.dispatch('getContestProblems');
              if (this.$route.name !== 'ContestProblemList') {
                this.$router.push({
                  name: 'ContestProblemList',
                  params: { contestID: this.contestID },
                });
              }
            }
          },
          () => {
            this.vpLoading = false;
          }
        );
    },
    cancelScheduledVp() {
      this.vpLoading = true;
      api
        .stopContestVp({ cid: Number(this.contestID) })
        .then(
          (res) => {
            this.vpLoading = false;
            this.$store.commit('changeVpInfo', {
              vpInfo: (res && res.data && res.data.data) || null,
            });
            myMessage.info(this.$i18n.t('m.VP_Cancel_Success'));
          },
          () => {
            this.vpLoading = false;
          }
        );
    },
    confirmStopVp() {
      this.$confirm(
        this.$i18n.t('m.VP_Stop_Confirm_Content'),
        this.$i18n.t('m.VP_Stop_Confirm_Title'),
        {
          type: 'warning',
        }
      )
        .then(() => {
          this.vpLoading = true;
          api
            .stopContestVp({ cid: Number(this.contestID) })
            .then(
              (res) => {
                this.vpLoading = false;
                this.$store.commit('changeVpInfo', { vpInfo: res.data.data });
                this.$store.commit('changeIncludeVp', { value: true });
                this.$store.dispatch('getContestProblems');
                myMessage.success(this.$i18n.t('m.VP_Stopped_Toast'));
              },
              () => {
                this.vpLoading = false;
              }
            );
        })
        .catch(() => {});
    },
    checkPassword() {
      if (this.contestPassword === '') {
        myMessage.warning(this.$i18n.t('m.Enter_the_contest_password'));
        return;
      }
      this.btnLoading = true;
      api.registerContest(this.contestID + '', this.contestPassword).then(
        () => {
          myMessage.success(this.$i18n.t('m.Register_contest_successfully'));
          this.$store.commit('contestIntoAccess', { intoAccess: true });
          this.$store.commit('contestSubmitAccess', { submitAccess: true });
          this.btnLoading = false;
        },
        () => {
          this.btnLoading = false;
        }
      );
    },
    tabClick(tab) {
      let name = tab.name;
      if (name !== this.$route.name) {
        this.$router.push({ name: name });
      }
    },
    toGroupContestList(gid) {
      this.$router.push({
        name: 'GroupContestList',
        params: {
          groupID: gid,
        },
      });
    },
  },
  computed: {
    ...mapState({
      contest: (state) => state.contest.contest,
      now: (state) => state.contest.now,
      vpInfo: (state) => state.contest.vpInfo,
    }),
    ...mapGetters([
      'contestMenuDisabled',
      'contestRuleType',
      'contestStatus',
      'countdown',
      'isShowContestSetting',
      'BeginToNowDuration',
      'isContestAdmin',
      'isSuperAdmin',
      'isAuthenticated',
      'ContestRealTimePermission',
      'passwordFormVisible',
      'userInfo',
      'websiteConfig',
      'isContestVpAllowed',
      'vpStatus',
      'isVpScheduled',
      'isVpRunning',
      'isVpEnded',
      'isVpSealed',
    ]),
    showVpPanel() {
      return (
        this.isAuthenticated &&
        this.isContestVpAllowed &&
        !this.passwordFormVisible
      );
    },
    formattedDuration() {
      return time.secondFormat(this.contest.duration || 0);
    },
    progressValue: {
      get: function() {
        return this.$store.getters.progressValue;
      },
      set: function() {},
    },
    timeStep() {
      return this.contest.duration ? 100 / this.contest.duration : 1;
    },
    countdownColor() {
      if (this.isVpScheduled) {
        return 'color:' + CONTEST_STATUS_REVERSE[CONTEST_STATUS.SCHEDULED].color;
      }
      if (this.isVpRunning) {
        return 'color:' + CONTEST_STATUS_REVERSE[CONTEST_STATUS.RUNNING].color;
      }
      if (this.contestStatus != null && CONTEST_STATUS_REVERSE[this.contestStatus]) {
        return 'color:' + CONTEST_STATUS_REVERSE[this.contestStatus].color;
      }
    },
    showAdminHelper() {
      return (
        this.isContestAdmin &&
        this.contestRuleType === RULE_TYPE.ACM &&
        !this.isVpRunning
      );
    },
    showScrollBoard() {
      return (
        this.isContestAdmin &&
        this.contestRuleType === RULE_TYPE.ACM &&
        !this.isVpRunning
      );
    },
    contestEnded() {
      return this.contestStatus === CONTEST_STATUS.ENDED && !this.isVpRunning;
    },
    isContainsAfterContestJudge: {
      get() {
        return this.$store.state.contest.isContainsAfterContestJudge;
      },
      set(value) {
        this.$store.commit('changeContainsAfterContestJudge', { value: value });
      },
    },
    includeVp: {
      get() {
        return this.$store.state.contest.includeVp;
      },
      set(value) {
        this.$store.commit('changeIncludeVp', { value: value });
      },
    },
  },
  watch: {
    $route(newVal) {
      this.route_name = newVal.name;
      if (newVal.name == 'ContestProblemDetails') {
        this.route_name = 'ContestProblemList';
      } else if (this.route_name == 'ContestSubmissionDetails') {
        this.route_name = 'ContestSubmissionList';
      }
      this.contestID = newVal.params.contestID;
      this.changeDomTitle({ title: this.contest.title });
    },
    vpStatus(newVal, oldVal) {
      if (oldVal === CONTEST_STATUS.SCHEDULED && newVal === CONTEST_STATUS.RUNNING) {
        myMessage.success(this.$i18n.t('m.VP_Started_Toast'));
        this.$store.dispatch('getContestProblems');
      } else if (oldVal === CONTEST_STATUS.RUNNING && newVal === CONTEST_STATUS.ENDED) {
        this.$store.commit('changeIncludeVp', { value: true });
        this.$store.dispatch('getContestProblems');
        myMessage.info(this.$i18n.t('m.VP_Ended_Toast'));
      }
    },
  },
  beforeDestroy() {
    clearInterval(this.timer);
    clearInterval(this.announceTimer);
    this.$store.commit('clearContest');
  },
};
</script>
<style scoped>
.panel-title {
  font-size: 1.5rem !important;
  font-weight: 500;
}
@media screen and (min-width: 768px) {
  .contest-time .left {
    text-align: left;
  }
  .contest-time .right {
    text-align: right;
  }
  .password-form-card {
    width: 400px;
    margin: 0 auto;
  }
}
@media screen and (max-width: 768px) {
  .contest-time .left,
  .contest-time .right {
    text-align: center;
  }
}
/deep/.el-slider__button {
  width: 20px !important;
  height: 20px !important;
  background-color: #409eff !important;
}
/deep/.el-slider__button-wrapper {
  z-index: 500;
}
/deep/.el-slider__bar {
  height: 10px !important;
  background-color: #09be24 !important;
}
/deep/ .el-card__header {
  border-bottom: 0px;
  padding-bottom: 0px;
}
/deep/.el-tabs__nav-wrap {
  background: #fff;
  border-radius: 3px;
}
/deep/.el-tabs--top .el-tabs__item.is-top:nth-child(2) {
  padding-left: 20px;
}
.contest-title {
  text-align: center;
}
.contest-time {
  width: 100%;
  font-size: 16px;
}
.el-tag--dark {
  border-color: #fff;
}
.el-tag {
  color: rgb(25, 190, 107);
  background: #fff;
  border: 1px solid #e9eaec;
  font-size: 18px;
}
.sub-menu {
  margin-top: 15px;
}
.password-form-tips {
  text-align: center;
  font-size: 14px;
}
.vp-banner {
  margin-top: 14px;
}
.vp-banner-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  padding: 10px 14px;
  border-radius: 6px;
  border: 1px solid #e4e7ed;
  background: #f8fafc;
}
.vp-banner-inner.is-running {
  background: #f0f9eb;
  border-color: #c2e7b0;
}
.vp-banner-inner.is-scheduled {
  background: #fdf6ec;
  border-color: #f5dab1;
}
.vp-banner-info {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 13px;
  color: #606266;
}
.vp-banner-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}
.vp-badge {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 8px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 600;
}
.vp-badge.is-running {
  background: #19be6b;
  color: #fff;
}
.vp-badge.is-sealed {
  background: #e6a23c;
  color: #fff;
}
.vp-badge.is-scheduled {
  background: #e6a23c;
  color: #fff;
}
.vp-badge.is-ended {
  background: #722ed1;
  color: #fff;
}
.vp-dialog-rules {
  padding: 10px 12px;
  border-radius: 6px;
  background: #f4f6f9;
  color: #606266;
  font-size: 13px;
  line-height: 1.7;
}
.vp-dialog-rules p {
  margin: 0;
}
</style>
