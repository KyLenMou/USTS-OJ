package top.hcode.hoj.manager.oj;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.shiro.subject.Subject;
import org.apache.shiro.util.ThreadContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import top.hcode.hoj.common.exception.StatusAccessDeniedException;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.exception.StatusForbiddenException;
import top.hcode.hoj.dao.contest.ContestEntityService;
import top.hcode.hoj.dao.contest.ContestProblemEntityService;
import top.hcode.hoj.dao.contest.ContestRecordEntityService;
import top.hcode.hoj.dao.contest.ContestVpEntityService;
import top.hcode.hoj.dao.judge.JudgeCaseEntityService;
import top.hcode.hoj.dao.judge.JudgeEntityService;
import top.hcode.hoj.dao.problem.CodeTemplateEntityService;
import top.hcode.hoj.dao.problem.LanguageEntityService;
import top.hcode.hoj.dao.problem.ProblemEntityService;
import top.hcode.hoj.dao.problem.ProblemLanguageEntityService;
import top.hcode.hoj.dao.problem.ProblemTagEntityService;
import top.hcode.hoj.dao.problem.TagEntityService;
import top.hcode.hoj.dao.user.UserInfoEntityService;
import top.hcode.hoj.pojo.dto.ContestVpDTO;
import top.hcode.hoj.pojo.dto.PidListDTO;
import top.hcode.hoj.pojo.dto.SubmitIdListDTO;
import top.hcode.hoj.pojo.entity.contest.Contest;
import top.hcode.hoj.pojo.entity.contest.ContestProblem;
import top.hcode.hoj.pojo.entity.contest.ContestRecord;
import top.hcode.hoj.pojo.entity.contest.ContestVp;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.vo.ACMContestRankVO;
import top.hcode.hoj.pojo.vo.ContestRecordVO;
import top.hcode.hoj.pojo.vo.ContestVpVO;
import top.hcode.hoj.pojo.vo.JudgeVO;
import top.hcode.hoj.pojo.vo.OIContestRankVO;
import top.hcode.hoj.pojo.vo.ProblemCountVO;
import top.hcode.hoj.pojo.vo.ProblemInfoVO;
import top.hcode.hoj.pojo.vo.SubmissionInfoVO;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.RedisUtils;
import top.hcode.hoj.validator.AccessValidator;
import top.hcode.hoj.validator.ContestValidator;
import top.hcode.hoj.validator.GroupValidator;

