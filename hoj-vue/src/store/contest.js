import moment from 'moment'
import api from '@/common/api'
import { CONTEST_STATUS, CONTEST_TYPE } from '@/common/constants'
import time from '@/common/time'

const state = {
  now: moment(),
  intoAccess: false, // 比赛进入权限
  submitAccess: false, // 保护比赛的提交权限
  forceUpdate: false, // 强制实时榜单
  removeStar: false, // 榜单去除打星队伍
  concernedList: [], // 关注队伍
  isContainsAfterContestJudge: false, // 是否包含比赛结束后的提交
  includeVp: false, // 赛后榜单是否包含虚拟参赛(VP)记录
  vpInfo: null, // 当前用户的虚拟参赛状态
  contest: {
    auth: CONTEST_TYPE.PUBLIC,
    openPrint: false,
    rankShowName: 'username',
    allowEndSubmit: false,
    allowVp: true,
  },
  contestProblems: [],
  itemVisible: {
    table: true,
    chart: true,
  },
  disPlayIdMapColor: {}, // 展示id对应的气球颜色
  groupContestAuth: 0,
}

const getters = {
  contestStatus: (state) => {
    return state.contest.status
  },
  contestRuleType: (state) => {
    return state.contest.type
  },
  isContestAdmin: (state, getters, _, rootGetters) => {
    return (
      rootGetters.isAuthenticated &&
      (state.contest.author === rootGetters.userInfo.username ||
        rootGetters.isSuperAdmin ||
        state.groupContestAuth == 5)
    )
  },
  isContainsAfterContestJudge: (state) => {
    return state.isContainsAfterContestJudge
  },
  includeVp: (state) => {
    return state.includeVp
  },
  isContestVpAllowed: (state, getters) => {
    return (
      getters.contestStatus === CONTEST_STATUS.ENDED &&
      state.contest.allowVp !== false
    )
  },
  vpStatus: (state, getters) => {
    if (!getters.isContestVpAllowed || !state.vpInfo) {
      return null
    }
    if (state.vpInfo.status === CONTEST_STATUS.ENDED) {
      return CONTEST_STATUS.ENDED
    }
    const vpStart = moment(state.vpInfo.startTime)
    const vpEnd = moment(state.vpInfo.endTime)
    if (state.now.isBefore(vpStart)) {
      return CONTEST_STATUS.SCHEDULED
    }
    if (state.now.isBefore(vpEnd)) {
      return CONTEST_STATUS.RUNNING
    }
    return CONTEST_STATUS.ENDED
  },
  isVpScheduled: (state, getters) => {
    return getters.vpStatus === CONTEST_STATUS.SCHEDULED
  },
  isVpRunning: (state, getters) => {
    return getters.vpStatus === CONTEST_STATUS.RUNNING
  },
  isVpEnded: (state, getters) => {
    return getters.vpStatus === CONTEST_STATUS.ENDED
  },
  vpElapsedSeconds: (state, getters) => {
    if (!getters.isVpRunning || !state.vpInfo) {
      return 0
    }
    const diff = state.now.diff(moment(state.vpInfo.startTime), 'seconds')
    const duration = state.contest.duration || 0
    return duration > 0 ? Math.min(duration, Math.max(0, diff)) : Math.max(0, diff)
  },
  isVpSealed: (state, getters) => {
    if (!getters.isVpRunning || !state.contest.sealRank || !state.vpInfo) {
      return false
    }
    const sealOffset = state.vpInfo.sealOffsetSeconds
    return sealOffset != null && sealOffset >= 0 && getters.vpElapsedSeconds >= sealOffset
  },
  canSubmit: (state, getters) => {
    return (
      state.intoAccess ||
      state.submitAccess ||
      state.contest.auth === CONTEST_TYPE.PUBLIC ||
      getters.isContestAdmin
    )
  },
  contestMenuDisabled: (state, getters) => {
    if (getters.isVpScheduled) return true
    if (getters.isContestAdmin) return false
    if (getters.contestStatus === CONTEST_STATUS.SCHEDULED) return true

    if (state.contest.auth === CONTEST_TYPE.PRIVATE) {
      return !state.intoAccess
    }
  },

  // 榜单是否实时刷新
  ContestRealTimePermission: (state, getters) => {
    if (getters.isVpRunning) {
      return !getters.isVpSealed
    }
    if (getters.contestStatus === CONTEST_STATUS.ENDED) {
      return true
    }
    if (getters.isContestAdmin) {
      return true
    }
    if (state.contest.sealRank === true) {
      return !state.now.isAfter(moment(state.contest.sealRankTime))
    } else {
      return true
    }
  },
  problemSubmitDisabled: (state, getters, _, rootGetters) => {
    if (!rootGetters.isAuthenticated) {
      return true
    }
    if (getters.isVpScheduled) {
      return true
    }
    if (getters.isVpRunning) {
      return !getters.canSubmit
    }
    if (getters.contestStatus === CONTEST_STATUS.ENDED) {
      return !state.contest.allowEndSubmit
    } else if (getters.contestStatus === CONTEST_STATUS.SCHEDULED) {
      return !getters.isContestAdmin
    }
    return false
  },
  // 是否需要显示密码验证框
  passwordFormVisible: (state, getters) => {
    return (
      state.contest.auth !== CONTEST_TYPE.PUBLIC &&
      state.contest.auth !== CONTEST_TYPE.PROTECTED &&
      !state.intoAccess &&
      !getters.isContestAdmin
    )
  },
  contestStartTime: (state) => {
    return moment(state.contest.startTime)
  },
  contestEndTime: (state) => {
    return moment(state.contest.endTime)
  },
  // 比赛计时文本显示
  countdown: (state, getters) => {
    if (getters.isVpScheduled && state.vpInfo) {
      const remainSec = Math.max(0, moment(state.vpInfo.startTime).diff(state.now, 'seconds'))
      return 'VP -' + time.secondFormat(remainSec)
    }
    if (getters.isVpRunning && state.vpInfo) {
      const remainSec = Math.max(0, moment(state.vpInfo.endTime).diff(state.now, 'seconds'))
      return 'VP -' + time.secondFormat(remainSec)
    }
    if (getters.contestStatus === CONTEST_STATUS.SCHEDULED) {
      let durationMs = getters.contestStartTime.diff(state.now, 'seconds')
      let duration = moment.duration(durationMs, 'seconds')
      if (duration.weeks() > 0) {
        return 'Start At ' + duration.humanize()
      }
      if (duration.asSeconds() <= 0) {
        state.contest.status = CONTEST_STATUS.RUNNING
      }
      let texts = time.secondFormat(durationMs)
      return '-' + texts
    } else if (getters.contestStatus === CONTEST_STATUS.RUNNING) {
      if (getters.contestEndTime.diff(state.now, 'seconds') > 0) {
        let texts = time.secondFormat(getters.contestEndTime.diff(state.now, 'seconds'))
        return '-' + texts
      } else {
        state.contest.status = CONTEST_STATUS.ENDED
        return '00:00:00'
      }
    } else {
      return 'Ended'
    }
  },
  // 比赛开始到现在经过的秒数
  BeginToNowDuration: (state, getters) => {
    if (getters.isVpRunning) {
      return getters.vpElapsedSeconds
    }
    return moment.duration(state.now.diff(getters.contestStartTime, 'seconds'), 'seconds').asSeconds()
  },

  // 比赛进度条显示
  progressValue: (state, getters) => {
    if (getters.isVpScheduled) {
      return 0
    }
    if (getters.isVpRunning) {
      if (!state.contest.duration) return 0
      return Math.min(100, (getters.vpElapsedSeconds / state.contest.duration) * 100)
    }
    if (getters.contestStatus === CONTEST_STATUS.SCHEDULED) {
      return 0
    } else if (getters.contestStatus === CONTEST_STATUS.RUNNING) {
      let duration = getters.BeginToNowDuration
      return (duration / state.contest.duration) * 100
    } else {
      return 100
    }
  },

  isShowContestSetting: (state, getters) => {
    return (
      getters.contestStatus === CONTEST_STATUS.ENDED &&
      !getters.isVpScheduled &&
      !getters.isVpRunning &&
      (state.contest.allowEndSubmit || state.contest.allowVp !== false)
    )
  },
}

