package top.hcode.hoj.manager.oj;

import org.apache.shiro.subject.Subject;
import org.apache.shiro.util.ThreadContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import top.hcode.hoj.crawler.problem.CFProblemStrategy;
import top.hcode.hoj.dao.contest.ContestEntityService;
import top.hcode.hoj.dao.contest.ContestRecordEntityService;
import top.hcode.hoj.dao.problem.ProblemEntityService;
import top.hcode.hoj.dao.problem.TagClassificationEntityService;
import top.hcode.hoj.dao.problem.TagEntityService;
import top.hcode.hoj.dao.user.SessionEntityService;
import top.hcode.hoj.dao.user.UserAcproblemEntityService;
import top.hcode.hoj.dao.user.UserRecordEntityService;
import top.hcode.hoj.mapper.JudgeMapper;
import top.hcode.hoj.mapper.ProblemTagMapper;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.entity.problem.ProblemTag;
import top.hcode.hoj.pojo.entity.problem.Tag;
import top.hcode.hoj.pojo.entity.problem.TagClassification;
import top.hcode.hoj.pojo.entity.user.UserAcproblem;
import top.hcode.hoj.pojo.vo.ModelAxisData;
import top.hcode.hoj.pojo.vo.UserHomeVO;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DifficultySystemTest {

    private AccountManager accountManager;
    private CFProblemStrategy cfProblemStrategy;

    @BeforeEach
    void setUp() {
        accountManager = new AccountManager();
        cfProblemStrategy = new CFProblemStrategy();
    }

    @AfterEach
    void tearDown() {
        ThreadContext.unbindSubject();
    }

    @Test
    void mapsSevenDifficultyTiersToThreeModelBuckets() {
        assertNull(ReflectionTestUtils.invokeMethod(accountManager, "getDifficultyBucket", new Object[]{null}));
        // 初级: 灰(0), 绿(1)
        assertEquals(Integer.valueOf(0), ReflectionTestUtils.<Integer>invokeMethod(accountManager, "getDifficultyBucket", 0));
        assertEquals(Integer.valueOf(0), ReflectionTestUtils.<Integer>invokeMethod(accountManager, "getDifficultyBucket", 1));
        // 中级: 青(2), 蓝(3)
        assertEquals(Integer.valueOf(1), ReflectionTestUtils.<Integer>invokeMethod(accountManager, "getDifficultyBucket", 2));
        assertEquals(Integer.valueOf(1), ReflectionTestUtils.<Integer>invokeMethod(accountManager, "getDifficultyBucket", 3));
        // 高级: 紫(4), 黄(5), 红(6)
        assertEquals(Integer.valueOf(2), ReflectionTestUtils.<Integer>invokeMethod(accountManager, "getDifficultyBucket", 4));
        assertEquals(Integer.valueOf(2), ReflectionTestUtils.<Integer>invokeMethod(accountManager, "getDifficultyBucket", 5));
        assertEquals(Integer.valueOf(2), ReflectionTestUtils.<Integer>invokeMethod(accountManager, "getDifficultyBucket", 6));
    }

    @Test
    void mapsCfRatingBoundariesToSevenDifficultyTiers() {
        int[][] cases = {
                {800, 0}, {1100, 0}, {1199, 0},
                {1200, 1}, {1300, 1}, {1399, 1},
                {1400, 2}, {1500, 2}, {1599, 2},
                {1600, 3}, {1800, 3}, {1899, 3},
                {1900, 4}, {2000, 4}, {2099, 4},
                {2100, 5}, {2300, 5}, {2399, 5},
                {2400, 6}, {2800, 6}, {3500, 6}
        };
        for (int[] c : cases) {
            Integer actual = ReflectionTestUtils.invokeMethod(cfProblemStrategy, "mapCfRatingToDifficulty", c[0]);
            assertEquals(c[1], actual, "CF rating " + c[0] + " should map to tier " + c[1]);
        }
    }

    @Test
    void userHomeInfoAggregatesAllSevenTiersWithoutNpeAndOrdersStats() throws Exception {
        Subject subject = mock(Subject.class);
        when(subject.getPrincipal()).thenReturn(null);
        ThreadContext.bind(subject);

        UserRecordEntityService userRecordService = mock(UserRecordEntityService.class);
        UserAcproblemEntityService userAcproblemService = mock(UserAcproblemEntityService.class);
        ContestRecordEntityService contestRecordService = mock(ContestRecordEntityService.class);
        ProblemEntityService problemService = mock(ProblemEntityService.class);
        SessionEntityService sessionService = mock(SessionEntityService.class);
        JudgeMapper judgeMapper = mock(JudgeMapper.class);
        TagClassificationEntityService tagClassificationService = mock(TagClassificationEntityService.class);
        TagEntityService tagService = mock(TagEntityService.class);
        ProblemTagMapper problemTagMapper = mock(ProblemTagMapper.class);
        ContestEntityService contestService = mock(ContestEntityService.class);

        ReflectionTestUtils.setField(accountManager, "userRecordEntityService", userRecordService);
        ReflectionTestUtils.setField(accountManager, "userAcproblemEntityService", userAcproblemService);
        ReflectionTestUtils.setField(accountManager, "contestRecordEntityService", contestRecordService);
        ReflectionTestUtils.setField(accountManager, "problemEntityService", problemService);
        ReflectionTestUtils.setField(accountManager, "sessionEntityService", sessionService);
        ReflectionTestUtils.setField(accountManager, "judgeMapper", judgeMapper);
        ReflectionTestUtils.setField(accountManager, "tagClassificationEntityService", tagClassificationService);
        ReflectionTestUtils.setField(accountManager, "tagEntityService", tagService);
        ReflectionTestUtils.setField(accountManager, "problemTagMapper", problemTagMapper);
        ReflectionTestUtils.setField(accountManager, "contestEntityService", contestService);

        UserHomeVO baseHome = new UserHomeVO();
        baseHome.setUid("u1");
        baseHome.setUsername("tester");
        when(userRecordService.getUserHomeInfo("u1", null)).thenReturn(baseHome);

        // 7 problems covering difficulties 0..6, plus 1 problem with null difficulty
        List<Problem> allProblems = new ArrayList<>();
        for (int d = 0; d <= 6; d++) {
            allProblems.add(new Problem().setId((long) (d + 1)).setProblemId("P100" + d).setTitle("T" + d).setDifficulty(d));
        }
        allProblems.add(new Problem().setId(100L).setProblemId("P9999").setTitle("NullDiff").setDifficulty(null));

        // User solved difficulties: 6, 0, 5, 2, 3 (intentionally out of order to verify TreeMap sorting)
        List<Long> solvedPids = Arrays.asList(7L, 1L, 6L, 3L, 4L);
        List<UserAcproblem> acList = new ArrayList<>();
        List<Problem> acProblems = new ArrayList<>();
        long sid = 1L;
        for (Long pid : solvedPids) {
            acList.add(new UserAcproblem().setPid(pid).setSubmitId(sid++));
            acProblems.add(allProblems.get((int) (pid - 1)));
        }

        when(userAcproblemService.list(any())).thenReturn(acList);
        when(contestRecordService.list(any())).thenReturn(Collections.emptyList());
        // 1st call: acProblems, 2nd call: allProblems (id+difficulty), 3rd call: allProblems (orderByAsc)
        when(problemService.list(any())).thenReturn(acProblems, allProblems, allProblems);
        when(sessionService.getOne(any(), anyBoolean())).thenReturn(null);
        when(judgeMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(contestService.list(any())).thenReturn(Collections.emptyList());

        TagClassification mainClass = new TagClassification().setId(10L).setRank(0).setOj("ME");
        when(tagClassificationService.list(any())).thenReturn(Collections.singletonList(mainClass));

        Tag dpTag = new Tag().setId(20L).setName("DP").setTcid(10L).setOj("ME");
        when(tagService.list(any())).thenReturn(Collections.singletonList(dpTag));

        List<ProblemTag> problemTags = new ArrayList<>();
        for (Problem p : allProblems) {
            problemTags.add(new ProblemTag().setPid(p.getId()).setTid(20L));
        }
        when(problemTagMapper.selectList(any())).thenReturn(problemTags);

        UserHomeVO result = accountManager.getUserHomeInfo("u1", null);

        // 1. Difficulty pie statistics should be sorted ascending by tier key: [0, 2, 3, 5, 6]
        Map<Integer, Long> diffStats = result.getTagDifficultyStatistic().getDifficultyStatistics();
        assertEquals(Arrays.asList(0, 2, 3, 5, 6), new ArrayList<>(diffStats.keySet()));
        diffStats.values().forEach(v -> assertEquals(1L, v));

        // 2. Tag mastery model buckets:
        //    bucket 0 (灰0, 绿1): solved 1 / total 2 = 0.5
        //    bucket 1 (青2, 蓝3): solved 2 / total 2 = 1.0
        //    bucket 2 (紫4, 黄5, 红6): solved 2 / total 3 = 2/3
        //    col 4 (解题量): solved 5 / total 7 = 5/7
        Map<Integer, Double> colRates = new HashMap<>();
        for (ModelAxisData point : result.getModelData().getData()) {
            assertEquals(0, point.getY());
            colRates.put(point.getX(), point.getRate());
        }
        assertEquals(0.5, colRates.get(0), 1e-6);
        assertEquals(1.0, colRates.get(1), 1e-6);
        assertEquals(2.0 / 3.0, colRates.get(2), 1e-6);
        assertEquals(5.0 / 7.0, colRates.get(4), 1e-6);
    }
}
