package top.hcode.hoj.manager.oj;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.dao.guide.LearningNodeEntityService;
import top.hcode.hoj.dao.guide.LearningStageEntityService;
import top.hcode.hoj.dao.judge.JudgeEntityService;
import top.hcode.hoj.dao.problem.ProblemEntityService;
import top.hcode.hoj.dao.problem.ProblemTagEntityService;
import top.hcode.hoj.dao.training.TrainingEntityService;
import top.hcode.hoj.dao.training.TrainingProblemEntityService;
import top.hcode.hoj.dao.user.UserAcproblemEntityService;
import top.hcode.hoj.manager.admin.training.AdminLearningGuideManager;
import top.hcode.hoj.pojo.entity.guide.LearningNode;
import top.hcode.hoj.pojo.entity.guide.LearningStage;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.entity.problem.ProblemTag;
import top.hcode.hoj.pojo.entity.training.Training;
import top.hcode.hoj.pojo.entity.training.TrainingProblem;
import top.hcode.hoj.pojo.entity.user.UserAcproblem;
import top.hcode.hoj.pojo.vo.LearningGuideVO;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LearningGuideManagerTest {

    private LearningGuideManager manager;
    private AdminLearningGuideManager adminManager;

    private LearningStageEntityService stageService;
    private LearningNodeEntityService nodeService;
    private TrainingEntityService trainingService;
    private TrainingProblemEntityService trainingProblemService;
    private ProblemEntityService problemService;
    private ProblemTagEntityService problemTagService;
    private UserAcproblemEntityService acService;
    private JudgeEntityService judgeService;

    private LearningStage stage1;
    private LearningStage stage2;
    private LearningNode node1;
    private LearningNode node2;
    private Problem p1001;
    private Problem p1002;
    private Problem p2001;
    private Problem p2002;

    @BeforeEach
    void setUp() {
        manager = new LearningGuideManager();
        adminManager = new AdminLearningGuideManager();

        stageService = mock(LearningStageEntityService.class);
        nodeService = mock(LearningNodeEntityService.class);
        trainingService = mock(TrainingEntityService.class);
        trainingProblemService = mock(TrainingProblemEntityService.class);
        problemService = mock(ProblemEntityService.class);
        problemTagService = mock(ProblemTagEntityService.class);
        acService = mock(UserAcproblemEntityService.class);
        judgeService = mock(JudgeEntityService.class);

        ReflectionTestUtils.setField(manager, "learningStageEntityService", stageService);
        ReflectionTestUtils.setField(manager, "learningNodeEntityService", nodeService);
        ReflectionTestUtils.setField(manager, "trainingEntityService", trainingService);
        ReflectionTestUtils.setField(manager, "trainingProblemEntityService", trainingProblemService);
        ReflectionTestUtils.setField(manager, "problemEntityService", problemService);
        ReflectionTestUtils.setField(manager, "problemTagEntityService", problemTagService);
        ReflectionTestUtils.setField(manager, "userAcproblemEntityService", acService);
        ReflectionTestUtils.setField(manager, "judgeEntityService", judgeService);

        ReflectionTestUtils.setField(adminManager, "learningStageEntityService", stageService);
        ReflectionTestUtils.setField(adminManager, "learningNodeEntityService", nodeService);
        ReflectionTestUtils.setField(adminManager, "trainingEntityService", trainingService);

        stage1 = new LearningStage().setId(1L).setCode("Stage 1").setTitle("语法入门").setTargetLevel("starter").setSortOrder(1).setStatus(true);
        stage2 = new LearningStage().setId(2L).setCode("Stage 2").setTitle("基础算法").setTargetLevel("algo").setSortOrder(2).setStatus(true);

        node1 = new LearningNode().setId(11L).setStageId(1L).setTitle("基础 I/O").setTrainingId(101L)
                .setTagIds("10").setPassThreshold(75).setTagMasteryTarget(3).setSortOrder(1).setStatus(true);
        node2 = new LearningNode().setId(12L).setStageId(2L).setTitle("二分查找").setProblemIds("2001,2002")
                .setTagIds("20").setPassThreshold(75).setTagMasteryTarget(3).setSortOrder(1).setStatus(true);

        p1001 = new Problem().setId(1001L).setProblemId("1001").setTitle("A+B").setDifficulty(0).setAuth(1).setIsGroup(false);
        p1002 = new Problem().setId(1002L).setProblemId("1002").setTitle("EOF A+B").setDifficulty(0).setAuth(1).setIsGroup(false);
        p2001 = new Problem().setId(2001L).setProblemId("2001").setTitle("有序数组查找").setDifficulty(1).setAuth(1).setIsGroup(false);
        p2002 = new Problem().setId(2002L).setProblemId("2002").setTitle("砍树").setDifficulty(2).setAuth(1).setIsGroup(false);

        when(stageService.list(any())).thenReturn(Arrays.asList(stage1, stage2));
        when(nodeService.list(any())).thenReturn(Arrays.asList(node1, node2));
        when(trainingService.list(any())).thenReturn(Collections.singletonList(
                new Training().setId(101L).setStatus(true).setAuth("Public").setIsGroup(false)));
        when(trainingProblemService.list(any())).thenReturn(Arrays.asList(
                new TrainingProblem().setTid(101L).setPid(1001L).setRank(1),
                new TrainingProblem().setTid(101L).setPid(1002L).setRank(2)));
        when(problemService.list(any()))
                .thenReturn(Arrays.asList(p1001, p1002))
                .thenReturn(Arrays.asList(p2001, p2002));
    }

    @Test
    void guestGetsStagesWithZeroProgressAndOnboardingShown() {
        LearningGuideVO vo = manager.getLearningGuide(null, null);
        assertFalse(vo.getAuthenticated());
        assertEquals(0, vo.getTotalAcCount());
        assertEquals(1L, vo.getRecommendedStageId());
        assertTrue(vo.getOnboarding().getShowOnboarding());
        assertFalse(vo.getOnboarding().getAccountDone());
        assertEquals("1001", vo.getOnboarding().getWarmupProblemId());
        assertEquals("1001", vo.getNextAction().getProblemId());
        assertEquals(2, vo.getStages().size());
        assertEquals(4, vo.getPathTotalCount());
    }

    @Test
    void clearsStage1AndPrioritizesAttemptedProblemInStage2() {
        when(acService.list(any())).thenReturn(Arrays.asList(
                new UserAcproblem().setUid("u1").setPid(1001L),
                new UserAcproblem().setUid("u1").setPid(1002L)
        ));
        when(judgeService.list(any()))
                .thenReturn(Collections.singletonList(new Judge().setPid(2002L).setStatus(-1)))
                .thenReturn(Collections.emptyList());
        when(problemTagService.list(any())).thenReturn(Collections.emptyList());

        LearningGuideVO vo = manager.getLearningGuide("u1", "alice");
        assertTrue(vo.getAuthenticated());
        assertEquals(2, vo.getTotalAcCount());
        assertTrue(vo.getStages().get(0).getAllDone());
        assertEquals(2L, vo.getRecommendedStageId());
        assertFalse(vo.getOnboarding().getShowOnboarding());
        assertEquals("2002", vo.getNextAction().getProblemId());
        assertEquals("continue_attempted", vo.getNextAction().getReason());
        assertEquals("doing", vo.getStages().get(1).getNodes().get(0).getUserStatus());
    }

    @Test
    void crossSiteTagMasteryAndWeakTagDetectionWorkTogether() {
        when(acService.list(any())).thenReturn(Arrays.asList(
                new UserAcproblem().setUid("u2").setPid(9001L),
                new UserAcproblem().setUid("u2").setPid(9002L),
                new UserAcproblem().setUid("u2").setPid(9003L)
        ));
        when(judgeService.list(any()))
                .thenReturn(Collections.emptyList())
                .thenReturn(Arrays.asList(
                        new Judge().setPid(8001L).setStatus(-1),
                        new Judge().setPid(8001L).setStatus(1)
                ));
        when(problemTagService.list(any()))
                .thenReturn(Arrays.asList(
                        new ProblemTag().setPid(9001L).setTid(10L),
                        new ProblemTag().setPid(9002L).setTid(10L),
                        new ProblemTag().setPid(9003L).setTid(10L)
                ))
                .thenReturn(Collections.singletonList(
                        new ProblemTag().setPid(8001L).setTid(20L)
                ));

        LearningGuideVO vo = manager.getLearningGuide("u2", "bob");
        LearningGuideVO.NodeVO n1 = vo.getStages().get(0).getNodes().get(0);
        LearningGuideVO.NodeVO n2 = vo.getStages().get(1).getNodes().get(0);

        assertEquals("done", n1.getUserStatus());
        assertTrue(n1.getMasteredByTags());
        assertEquals(3, n1.getTagAcCount());
        assertTrue(n2.getWeakHint());
        assertEquals(2L, vo.getRecommendedStageId());
    }

    @Test
    void adminValidationRejectsInvalidInputsAndDeletesStageWithNodes() throws StatusFailException {
        assertThrows(StatusFailException.class, () -> adminManager.addStage(new LearningStage().setCode("")));

        when(stageService.getById(99L)).thenReturn(null);
        assertThrows(StatusFailException.class, () -> adminManager.addNode(new LearningNode().setStageId(99L).setTitle("X")));

        when(stageService.getById(1L)).thenReturn(stage1);
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X").setPassThreshold(120)));

        when(stageService.removeById(1L)).thenReturn(true);
        adminManager.deleteStage(1L);
        verify(nodeService, times(1)).remove(any());
        verify(stageService, times(1)).removeById(1L);
    }
}