import java.util.*;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class ContestVpTest {

    private ContestVpManager vpManager;
    private BeforeDispatchInitManager initManager;
    private ContestCalculateRankManager rankCalcManager;
    private JudgeManager judgeManager;
    private ProblemManager problemManager;
    private ContestManager contestManager;

    private ContestEntityService contestService;
    private ContestVpEntityService vpService;
    private ContestProblemEntityService contestProblemService;
    private ContestRecordEntityService recordService;
    private JudgeEntityService judgeService;
    private JudgeCaseEntityService judgeCaseService;
    private ProblemEntityService problemService;
    private UserInfoEntityService userInfoService;
    private ContestValidator contestValidator;
    private GroupValidator groupValidator;

    private Subject subject;
    private AccountProfile aliceProfile;
    private Contest endedAcmContest;

    @BeforeEach
    void setUp() {
        subject = mock(Subject.class);
        aliceProfile = new AccountProfile();
        aliceProfile.setUid("u-alice");
        aliceProfile.setUsername("alice");
        aliceProfile.setRealname("Alice");
        when(subject.getPrincipal()).thenReturn(aliceProfile);
        when(subject.hasRole("root")).thenReturn(false);
        ThreadContext.bind(subject);

        contestService = mock(ContestEntityService.class);
        vpService = mock(ContestVpEntityService.class);
        contestProblemService = mock(ContestProblemEntityService.class);
        recordService = mock(ContestRecordEntityService.class);
        judgeService = mock(JudgeEntityService.class);
        judgeCaseService = mock(JudgeCaseEntityService.class);
        problemService = mock(ProblemEntityService.class);
        userInfoService = mock(UserInfoEntityService.class);
        contestValidator = mock(ContestValidator.class);
        groupValidator = mock(GroupValidator.class);

        when(userInfoService.getSuperAdminUidList()).thenReturn(new ArrayList<>());

        vpManager = new ContestVpManager();
        ReflectionTestUtils.setField(vpManager, "contestEntityService", contestService);
        ReflectionTestUtils.setField(vpManager, "contestVpEntityService", vpService);
        ReflectionTestUtils.setField(vpManager, "contestValidator", contestValidator);
        ReflectionTestUtils.setField(vpManager, "groupValidator", groupValidator);

        initManager = new BeforeDispatchInitManager();
        ReflectionTestUtils.setField(initManager, "contestEntityService", contestService);
        ReflectionTestUtils.setField(initManager, "contestProblemEntityService", contestProblemService);
        ReflectionTestUtils.setField(initManager, "contestRecordEntityService", recordService);
        ReflectionTestUtils.setField(initManager, "judgeEntityService", judgeService);
        ReflectionTestUtils.setField(initManager, "problemEntityService", problemService);
        ReflectionTestUtils.setField(initManager, "contestValidator", contestValidator);
        ReflectionTestUtils.setField(initManager, "groupValidator", groupValidator);
        ReflectionTestUtils.setField(initManager, "contestVpManager", vpManager);

        rankCalcManager = new ContestCalculateRankManager();
        ReflectionTestUtils.setField(rankCalcManager, "userInfoEntityService", userInfoService);
        ReflectionTestUtils.setField(rankCalcManager, "contestRecordEntityService", recordService);
        ReflectionTestUtils.setField(rankCalcManager, "contestVpManager", vpManager);

        judgeManager = new JudgeManager();
        ReflectionTestUtils.setField(judgeManager, "judgeEntityService", judgeService);
        ReflectionTestUtils.setField(judgeManager, "judgeCaseEntityService", judgeCaseService);
        ReflectionTestUtils.setField(judgeManager, "problemEntityService", problemService);
        ReflectionTestUtils.setField(judgeManager, "contestEntityService", contestService);
        ReflectionTestUtils.setField(judgeManager, "contestValidator", contestValidator);
        ReflectionTestUtils.setField(judgeManager, "groupValidator", groupValidator);
        ReflectionTestUtils.setField(judgeManager, "accessValidator", mock(AccessValidator.class));
        ReflectionTestUtils.setField(judgeManager, "contestVpManager", vpManager);

        problemManager = new ProblemManager();
        ReflectionTestUtils.setField(problemManager, "judgeEntityService", judgeService);
        ReflectionTestUtils.setField(problemManager, "contestEntityService", contestService);
        ReflectionTestUtils.setField(problemManager, "contestValidator", contestValidator);
        ReflectionTestUtils.setField(problemManager, "contestVpManager", vpManager);

        contestManager = new ContestManager();
        ReflectionTestUtils.setField(contestManager, "contestEntityService", contestService);
        ReflectionTestUtils.setField(contestManager, "contestProblemEntityService", contestProblemService);
        ReflectionTestUtils.setField(contestManager, "problemEntityService", problemService);
        ReflectionTestUtils.setField(contestManager, "problemTagEntityService", mock(ProblemTagEntityService.class));
        ReflectionTestUtils.setField(contestManager, "tagEntityService", mock(TagEntityService.class));
        ReflectionTestUtils.setField(contestManager, "problemLanguageEntityService", mock(ProblemLanguageEntityService.class));
        ReflectionTestUtils.setField(contestManager, "languageEntityService", mock(LanguageEntityService.class));
        ReflectionTestUtils.setField(contestManager, "codeTemplateEntityService", mock(CodeTemplateEntityService.class));
        ReflectionTestUtils.setField(contestManager, "judgeEntityService", judgeService);
        ReflectionTestUtils.setField(contestManager, "userInfoEntityService", userInfoService);
        ReflectionTestUtils.setField(contestManager, "contestValidator", contestValidator);
        ReflectionTestUtils.setField(contestManager, "contestVpManager", vpManager);

        long baseStart = 1_700_000_000_000L;
        endedAcmContest = new Contest()
                .setId(10L)
                .setUid("u-creator")
                .setAuthor("creator")
                .setTitle("USTS Weekly Contest #1")
                .setType(Constants.Contest.TYPE_ACM.getCode())
                .setAuth(Constants.Contest.AUTH_PUBLIC.getCode())
                .setStatus(Constants.Contest.STATUS_ENDED.getCode())
                .setVisible(true)
                .setIsGroup(false)
                .setOpenAccountLimit(false)
                .setAllowEndSubmit(false)
                .setAllowVp(true)
                .setStartTime(new Date(baseStart))
                .setEndTime(new Date(baseStart + 18000_000L))
                .setDuration(18000L)
                .setSealRank(true)
                .setSealRankTime(new Date(baseStart + 14400_000L))
                .setAwardType(0);

        when(contestService.getById(10L)).thenReturn(endedAcmContest);
    }

    @AfterEach
    void tearDown() {
        ThreadContext.remove();
    }

    @Test
    @SuppressWarnings("unchecked")
    void startScheduleCancelEarlyStopAndRestartLifecycleWorks() throws Exception {
        // 1. 进行中比赛或关闭 allowVp 的比赛不允许开启 VP
        endedAcmContest.setStatus(Constants.Contest.STATUS_RUNNING.getCode());
        ContestVpDTO dto = new ContestVpDTO();
        dto.setCid(10L);
        assertThrows(StatusFailException.class, () -> vpManager.startContestVp(dto));

        endedAcmContest.setStatus(Constants.Contest.STATUS_ENDED.getCode()).setAllowVp(false);
        assertThrows(StatusForbiddenException.class, () -> vpManager.startContestVp(dto));

        endedAcmContest.setAllowVp(true);

        // 2. 拒绝过早的历史时间与超过 30 天的预约时间
        dto.setStartTime(new Date(System.currentTimeMillis() - 5 * 60_000L));
        assertThrows(StatusFailException.class, () -> vpManager.startContestVp(dto));

        dto.setStartTime(new Date(System.currentTimeMillis() + 35L * 24 * 3600_000L));
        assertThrows(StatusFailException.class, () -> vpManager.startContestVp(dto));

        // 3. 预约 15 分钟后开赛 -> 状态为 -1 (SCHEDULED)，随后取消预约返回 null 并归档 status=2
        Date futureStart = new Date(System.currentTimeMillis() + 15 * 60_000L);
        dto.setStartTime(futureStart);
        when(vpService.save(any(ContestVp.class))).thenAnswer(inv -> {
            ContestVp arg = inv.getArgument(0);
            arg.setId(101L);
            return true;
        });

        ContestVpVO scheduledVo = vpManager.startContestVp(dto);
        assertEquals(Constants.Contest.STATUS_SCHEDULED.getCode(), scheduledVo.getStatus());
        assertEquals(14400L, scheduledVo.getSealOffsetSeconds());

        ContestVp savedScheduled = new ContestVp()
                .setId(101L).setCid(10L).setUid("u-alice")
                .setStartTime(futureStart)
                .setEndTime(new Date(futureStart.getTime() + 18000_000L))
                .setStatus(ContestVp.STATUS_NORMAL);
        when(vpService.getOne(any(), eq(false))).thenReturn(savedScheduled);

        ContestVpVO cancelledRes = vpManager.stopContestVp(dto);
        assertNull(cancelledRes, "取消未开赛的预约应返回 null");
        assertEquals(ContestVp.STATUS_ARCHIVED, savedScheduled.getStatus());

        // 4. 立即开启 VP -> 状态为 0 (RUNNING)；进行中禁止重复开启；提前结束状态变为 1 (ENDED)
        when(vpService.getOne(any(), eq(false))).thenReturn(null);
        dto.setStartTime(null);
        ContestVpVO runningVo = vpManager.startContestVp(dto);
        assertEquals(Constants.Contest.STATUS_RUNNING.getCode(), runningVo.getStatus());

        ContestVp activeVp = new ContestVp()
                .setId(102L).setCid(10L).setUid("u-alice")
                .setStartTime(new Date(System.currentTimeMillis() - 600_000L))
                .setEndTime(new Date(System.currentTimeMillis() + 17400_000L))
                .setStatus(ContestVp.STATUS_NORMAL);
        when(vpService.getOne(any(), eq(false))).thenReturn(activeVp);

        assertThrows(StatusFailException.class, () -> vpManager.startContestVp(dto), "进行中的 VP 不应被意外覆盖");

        ContestVpVO earlyStoppedVo = vpManager.stopContestVp(dto);
        assertEquals(Constants.Contest.STATUS_ENDED.getCode(), earlyStoppedVo.getStatus());
        assertEquals(ContestVp.STATUS_EARLY_ENDED, activeVp.getStatus());
        assertNotNull(activeVp.getActualEndTime());

        // 5. 结束后重新开启新一轮 VP 会通过 UpdateWrapper 归档旧场次
        ContestVpVO restartedVo = vpManager.startContestVp(dto);
        assertEquals(Constants.Contest.STATUS_RUNNING.getCode(), restartedVo.getStatus());
        verify(vpService, atLeast(3)).update(any(UpdateWrapper.class));
    }

    @Test
    void submissionDuringVpWritesVpIdAndRelativeTimeWhileBlockingNonVpAndScheduledVp() throws Exception {
        long nowMs = System.currentTimeMillis();
        Judge judge = new Judge().setCid(10L).setUid("u-alice").setSubmitTime(new Date(nowMs));

        // 1. 比赛已结束且 allowEndSubmit=false，未开启 VP 时禁止提交
        when(vpService.getOne(any(), eq(false))).thenReturn(null);
        assertThrows(StatusForbiddenException.class,
                () -> initManager.initContestSubmission(10L, "A", aliceProfile, judge));

        // 2. 已预约但尚未到达开赛时间时禁止提前偷交
        ContestVp scheduledVp = new ContestVp()
                .setId(201L).setCid(10L).setUid("u-alice")
                .setStartTime(new Date(nowMs + 600_000L))
                .setEndTime(new Date(nowMs + 18600_000L))
                .setStatus(ContestVp.STATUS_NORMAL);
        when(vpService.getOne(any(), eq(false))).thenReturn(scheduledVp);
        assertThrows(StatusForbiddenException.class,
                () -> initManager.initContestSubmission(10L, "A", aliceProfile, judge));

        // 3. 处于活跃 VP 期间（开赛后 425 秒）允许提交，且自动写入 vpId 与相对秒数 425
        ContestVp runningVp = new ContestVp()
                .setId(202L).setCid(10L).setUid("u-alice")
                .setStartTime(new Date(nowMs - 425_000L))
                .setEndTime(new Date(nowMs + 17575_000L))
                .setStatus(ContestVp.STATUS_NORMAL);
        when(vpService.getOne(any(), eq(false))).thenReturn(runningVp);
        when(contestProblemService.getOne(any(), eq(false)))
                .thenReturn(new ContestProblem().setId(51L).setCid(10L).setPid(1001L).setDisplayId("A"));
        when(problemService.getById(1001L))
                .thenReturn(new Problem().setId(1001L).setProblemId("P1001").setAuth(1).setIsGroup(false));
        when(judgeService.save(any(Judge.class))).thenAnswer(inv -> {
            Judge saved = inv.getArgument(0);
            saved.setSubmitId(9001L);
            return true;
        });

        initManager.initContestSubmission(10L, "A", aliceProfile, judge);

        ArgumentCaptor<ContestRecord> captor = ArgumentCaptor.forClass(ContestRecord.class);
        verify(recordService).save(captor.capture());
        ContestRecord record = captor.getValue();
        assertEquals(202L, record.getVpId());
        assertEquals(425L, record.getTime());
        assertEquals(9001L, record.getSubmitId());
    }

    @Test
    void officialRankExcludesVpAndMergedRankSeparatesFormerLiveContestantWithoutStealingFirstBloodOrAwards() {
        // 设置固定奖项名额：仅 1 名金牌
        endedAcmContest.setAwardType(2)
                .setAwardConfig("{\"config\":[{\"priority\":1,\"name\":\"金牌\",\"background\":\"#e6bf25\",\"color\":\"#fff\",\"num\":1}]}");

        // 正式赛记录：bob 在 300s 过 A；alice 曾参加正式赛在 600s 过 A
        ContestRecordVO bobOfficial = acmRecord(1L, "u-bob", "bob", "A", 300L, 1, null, endedAcmContest.getStartTime());
        ContestRecordVO aliceOfficial = acmRecord(2L, "u-alice", "alice", "A", 600L, 1, null, endedAcmContest.getStartTime());
        when(recordService.getACMContestRecord(any(), eq(10L), isNull(), any()))
                .thenReturn(Arrays.asList(bobOfficial, aliceOfficial));

        // VP 记录：alice 赛后重做 VP (vpId=301)，在 100s 过 A、200s 过 B（共 2 题，成绩高于正式赛所有人）
        ContestVp aliceVp = new ContestVp()
                .setId(301L).setCid(10L).setUid("u-alice")
                .setStartTime(new Date(endedAcmContest.getEndTime().getTime() + 86400_000L))
                .setEndTime(new Date(endedAcmContest.getEndTime().getTime() + 104400_000L))
                .setStatus(ContestVp.STATUS_NORMAL);
        ContestRecordVO aliceVpA = acmRecord(3L, "u-alice", "alice", "A", 100L, 1, 301L, aliceVp.getStartTime());
        ContestRecordVO aliceVpB = acmRecord(4L, "u-alice", "alice", "B", 200L, 1, 301L, aliceVp.getStartTime());
        when(recordService.getVpACMContestRecord(eq(10L), isNull(), eq(18000L)))
                .thenReturn(Arrays.asList(aliceVpA, aliceVpB));

        // 1. 默认正式榜单 (includeVp = false)：零 VP 数据，bob 第 1 且拿金牌 + 一血
        List<ACMContestRankVO> officialRank = rankCalcManager.calcACMRank(
                false, false, endedAcmContest, null, null, null, false, null, null, false);
        assertEquals(2, officialRank.size());
        assertEquals("bob", officialRank.get(0).getUsername());
        assertTrue(officialRank.get(0).getIsWinAward());
        assertEquals(Boolean.TRUE, officialRank.get(0).getSubmissionInfo().get("A").get("isFirstAC"));
        verify(recordService, never()).getVpACMContestRecord(anyLong(), any(), any());

        // 2. 开启合并视图 (includeVp = true)：alice [VP] 第 1，但不抢占金牌且不抢占 bob 的正式一血，且与 alice 正式赛记录并存
        List<ACMContestRankVO> mergedRank = rankCalcManager.calcACMRank(
                false, false, endedAcmContest, "u-alice", null, null, false, null, null, true);
        // 前 2 行是 u-alice 的置顶行（VP 行 + 正式行），后 3 行是完整排名
        assertEquals(5, mergedRank.size());

        List<ACMContestRankVO> body = mergedRank.subList(2, 5);
        ACMContestRankVO rank1Vp = body.get(0);
        ACMContestRankVO rank2Bob = body.get(1);
        ACMContestRankVO rank3AliceOfficial = body.get(2);

        assertEquals("alice", rank1Vp.getUsername());
        assertEquals(Boolean.TRUE, rank1Vp.getIsVp());
        assertEquals(1, rank1Vp.getRank());
        assertEquals(2, rank1Vp.getAc());
        assertEquals(Boolean.FALSE, rank1Vp.getIsWinAward(), "VP 记录不得消耗正式赛奖项名额");
        assertEquals(Boolean.FALSE, rank1Vp.getSubmissionInfo().get("A").get("isFirstAC"), "赛后合并视图中 VP 不得抢占正式赛一血");

        assertEquals("bob", rank2Bob.getUsername());
        assertEquals(Boolean.FALSE, rank2Bob.getIsVp());
        assertEquals(1, rank2Bob.getRank(), "VP 行不得挤占正式选手名次，bob 仍应保持正式第 1");
        assertEquals(Boolean.TRUE, rank2Bob.getIsWinAward(), "正式赛第一名仍应获得唯一的金牌");
        assertEquals("金牌", rank2Bob.getAwardName());
        assertEquals(Boolean.TRUE, rank2Bob.getSubmissionInfo().get("A").get("isFirstAC"));

        assertEquals("alice", rank3AliceOfficial.getUsername());
        assertEquals(Boolean.FALSE, rank3AliceOfficial.getIsVp());
        assertEquals(2, rank3AliceOfficial.getRank(), "alice 正式记录应保持正式第 2");
        assertEquals(1, rank3AliceOfficial.getAc(), "曾参赛用户的正式赛记录与 VP 记录必须独立并存");
    }

    @Test
    void activeVpTimeAxisReplayFiltersFutureOfficialRecordsAndSimulatesSealRankFreeze() {
        ContestRecordVO bobEarly = acmRecord(1L, "u-bob", "bob", "A", 1000L, 1, null, endedAcmContest.getStartTime());
        ContestRecordVO carolMid = acmRecord(2L, "u-carol", "carol", "A", 5000L, 1, null, endedAcmContest.getStartTime());
        ContestRecordVO daveFrozen = acmRecord(3L, "u-dave", "dave", "B", 15000L, 1, null, endedAcmContest.getStartTime());
        when(recordService.getACMContestRecord(any(), eq(10L), isNull(), any()))
                .thenReturn(Arrays.asList(bobEarly, carolMid, daveFrozen));

        long vpStartMs = endedAcmContest.getEndTime().getTime() + 100_000_000L;
        ContestVp runningVp = new ContestVp()
                .setId(401L).setCid(10L).setUid("u-alice")
                .setStartTime(new Date(vpStartMs))
                .setEndTime(new Date(vpStartMs + 18000_000L))
                .setStatus(ContestVp.STATUS_NORMAL);

        // 1. 回放至第 3600s（开赛 1 小时，尚未封榜）：仅可见 bob(1000s) 与 alice VP(800s)，carol(5000s) 与 dave(15000s) 尚未发生
        ContestRecordVO aliceVpEarly = acmRecord(10L, "u-alice", "alice", "A", 800L, 1, 401L, runningVp.getStartTime());
        when(recordService.getVpACMContestRecord(10L, 401L, 3600L))
                .thenReturn(Collections.singletonList(aliceVpEarly));

        List<ACMContestRankVO> rankAt1h = rankCalcManager.calcACMRank(
                false, false, endedAcmContest, null, null, null, false,
                runningVp, new Date(vpStartMs + 3600_000L), false);
        assertEquals(2, rankAt1h.size());
        assertEquals("alice", rankAt1h.get(0).getUsername());
        assertEquals(Boolean.TRUE, rankAt1h.get(0).getIsVp());
        assertEquals(Boolean.TRUE, rankAt1h.get(0).getSubmissionInfo().get("A").get("isFirstAC"), "沉浸回放中 800s 快于 1000s 应获得模拟一血");
        assertEquals("bob", rankAt1h.get(1).getUsername());

        // 2. 回放至第 16000s（最后 1 小时封榜区间 >= 14400s）：dave(15000s) 与 alice VP 的 B 题(15500s) 均应显示为封榜尝试 tryNum=1
        ContestRecordVO aliceVpFrozenB = acmRecord(11L, "u-alice", "alice", "B", 15500L, 1, 401L, runningVp.getStartTime());
        when(recordService.getVpACMContestRecord(10L, 401L, 16000L))
                .thenReturn(Arrays.asList(aliceVpEarly, aliceVpFrozenB));

        List<ACMContestRankVO> rankAtFrozen = rankCalcManager.calcACMRank(
                false, false, endedAcmContest, null, null, null, false,
                runningVp, new Date(vpStartMs + 16000_000L), false);
        assertEquals(4, rankAtFrozen.size());

        ACMContestRankVO aliceFrozenRow = rankAtFrozen.stream().filter(r -> Boolean.TRUE.equals(r.getIsVp())).findFirst().orElseThrow(AssertionError::new);
        assertEquals(1, aliceFrozenRow.getAc(), "封榜后的 B 题 AC 在解封前不得计入榜单 AC 数");
        assertEquals(1, aliceFrozenRow.getSubmissionInfo().get("B").get("tryNum"));

        ACMContestRankVO daveFrozenRow = rankAtFrozen.stream().filter(r -> "dave".equals(r.getUsername())).findFirst().orElseThrow(AssertionError::new);
        assertEquals(0, daveFrozenRow.getAc());
        assertEquals(1, daveFrozenRow.getSubmissionInfo().get("B").get("tryNum"));

        // 3. OI 赛制在封榜回放时刻 (16000s >= 14400s) 应严格查询 [0, 14399] 秒的成绩
        Contest oiContest = new Contest()
                .setId(20L).setUid("u-creator").setType(Constants.Contest.TYPE_OI.getCode())
                .setStatus(Constants.Contest.STATUS_ENDED.getCode()).setAllowVp(true)
                .setStartTime(endedAcmContest.getStartTime()).setEndTime(endedAcmContest.getEndTime())
                .setDuration(18000L).setSealRank(true).setSealRankTime(endedAcmContest.getSealRankTime())
                .setOiRankScoreType("Highest").setOiRankScoreTime(true).setAwardType(0);
        when(recordService.getOIContestRecordUpToTime(eq(oiContest), isNull(), eq(14399L))).thenReturn(Collections.emptyList());
        when(recordService.getVpOIContestRecord(eq(oiContest), eq(401L), eq(14399L))).thenReturn(Collections.emptyList());

        rankCalcManager.calcOIRank(false, false, oiContest, null, null, null, false,
                runningVp, new Date(vpStartMs + 16000_000L), false);
        verify(recordService).getOIContestRecordUpToTime(oiContest, null, 14399L);
        verify(recordService).getVpOIContestRecord(oiContest, 401L, 14399L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void oiFreezeVerdictMaskingAcmCaseBlockingAndProblemMetadataHidingWorkDuringRunningVp() throws Exception {
        // 构造当前处于封榜时段 (开赛 15000s >= 14400s) 的 OI 比赛活跃 VP
        long nowMs = System.currentTimeMillis();
        long vpStartMs = nowMs - 15000_000L;
        endedAcmContest.setType(Constants.Contest.TYPE_OI.getCode());

        ContestVp runningOiVp = new ContestVp()
                .setId(501L).setCid(10L).setUid("u-alice")
                .setStartTime(new Date(vpStartMs))
                .setEndTime(new Date(vpStartMs + 18000_000L))
                .setStatus(ContestVp.STATUS_NORMAL);
        when(vpService.getOne(any(), eq(false))).thenReturn(runningOiVp);

        Problem p1001 = new Problem()
                .setId(1001L).setProblemId("P1001").setTitle("DP").setAuth(1)
                .setOpenCaseResult(true).setCodeShare(false)
                .setSource("ICPC Regional").setAuthor("setter").setDifficulty(2);
        when(problemService.getById(1001L)).thenReturn(p1001);

        // 1. 封榜前 (开赛 1000s) 的 OI 提交可正常查看得分；封榜后 (开赛 14800s) 的 OI 提交应屏蔽为 SUBMITTED_UNKNOWN_RESULT (-5)
        Judge preFreezeJudge = new Judge()
                .setSubmitId(1L).setCid(10L).setPid(1001L).setUid("u-alice")
                .setStatus(Constants.Judge.STATUS_ACCEPTED.getStatus()).setScore(100)
                .setSubmitTime(new Date(vpStartMs + 1000_000L));
        Judge postFreezeJudge = new Judge()
                .setSubmitId(2L).setCid(10L).setPid(1001L).setUid("u-alice")
                .setStatus(Constants.Judge.STATUS_PARTIAL_ACCEPTED.getStatus()).setScore(60)
                .setSubmitTime(new Date(vpStartMs + 14800_000L));
        when(judgeService.getById(1L)).thenReturn(preFreezeJudge);
        when(judgeService.getById(2L)).thenReturn(postFreezeJudge);

        SubmissionInfoVO preInfo = judgeManager.getSubmission(1L);
        assertEquals(100, preInfo.getSubmission().getScore());

        SubmissionInfoVO postInfo = judgeManager.getSubmission(2L);
        assertEquals(Constants.Judge.STATUS_SUBMITTED_UNKNOWN_RESULT.getStatus(), postInfo.getSubmission().getStatus());
        assertNull(postInfo.getSubmission().getScore());
        assertNull(judgeManager.getALLCaseResult(2L), "OI 模拟封榜后的提交不得泄露测试点详情");

        // 2. 题目列表用户做题状态：自动过滤本次 VP 之前的旧提交，并将封榜后提交屏蔽为 -5
        Judge oldHistoricalAc = new Judge()
                .setPid(1002L).setCid(10L).setUid("u-alice")
                .setStatus(Constants.Judge.STATUS_ACCEPTED.getStatus()).setScore(100)
                .setSubmitTime(new Date(endedAcmContest.getStartTime().getTime() + 500_000L));
        when(judgeService.list(any())).thenReturn(Arrays.asList(postFreezeJudge, oldHistoricalAc));

        PidListDTO pidDto = new PidListDTO()
                .setCid(10L).setIsContestProblemList(true).setPidList(Arrays.asList(1001L, 1002L));
        HashMap<Long, Object> statusMap = problemManager.getUserProblemStatus(pidDto);
        Map<String, Object> s1001 = (Map<String, Object>) statusMap.get(1001L);
        Map<String, Object> s1002 = (Map<String, Object>) statusMap.get(1002L);
        assertEquals(Constants.Judge.STATUS_SUBMITTED_UNKNOWN_RESULT.getStatus(), s1001.get("status"));
        assertNull(s1001.get("score"));
        assertEquals(Constants.Judge.STATUS_NOT_SUBMITTED.getStatus(), s1002.get("status"), "本次 VP 前的历史 AC 不得泄露到当前 VP 状态中");

        // 3. ACM 赛制进行中 VP 强制屏蔽测试点详情，且题目详情隐藏题源、作者、难度与标签
        endedAcmContest.setType(Constants.Contest.TYPE_ACM.getCode());
        assertNull(judgeManager.getALLCaseResult(1L), "ACM 虚拟参赛进行中应禁止查看测试点详情");

        when(contestProblemService.getOne(any()))
                .thenReturn(new ContestProblem().setId(51L).setCid(10L).setPid(1001L).setDisplayId("A").setDisplayTitle("Problem A"));
        when(judgeService.getContestProblemCount(any(), any(), any(), any(), any(), any()))
                .thenReturn(new ProblemCountVO());

        ProblemInfoVO problemDetails = contestManager.getContestProblemDetails(10L, "A", false);
        assertNull(problemDetails.getProblem().getSource());
        assertNull(problemDetails.getProblem().getAuthor());
        assertNull(problemDetails.getProblem().getDifficulty());
        assertTrue(problemDetails.getTags().isEmpty());
    }

    @Test
    @SuppressWarnings("unchecked")
    void oiVpSealPassesVpSealStartTimeAndBlocksFutureOrScheduledAntiSpoilerLeaks() throws Exception {
        long nowMs = System.currentTimeMillis();
        long vpStartMs = nowMs - 15000_000L;
        endedAcmContest.setType(Constants.Contest.TYPE_OI.getCode());

        ContestVp runningOiVp = new ContestVp()
                .setId(601L).setCid(10L).setUid("u-alice")
                .setStartTime(new Date(vpStartMs))
                .setEndTime(new Date(vpStartMs + 18000_000L))
                .setStatus(ContestVp.STATUS_NORMAL);
        when(vpService.getOne(any(), eq(false))).thenReturn(runningOiVp);

        // 1. OI 模拟封榜期间按状态筛选提交列表时，必须将 vpSealStartTime 透传至 SQL 层，防止通过状态筛选反推结果
        when(judgeService.getContestJudgeList(any(), any(), any(), eq(10L), eq(0), any(), any(),
                eq(false), any(), any(), any(), eq("u-alice"), eq(false),
                eq(runningOiVp.getStartTime()), eq(runningOiVp.getEndTime()), any(Date.class)))
                .thenReturn(new Page<JudgeVO>());

        contestManager.getContestSubmissionList(30, 1, true, null, 0, null, 10L, false, false, false);
        ArgumentCaptor<Date> sealStartCaptor = ArgumentCaptor.forClass(Date.class);
        verify(judgeService).getContestJudgeList(eq(30), eq(1), isNull(), eq(10L), eq(0), isNull(), eq("u-alice"),
                eq(false), eq("OI"), any(), any(), eq("u-alice"), eq(false),
                eq(runningOiVp.getStartTime()), eq(runningOiVp.getEndTime()), sealStartCaptor.capture());
        assertEquals(new Date(vpStartMs + 14400_000L), sealStartCaptor.getValue());

        // 2. 进行中 VP 查看他人提交详情：仅允许 [startTime, officialCutoff) 范围内，拒绝未来时刻与赛后提交
        Judge bobVisible = new Judge()
                .setSubmitId(101L).setCid(10L).setPid(1001L).setUid("u-bob")
                .setStatus(0).setCode("secret").setTime(50).setMemory(1024).setLength(120)
                .setSubmitTime(new Date(endedAcmContest.getStartTime().getTime() + 1000_000L));
        Judge bobFutureFrozen = new Judge()
                .setSubmitId(102L).setCid(10L).setPid(1001L).setUid("u-bob")
                .setStatus(0).setSubmitTime(new Date(endedAcmContest.getStartTime().getTime() + 15000_000L));
        Judge bobPostContest = new Judge()
                .setSubmitId(103L).setCid(10L).setPid(1001L).setUid("u-bob")
                .setStatus(0).setSubmitTime(new Date(endedAcmContest.getEndTime().getTime() + 60_000L));
        when(judgeService.getById(101L)).thenReturn(bobVisible);
        when(judgeService.getById(102L)).thenReturn(bobFutureFrozen);
        when(judgeService.getById(103L)).thenReturn(bobPostContest);

        when(problemService.getById(1001L))
                .thenReturn(new Problem().setId(1001L).setOpenCaseResult(true).setCodeShare(false));

        SubmissionInfoVO visibleInfo = judgeManager.getSubmission(101L);
        assertNull(visibleInfo.getSubmission().getCode());
        assertNull(visibleInfo.getSubmission().getTime());
        assertThrows(StatusAccessDeniedException.class, () -> judgeManager.getSubmission(102L),
                "虚拟参赛进行中不得通过 submitId 偷看未到达时刻的他人提交");
        assertThrows(StatusAccessDeniedException.class, () -> judgeManager.getSubmission(103L),
                "虚拟参赛进行中不得通过 submitId 偷看赛后提交");

        // 3. 预约待开赛 (scheduledVp) 拦截 getSubmission / checkContestJudgeResult / getALLCaseResult / getUserProblemStatus
        ContestVp scheduledVp = new ContestVp()
                .setId(602L).setCid(10L).setUid("u-alice")
                .setStartTime(new Date(nowMs + 600_000L))
                .setEndTime(new Date(nowMs + 18600_000L))
                .setStatus(ContestVp.STATUS_NORMAL);
        when(vpService.getOne(any(), eq(false))).thenReturn(scheduledVp);

        assertThrows(StatusAccessDeniedException.class, () -> judgeManager.getSubmission(101L));
        assertThrows(StatusForbiddenException.class, () -> judgeManager.getALLCaseResult(101L));

        SubmitIdListDTO checkDto = new SubmitIdListDTO();
        checkDto.setCid(10L);
        checkDto.setSubmitIds(Collections.singletonList(101L));
        assertTrue(judgeManager.checkContestJudgeResult(checkDto).isEmpty());

        Judge historicalAc = new Judge()
                .setPid(1001L).setCid(10L).setUid("u-alice")
                .setStatus(Constants.Judge.STATUS_ACCEPTED.getStatus()).setScore(100)
                .setSubmitTime(new Date(endedAcmContest.getStartTime().getTime() + 500_000L));
        when(judgeService.list(any())).thenReturn(Collections.singletonList(historicalAc));
        PidListDTO pidDto = new PidListDTO()
                .setCid(10L).setIsContestProblemList(true).setPidList(Collections.singletonList(1001L));
        HashMap<Long, Object> scheduledStatus = problemManager.getUserProblemStatus(pidDto);
        Map<String, Object> s1001 = (Map<String, Object>) scheduledStatus.get(1001L);
        assertEquals(Constants.Judge.STATUS_NOT_SUBMITTED.getStatus(), s1001.get("status"),
                "预约待开赛期间不得泄露历史做题状态");
    }

    @Test
    @SuppressWarnings("unchecked")
    void startContestVpEnforcesRedisMutexLockAndOiMergedRankPreservesOfficialRanks() throws Exception {
        // 1. 并发互斥锁验证：incr > 1 时直接拒绝，incr == 1 时正常创建并在结束后释放锁
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        RedisUtils redisUtils = new RedisUtils();
        redisUtils.setRedisTemplate(redisTemplate);
        ReflectionTestUtils.setField(vpManager, "redisUtils", redisUtils);

        ContestVpDTO dto = new ContestVpDTO();
        dto.setCid(10L);
        String expectedLockKey = "contest_vp_lock:10:u-alice";

        when(valueOps.increment(expectedLockKey, 1L)).thenReturn(2L);
        when(redisTemplate.getExpire(expectedLockKey, TimeUnit.SECONDS)).thenReturn(-1L);
        assertThrows(StatusFailException.class, () -> vpManager.startContestVp(dto));
        verify(vpService, never()).save(any());
        verify(redisTemplate).expire(expectedLockKey, 10L, TimeUnit.SECONDS);

        when(valueOps.increment(expectedLockKey, 1L)).thenReturn(1L);
        when(vpService.getOne(any(), eq(false))).thenReturn(null);
        when(vpService.save(any(ContestVp.class))).thenAnswer(inv -> {
            ContestVp arg = inv.getArgument(0);
            arg.setId(701L);
            return true;
        });
        ContestVpVO created = vpManager.startContestVp(dto);
        assertEquals(Constants.Contest.STATUS_RUNNING.getCode(), created.getStatus());
        verify(redisTemplate).delete(expectedLockKey);

        // 2. OI 赛制合并榜中 VP 分数高于正式第 1 时，正式选手仍保持原名次（不被顺延）
        Contest oiContest = new Contest()
                .setId(20L).setUid("u-creator").setType(Constants.Contest.TYPE_OI.getCode())
                .setStatus(Constants.Contest.STATUS_ENDED.getCode()).setAllowVp(true)
                .setStartTime(endedAcmContest.getStartTime()).setEndTime(endedAcmContest.getEndTime())
                .setDuration(18000L).setSealRank(false).setOiRankScoreType("Highest")
                .setOiRankScoreTime(true).setAwardType(0);

        ContestRecordVO bobOi = acmRecord(21L, "u-bob", "bob", "A", 300L, 1, null, oiContest.getStartTime());
        bobOi.setScore(100);
        bobOi.setUseTime(10);
        bobOi.setFirstScoreTime(300L);
        ContestRecordVO carolOi = acmRecord(22L, "u-carol", "carol", "A", 600L, 1, null, oiContest.getStartTime());
        carolOi.setScore(80);
        carolOi.setUseTime(20);
        carolOi.setFirstScoreTime(600L);
        ContestRecordVO aliceVpOi = acmRecord(23L, "u-alice", "alice", "A", 200L, 1, 701L,
                new Date(oiContest.getEndTime().getTime() + 3600_000L));
        aliceVpOi.setScore(150);
        aliceVpOi.setUseTime(5);
        aliceVpOi.setFirstScoreTime(200L);

        when(recordService.getOIContestRecord(eq(oiContest), isNull(), eq(false), eq(false)))
                .thenReturn(Arrays.asList(bobOi, carolOi));
        when(recordService.getVpOIContestRecord(eq(oiContest), isNull(), eq(18000L)))
                .thenReturn(Collections.singletonList(aliceVpOi));

        List<OIContestRankVO> oiMerged = rankCalcManager.calcOIRank(
                false, false, oiContest, null, null, null, false, null, null, true);
        assertEquals(3, oiMerged.size());
        assertEquals(Boolean.TRUE, oiMerged.get(0).getIsVp());
        assertEquals(1, oiMerged.get(0).getRank());
        assertEquals("bob", oiMerged.get(1).getUsername());
        assertEquals(1, oiMerged.get(1).getRank(), "OI 合并榜中 VP 不得挤占正式第 1 名次");
        assertEquals("carol", oiMerged.get(2).getUsername());
        assertEquals(2, oiMerged.get(2).getRank(), "OI 合并榜中 VP 不得挤占正式第 2 名次");
    }

    private ContestRecordVO acmRecord(Long id, String uid, String username, String displayId,
                                      long relSeconds, int status, Long vpId, Date baseStart) {
        ContestRecordVO vo = new ContestRecordVO();
        vo.setId(id);
        vo.setCid(10L);
        vo.setUid(uid);
        vo.setUsername(username);
        vo.setDisplayId(displayId);
        vo.setTime(relSeconds);
        vo.setStatus(status);
        vo.setVpId(vpId);
        vo.setSubmitTime(new Date(baseStart.getTime() + relSeconds * 1000L));
        return vo;
    }
}
