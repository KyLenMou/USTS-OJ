package top.hcode.hoj.manager.oj;

import cn.hutool.core.date.DateUnit;
import cn.hutool.core.date.DateUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.apache.shiro.SecurityUtils;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.util.StringUtils;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.exception.StatusForbiddenException;
import top.hcode.hoj.dao.contest.ContestEntityService;
import top.hcode.hoj.dao.contest.ContestVpEntityService;
import top.hcode.hoj.pojo.dto.ContestVpDTO;
import top.hcode.hoj.pojo.entity.contest.Contest;
import top.hcode.hoj.pojo.entity.contest.ContestVp;
import top.hcode.hoj.pojo.vo.ContestVpVO;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.RedisUtils;
import top.hcode.hoj.validator.ContestValidator;
import top.hcode.hoj.validator.GroupValidator;

import javax.annotation.Resource;
import java.util.Arrays;
import java.util.Date;
import java.util.Objects;

@Component
public class ContestVpManager {

    private static final long IMMEDIATE_START_GRACE_MS = 5000L;

    private static final long PAST_TOLERANCE_MS = 60000L;

    private static final long MAX_SCHEDULE_AHEAD_MS = 30L * 24 * 3600 * 1000L;

    private static final String START_VP_LOCK_PREFIX = "contest_vp_lock:";

    private static final long START_VP_LOCK_TTL_SECONDS = 10L;

    @Resource
    private ContestEntityService contestEntityService;

    @Resource
    private ContestVpEntityService contestVpEntityService;

    @Resource
    private ContestValidator contestValidator;

    @Resource
    private GroupValidator groupValidator;

    @Resource
    private RedisUtils redisUtils;

    public boolean isContestUnsealed(Contest contest) {
        return contest != null
                && !(Boolean.TRUE.equals(contest.getSealRank()) && Boolean.FALSE.equals(contest.getAutoRealRank()));
    }

    public boolean isContestVpEnabled(Contest contest) {
        return contest != null
                && Objects.equals(contest.getStatus(), Constants.Contest.STATUS_ENDED.getCode())
                && !Boolean.FALSE.equals(contest.getAllowVp())
                && isContestUnsealed(contest);
    }

    public ContestVp getLatestValidVp(Long cid, String uid) {
        if (cid == null || StringUtils.isEmpty(uid)) {
            return null;
        }
        QueryWrapper<ContestVp> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("cid", cid)
                .eq("uid", uid)
                .in("status", Arrays.asList(ContestVp.STATUS_NORMAL, ContestVp.STATUS_EARLY_ENDED))
                .orderByDesc("id")
                .last("limit 1");
        return contestVpEntityService.getOne(queryWrapper, false);
    }

    public ContestVp getRunningVp(Contest contest, String uid, Date now) {
        if (!isContestVpEnabled(contest) || StringUtils.isEmpty(uid)) {
            return null;
        }
        ContestVp vp = getLatestValidVp(contest.getId(), uid);
        if (vp == null || !Objects.equals(vp.getStatus(), ContestVp.STATUS_NORMAL)) {
            return null;
        }
        Date current = now != null ? now : new Date();
        if (!current.before(vp.getStartTime()) && current.before(vp.getEndTime())) {
            return vp;
        }
        return null;
    }

    public ContestVp getScheduledVp(Contest contest, String uid, Date now) {
        if (!isContestVpEnabled(contest) || StringUtils.isEmpty(uid)) {
            return null;
        }
        ContestVp vp = getLatestValidVp(contest.getId(), uid);
        if (vp == null || !Objects.equals(vp.getStatus(), ContestVp.STATUS_NORMAL)) {
            return null;
        }
        Date current = now != null ? now : new Date();
        return current.before(vp.getStartTime()) ? vp : null;
    }

    public ContestVpVO getContestVpVO(Contest contest, String uid, Date now) {
        if (!isContestVpEnabled(contest) || StringUtils.isEmpty(uid)) {
            return null;
        }
        ContestVp vp = getLatestValidVp(contest.getId(), uid);
        return vp == null ? null : toContestVpVO(contest, vp, now != null ? now : new Date());
    }

    public ContestVpVO toContestVpVO(Contest contest, ContestVp vp, Date now) {
        if (contest == null || vp == null) {
            return null;
        }
        Date current = now != null ? now : new Date();
        int computedStatus;
        if (Objects.equals(vp.getStatus(), ContestVp.STATUS_EARLY_ENDED) || !current.before(vp.getEndTime())) {
            computedStatus = Constants.Contest.STATUS_ENDED.getCode();
        } else if (current.before(vp.getStartTime())) {
            computedStatus = Constants.Contest.STATUS_SCHEDULED.getCode();
        } else {
            computedStatus = Constants.Contest.STATUS_RUNNING.getCode();
        }
        return new ContestVpVO()
                .setId(vp.getId())
                .setCid(vp.getCid())
                .setStatus(computedStatus)
                .setStartTime(vp.getStartTime())
                .setEndTime(vp.getEndTime())
                .setActualEndTime(vp.getActualEndTime())
                .setDuration(contest.getDuration())
                .setSealOffsetSeconds(getSealOffsetSeconds(contest));
    }