const mutations = {
  changeContest(state, payload) {
    state.contest = payload.contest
    state.vpInfo = payload.contest ? payload.contest.vpInfo || null : null
  },
  changeVpInfo(state, payload) {
    state.vpInfo = payload.vpInfo || null
    if (state.contest) {
      state.contest.vpInfo = state.vpInfo
    }
  },
  changeContestItemVisible(state, payload) {
    state.itemVisible = { ...state.itemVisible, ...payload }
  },
  changeRankForceUpdate(state, payload) {
    state.forceUpdate = payload.value
  },
  changeRankRemoveStar(state, payload) {
    state.removeStar = payload.value
  },
  changeContainsAfterContestJudge(state, payload) {
    state.isContainsAfterContestJudge = payload.value
  },
  changeIncludeVp(state, payload) {
    state.includeVp = payload.value
  },
  changeConcernedList(state, payload) {
    state.concernedList = payload.value
  },
  changeContestProblems(state, payload) {
    state.contestProblems = payload.contestProblems
    let tmp = {}
    for (var j = 0, len = payload.contestProblems.length; j < len; j++) {
      tmp[payload.contestProblems[j].displayId] = payload.contestProblems[j].color
    }
    state.disPlayIdMapColor = tmp
  },
  changeContestRankLimit(state, payload) {
    state.rankLimit = payload.rankLimit
  },
  contestIntoAccess(state, payload) {
    state.intoAccess = payload.intoAccess
  },
  changeGroupContestAuth(state, payload) {
    state.groupContestAuth = payload.groupContestAuth
  },
  contestSubmitAccess(state, payload) {
    state.submitAccess = payload.submitAccess
  },
  clearContest(state) {
    state.contest = {}
    state.contestProblems = []
    state.intoAccess = false
    state.submitAccess = false
    state.itemVisible = {
      table: true,
      chart: true,
      realName: false,
    }
    state.forceUpdate = false
    state.removeStar = false
    state.groupContestAuth = 0
    state.isContainsAfterContestJudge = false
    state.includeVp = false
    state.vpInfo = null
  },
  now(state, payload) {
    state.now = payload.now
  },
  nowAdd1s(state) {
    state.now = moment(state.now.add(1, 's'))
  },
}

const actions = {
  getContest({ commit, rootState, dispatch }) {
    return new Promise((resolve, reject) => {
      api.getContest(rootState.route.params.contestID).then(
        (res) => {
          resolve(res)
          let contest = res.data.data
          commit('changeContest', { contest: contest })
          if (contest.gid) {
            dispatch('getGroupContestAuth', { gid: contest.gid })
          }
          commit('now', { now: moment(contest.now) })
          if (contest.auth == CONTEST_TYPE.PRIVATE) {
            dispatch('getContestAccess', { auth: CONTEST_TYPE.PRIVATE })
          } else if (contest.auth == CONTEST_TYPE.PROTECTED) {
            dispatch('getContestAccess', { auth: CONTEST_TYPE.PROTECTED })
          }
        },
        (err) => {
          reject(err)
        }
      )
    })
  },
  getScoreBoardContestInfo({ commit, rootState }) {
    return new Promise((resolve, reject) => {
      api.getScoreBoardContestInfo(rootState.route.params.contestID).then(
        (res) => {
          resolve(res)
          let contest = res.data.data.contest
          commit('changeContest', { contest: contest })
          commit('now', { now: moment(contest.now) })
        },
        (err) => {
          reject(err)
        }
      )
    })
  },

  getContestProblems({ commit, rootState }) {
    return new Promise((resolve, reject) => {
      api
        .getContestProblemList(
          rootState.route.params.contestID,
          rootState.contest.isContainsAfterContestJudge
        )
        .then(
          (res) => {
            resolve(res)
            commit('changeContestProblems', { contestProblems: res.data.data })
          },
          (err) => {
            commit('changeContestProblems', { contestProblems: [] })
            reject(err)
          }
        )
    })
  },
  getContestAccess({ commit, rootState }, contestType) {
    return new Promise((resolve) => {
      api
        .getContestAccess(rootState.route.params.contestID)
        .then((res) => {
          if (contestType.auth == CONTEST_TYPE.PRIVATE) {
            commit('contestIntoAccess', { intoAccess: res.data.data.access })
          } else {
            commit('contestSubmitAccess', { submitAccess: res.data.data.access })
          }
          resolve(res)
        })
        .catch()
    })
  },
  getGroupContestAuth({ commit }, gid) {
    return new Promise((resolve) => {
      api
        .getGroupAuth(gid.gid)
        .then((res) => {
          commit('changeGroupContestAuth', { groupContestAuth: res.data.data })
          resolve(res)
        })
        .catch()
    })
  },
}

export default {
  state,
  mutations,
  getters,
  actions,
}