    public long getElapsedSeconds(Contest contest, ContestVp runningVp, Date now) {
        if (contest == null || runningVp == null) {
            return 0L;
        }
        Date current = now != null ? now : new Date();
        if (current.before(runningVp.getStartTime())) {
            return 0L;
        }
        long elapsed = DateUtil.between(runningVp.getStartTime(), current, DateUnit.SECOND);
        return contest.getDuration() != null ? Math.min(contest.getDuration(), elapsed) : elapsed;
    }

    public long getSealOffsetSeconds(Contest contest) {
        if (contest == null
                || !Boolean.TRUE.equals(contest.getSealRank())
                || contest.getSealRankTime() == null
                || contest.getStartTime() == null
                || contest.getEndTime() == null
                || !contest.getSealRankTime().before(contest.getEndTime())) {
            return -1L;
        }
        if (!contest.getSealRankTime().after(contest.getStartTime())) {
            return 0L;
        }
        return DateUtil.between(contest.getStartTime(), contest.getSealRankTime(), DateUnit.SECOND);
    }

    public boolean isVpSealed(Contest contest, ContestVp runningVp, Date now) {
        long sealOffset = getSealOffsetSeconds(contest);
        if (sealOffset < 0 || runningVp == null) {
            return false;
        }
        return getElapsedSeconds(contest, runningVp, now) >= sealOffset;
    }

    public Date getVpSealStartTime(Contest contest, ContestVp runningVp) {
        long sealOffset = getSealOffsetSeconds(contest);
        if (sealOffset < 0 || runningVp == null) {
            return null;
        }
        return new Date(runningVp.getStartTime().getTime() + sealOffset * 1000L);
    }

    /**
     * 获取当前活跃 VP 映射回正式赛时间轴的可见截止时刻（用于 `< cutoffTime` 严格小于比较）
     */
    public Date getOfficialReplayCutoffTime(Contest contest, ContestVp runningVp, Date now) {
        long elapsedSec = getElapsedSeconds(contest, runningVp, now);
        long sealOffset = getSealOffsetSeconds(contest);
        Date cutoff;
        if (sealOffset >= 0 && elapsedSec >= sealOffset) {
            cutoff = new Date(contest.getStartTime().getTime() + sealOffset * 1000L);
        } else {
            cutoff = new Date(contest.getStartTime().getTime() + (elapsedSec + 1L) * 1000L);
        }
        if (contest.getEndTime() != null && cutoff.after(contest.getEndTime())) {
            return contest.getEndTime();
        }
        return cutoff;
    }

    @Transactional(rollbackFor = Exception.class)
    public ContestVpVO startContestVp(ContestVpDTO contestVpDto) throws StatusFailException, StatusForbiddenException {
        if (contestVpDto == null || contestVpDto.getCid() == null) {
            throw new StatusFailException("错误：比赛ID不能为空！");
        }
        AccountProfile userRolesVo = (AccountProfile) SecurityUtils.getSubject().getPrincipal();
        boolean isRoot = SecurityUtils.getSubject().hasRole("root");

        Contest contest = contestEntityService.getById(contestVpDto.getCid());
        if (contest == null || !Boolean.TRUE.equals(contest.getVisible())) {
            throw new StatusFailException("对不起，该比赛不存在！");
        }
        if (!Objects.equals(contest.getStatus(), Constants.Contest.STATUS_ENDED.getCode())) {
            throw new StatusFailException("仅已结束的比赛支持开启虚拟参赛！");
        }
        if (Boolean.FALSE.equals(contest.getAllowVp())) {
            throw new StatusForbiddenException("该比赛未开放虚拟参赛功能！");
        }
        if (!isContestUnsealed(contest)) {
            throw new StatusForbiddenException("本场比赛尚未解封榜单，暂不支持虚拟参赛！");
        }
        if (contest.getDuration() == null || contest.getDuration() <= 0) {
            throw new StatusFailException("该比赛时长异常，无法开启虚拟参赛！");
        }

        contestValidator.validateContestAuth(contest, userRolesVo, isRoot);
        boolean isContestAdmin = isRoot
                || userRolesVo.getUid().equals(contest.getUid())
                || (Boolean.TRUE.equals(contest.getIsGroup()) && groupValidator.isGroupRoot(userRolesVo.getUid(), contest.getGid()));
        if (!isContestAdmin) {
            contestValidator.validateJudgeAuth(contest, userRolesVo.getUid());
            if (Boolean.TRUE.equals(contest.getOpenAccountLimit())
                    && !contestValidator.validateAccountRule(contest.getAccountLimitRule(), userRolesVo.getUsername())) {
                throw new StatusForbiddenException("对不起！本次比赛只允许符合特定账号规则的用户参赛！");
            }
        }

        String lockKey = START_VP_LOCK_PREFIX + contest.getId() + ":" + userRolesVo.getUid();
        boolean releaseInFinally = false;
        if (redisUtils != null) {
            long count = redisUtils.incr(lockKey, 1);
            if (count > 1) {
                Long ttl = redisUtils.getExpire(lockKey);
                if (ttl == null || ttl < 0) {
                    redisUtils.expire(lockKey, START_VP_LOCK_TTL_SECONDS);
                }
                throw new StatusFailException("操作过于频繁，请稍后再试！");
            }
            redisUtils.expire(lockKey, START_VP_LOCK_TTL_SECONDS);
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCompletion(int status) {
                        redisUtils.del(lockKey);
                    }
                });
            } else {
                releaseInFinally = true;
            }
        }

        try {
            Date now = new Date();
            if (getRunningVp(contest, userRolesVo.getUid(), now) != null) {
                throw new StatusFailException("您当前已有正在进行的虚拟参赛，请先完成或提前结束后再重新开启！");
            }

            Date startTime = contestVpDto.getStartTime();
            if (startTime == null || startTime.getTime() <= now.getTime() + IMMEDIATE_START_GRACE_MS) {
                if (startTime != null && startTime.getTime() < now.getTime() - PAST_TOLERANCE_MS) {
                    throw new StatusFailException("预约开始时间不能早于当前时间！");
                }
                startTime = now;
            } else if (startTime.getTime() > now.getTime() + MAX_SCHEDULE_AHEAD_MS) {
                throw new StatusFailException("预约开始时间不能超过 30 天！");
            }

            Date endTime = new Date(startTime.getTime() + contest.getDuration() * 1000L);
            boolean isScheduledFuture = startTime.after(now);

            UpdateWrapper<ContestVp> cancelScheduledWrapper = new UpdateWrapper<>();
            cancelScheduledWrapper.eq("cid", contest.getId())
                    .eq("uid", userRolesVo.getUid())
                    .eq("status", ContestVp.STATUS_NORMAL)
                    .gt("start_time", now)
                    .set("status", ContestVp.STATUS_CANCELLED)
                    .set("actual_end_time", now);
            contestVpEntityService.update(cancelScheduledWrapper);

            if (!isScheduledFuture) {
                UpdateWrapper<ContestVp> archiveWrapper = new UpdateWrapper<>();
                archiveWrapper.eq("cid", contest.getId())
                        .eq("uid", userRolesVo.getUid())
                        .in("status", Arrays.asList(ContestVp.STATUS_NORMAL, ContestVp.STATUS_EARLY_ENDED))
                        .le("start_time", now)
                        .set("status", ContestVp.STATUS_ARCHIVED);
                contestVpEntityService.update(archiveWrapper);
            }

            ContestVp contestVp = new ContestVp()
                    .setCid(contest.getId())
                    .setUid(userRolesVo.getUid())
                    .setStartTime(startTime)
                    .setEndTime(endTime)
                    .setStatus(ContestVp.STATUS_NORMAL);
            boolean saved = contestVpEntityService.save(contestVp);
            if (!saved) {
                throw new StatusFailException("开启虚拟参赛失败，请稍后再试！");
            }
            return toContestVpVO(contest, contestVp, now);
        } finally {
            if (releaseInFinally) {
                redisUtils.del(lockKey);
            }
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public ContestVpVO stopContestVp(ContestVpDTO contestVpDto) throws StatusFailException {
        if (contestVpDto == null || contestVpDto.getCid() == null) {
            throw new StatusFailException("错误：比赛ID不能为空！");
        }
        AccountProfile userRolesVo = (AccountProfile) SecurityUtils.getSubject().getPrincipal();
        Contest contest = contestEntityService.getById(contestVpDto.getCid());
        if (contest == null || !Boolean.TRUE.equals(contest.getVisible())) {
            throw new StatusFailException("对不起，该比赛不存在！");
        }

        ContestVp vp = getLatestValidVp(contest.getId(), userRolesVo.getUid());
        if (vp == null || !Objects.equals(vp.getStatus(), ContestVp.STATUS_NORMAL)) {
            throw new StatusFailException("当前没有进行中或已预约的虚拟参赛！");
        }

        Date now = new Date();
        if (now.before(vp.getStartTime())) {
            vp.setStatus(ContestVp.STATUS_CANCELLED)
                    .setActualEndTime(now);
            contestVpEntityService.updateById(vp);
            return getContestVpVO(contest, userRolesVo.getUid(), now);
        }
        if (now.before(vp.getEndTime())) {
            vp.setStatus(ContestVp.STATUS_EARLY_ENDED)
                    .setActualEndTime(now);
            contestVpEntityService.updateById(vp);
        }
        return toContestVpVO(contest, vp, now);
    }
}
