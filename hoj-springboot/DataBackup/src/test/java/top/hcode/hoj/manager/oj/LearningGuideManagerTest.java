package top.hcode.hoj.manager.oj;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.test.util.ReflectionTestUtils;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.dao.guide.LearningNodeEntityService;
import top.hcode.hoj.dao.guide.LearningStageEntityService;
import top.hcode.hoj.dao.judge.JudgeEntityService;
import top.hcode.hoj.dao.problem.ProblemEntityService;
import top.hcode.hoj.dao.problem.ProblemTagEntityService;
import top.hcode.hoj.dao.problem.TagEntityService;
import top.hcode.hoj.dao.training.TrainingEntityService;
import top.hcode.hoj.dao.training.TrainingProblemEntityService;
import top.hcode.hoj.dao.user.UserAcproblemEntityService;
import top.hcode.hoj.manager.admin.training.AdminLearningGuideManager;
import top.hcode.hoj.pojo.entity.guide.LearningNode;
import top.hcode.hoj.pojo.entity.guide.LearningStage;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.entity.problem.ProblemTag;
import top.hcode.hoj.pojo.entity.problem.Tag;
import top.hcode.hoj.pojo.entity.training.Training;
import top.hcode.hoj.pojo.entity.training.TrainingProblem;
import top.hcode.hoj.pojo.entity.user.UserAcproblem;
import top.hcode.hoj.pojo.vo.LearningGuideVO;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.validator.TrainingValidator;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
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
    private TagEntityService tagService;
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
        tagService = mock(TagEntityService.class);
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
        ReflectionTestUtils.setField(adminManager, "problemEntityService", problemService);
        ReflectionTestUtils.setField(adminManager, "tagEntityService", tagService);

        stage1 = new LearningStage().setId(1L).setCode("Stage 1").setTitle("语法入门").setSortOrder(1).setStatus(true);
        stage2 = new LearningStage().setId(2L).setCode("Stage 2").setTitle("基础算法").setSortOrder(2).setStatus(true);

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
    void lockedAcDoesNotUnlockDescendantsUntilPrerequisiteAndCountAreMet() {
        node2.setPrerequisiteIds("11").setMinDoneNodes(1);
        LearningNode last = new LearningNode().setId(13L).setTitle("C").setStageId(2L)
                .setPrerequisiteIds("12").setMinDoneNodes(2).setProblemIds("1001").setStatus(true);
        // 后置节点排在前面，验证跨阶段解锁不受展示顺序影响。
        when(stageService.list(any())).thenReturn(Arrays.asList(stage2, stage1));
        when(nodeService.list(any())).thenReturn(Arrays.asList(last, node2, node1));
        when(problemService.list(any())).thenReturn(Arrays.asList(p1001, p1002, p2001, p2002));
        List<UserAcproblem> solved = new ArrayList<>(Arrays.asList(
                new UserAcproblem().setPid(2001L), new UserAcproblem().setPid(2002L)));
        when(acService.list(any())).thenReturn(solved);

        LearningGuideVO before = manager.getLearningGuide("u", "student");
        LearningGuideVO.NodeVO locked = before.getStages().get(0).getNodes().get(1);
        assertEquals(2, locked.getAcCount());
        assertFalse(locked.getUnlocked());
        assertEquals("todo", locked.getUserStatus());
        assertFalse(before.getStages().get(0).getNodes().get(0).getUnlocked());
        assertEquals(0, before.getDoneNodeCount());
        assertEquals(11L, before.getNextAction().getNodeId());

        solved.add(new UserAcproblem().setPid(1001L));
        solved.add(new UserAcproblem().setPid(1002L));
        LearningGuideVO after = manager.getLearningGuide("u", "student");
        assertEquals(3, after.getDoneNodeCount());
        assertEquals("all_done", after.getNextAction().getReason());
    }

    @Test
    void nodesCannotUnlockOneAnotherWithUnmetCountGates() {
        node1.setMinDoneNodes(1);
        node2.setMinDoneNodes(1).setTagMasteryTarget(1);
        when(acService.list(any())).thenReturn(Arrays.asList(
                new UserAcproblem().setPid(1001L), new UserAcproblem().setPid(1002L)));
        when(problemTagService.list(any())).thenReturn(Collections.singletonList(
                new ProblemTag().setPid(1001L).setTid(20L)));
        LearningGuideVO guide = manager.getLearningGuide("u", "student");
        assertEquals(0, guide.getDoneNodeCount());
        assertNull(guide.getNextAction().getNodeId());
        assertNotEquals("all_done", guide.getNextAction().getReason());
        assertFalse(guide.getStages().get(1).getNodes().get(0).getMasteredByTags());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void publicGuideFiltersWithdrawnProblemsFromIdsAndHistoryQueries() {
        p2001.setAuth(2);
        p2002.setIsGroup(true);
        LearningGuideVO guide = manager.getLearningGuide("u", "student");
        LearningGuideVO.NodeVO node = guide.getStages().get(1).getNodes().get(0);
        assertTrue(node.getProblems().isEmpty());
        assertEquals("", node.getProblemIds());

        ArgumentCaptor<QueryWrapper> ac = ArgumentCaptor.forClass(QueryWrapper.class);
        ArgumentCaptor<QueryWrapper> judge = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(acService).list(ac.capture());
        verify(judgeService, times(2)).list(judge.capture());
        for (QueryWrapper query : Arrays.asList(ac.getValue(), judge.getAllValues().get(1))) {
            String sql = query.getSqlSegment().toLowerCase(Locale.ROOT);
            assertTrue(sql.contains("pid in (select id from problem where auth = 1"));
            assertTrue(sql.contains("is_group = 0 or is_group is null"));
        }
    }

    @Test
    void guestGetsStagesWithZeroProgressAndNextAction() {
        LearningGuideVO vo = manager.getLearningGuide(null, null);
        assertFalse(vo.getAuthenticated());
        assertEquals(0, vo.getTotalAcCount());
        assertEquals(1L, vo.getNextAction().getStageId());
        assertEquals("1001", vo.getNextAction().getProblemId());
        assertEquals(101L, vo.getNextAction().getTrainingId());
        assertEquals(2, vo.getStages().size());
        assertEquals(2, vo.getTotalNodeCount());
    }

    @Test
    void clearsStage1AndPrioritizesAttemptedProblemInStage2() {
        when(acService.list(any())).thenReturn(Arrays.asList(
                new UserAcproblem().setUid("u1").setPid(1001L),
                new UserAcproblem().setUid("u1").setPid(1002L)
        ));
        when(judgeService.list(any()))
                .thenReturn(Collections.singletonList(new Judge().setPid(2002L).setStatus(-1).setCid(0L)))
                .thenReturn(Collections.emptyList());
        when(problemTagService.list(any())).thenReturn(Collections.emptyList());

        LearningGuideVO vo = manager.getLearningGuide("u1", "alice");
        assertTrue(vo.getAuthenticated());
        assertEquals(2, vo.getTotalAcCount());
        assertEquals("done", vo.getStages().get(0).getNodes().get(0).getUserStatus());
        assertEquals(2L, vo.getNextAction().getStageId());
        assertEquals("2002", vo.getNextAction().getProblemId());
        assertNull(vo.getNextAction().getTrainingId());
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
                        new Judge().setPid(8001L).setStatus(-1).setCid(0L),
                        new Judge().setPid(8001L).setStatus(1).setCid(0L)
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
        assertEquals(100, n1.getProgress());
        assertEquals(3, n1.getTagAcCount());
        assertTrue(n2.getWeakHint());
        assertEquals(2L, vo.getNextAction().getStageId());
    }

    @Test
    void complementaryProblemsKeepPerProblemTrainingIdAndInvalidNodeTrainingIsCleared() {
        // node1 同时配置公开题单 #101 (含 1001, 1002) 与补充手工题号 2001；node2 绑定了已变更为私有的题单 #999
        node1.setProblemIds("2001").setPassThreshold(100);
        node2.setTrainingId(999L).setProblemIds("2002");

        when(trainingService.list(any())).thenReturn(Collections.singletonList(
                new Training().setId(101L).setStatus(true).setAuth("Public").setIsGroup(false)
        ));
        when(problemService.list(any()))
                .thenReturn(Arrays.asList(p1001, p1002))
                .thenReturn(Arrays.asList(p2001, p2002));
        when(acService.list(any())).thenReturn(Arrays.asList(
                new UserAcproblem().setUid("u3").setPid(1001L),
                new UserAcproblem().setUid("u3").setPid(1002L)
        ));
        when(judgeService.list(any())).thenReturn(Collections.emptyList());
        when(problemTagService.list(any())).thenReturn(Collections.emptyList());

        LearningGuideVO vo = manager.getLearningGuide("u3", "charlie");
        LearningGuideVO.NodeVO n1 = vo.getStages().get(0).getNodes().get(0);
        LearningGuideVO.NodeVO n2 = vo.getStages().get(1).getNodes().get(0);

        assertEquals(101L, n1.getTrainingId());
        assertEquals(3, n1.getProblems().size());
        assertEquals(101L, n1.getProblems().get(0).getTrainingId());
        assertEquals(101L, n1.getProblems().get(1).getTrainingId());
        assertNull(n1.getProblems().get(2).getTrainingId(), "补充题号不属于题单 #101，trainingId 应为空");

        // 下一道推荐题目为补充题 2001，nextAction.trainingId 必须为 null，避免前端跳入 /training/101/problem/2001
        assertEquals("2001", vo.getNextAction().getProblemId());
        assertNull(vo.getNextAction().getTrainingId());

        // node2 绑定的私有题单 #999 应在 VO 中被清除为 null
        assertNull(n2.getTrainingId());
    }

    @Test
    void initTrainingSubmissionRejectsNonMemberProblemWithStatusFailInsteadOfNpe() {
        BeforeDispatchInitManager initManager = new BeforeDispatchInitManager();
        TrainingValidator trainingValidator = mock(TrainingValidator.class);
        ReflectionTestUtils.setField(initManager, "trainingEntityService", trainingService);
        ReflectionTestUtils.setField(initManager, "trainingProblemEntityService", trainingProblemService);
        ReflectionTestUtils.setField(initManager, "trainingValidator", trainingValidator);

        when(trainingService.getById(101L)).thenReturn(
                new Training().setId(101L).setStatus(true).setAuth("Public")
        );
        when(trainingProblemService.getOne(any(), eq(false))).thenReturn(null);

        assertThrows(StatusFailException.class, () ->
                initManager.initTrainingSubmission(101L, "9999", new AccountProfile(), new Judge())
        );
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void contestAndGroupSubmissionsAreIsolatedToPreventOiVerdictLeak() {
        when(acService.list(any())).thenReturn(Collections.emptyList());
        // 模拟封榜 OI 比赛提交 (cid = 500) 与团队提交 (gid = 300)
        when(judgeService.list(any()))
                .thenReturn(Arrays.asList(
                        new Judge().setPid(1001L).setStatus(-1).setCid(500L),
                        new Judge().setPid(1002L).setStatus(-1).setCid(0L).setGid(300L),
                        new Judge().setPid(2001L).setStatus(-4).setCid(0L) // Cancelled 不应计为尝试
                ))
                .thenReturn(Arrays.asList(
                        new Judge().setPid(8001L).setStatus(-1).setCid(500L),
                        new Judge().setPid(8001L).setStatus(1).setCid(500L)
                ));
        when(problemTagService.list(any())).thenReturn(Collections.singletonList(
                new ProblemTag().setPid(8001L).setTid(20L)
        ));

        LearningGuideVO vo = manager.getLearningGuide("u4", "contestant");
        LearningGuideVO.NodeVO n1 = vo.getStages().get(0).getNodes().get(0);
        LearningGuideVO.NodeVO n2 = vo.getStages().get(1).getNodes().get(0);

        assertEquals("todo", n1.getProblems().get(0).getUserStatus());
        assertEquals("todo", n1.getProblems().get(1).getUserStatus());
        assertEquals("todo", n2.getProblems().get(0).getUserStatus());
        assertFalse(n2.getWeakHint(), "比赛封榜期间的失败提交不得触发学习页薄弱点提醒");

        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(judgeService, times(2)).list(captor.capture());
        for (QueryWrapper qw : captor.getAllValues()) {
            String sqlSegment = qw.getSqlSegment().toLowerCase(Locale.ROOT);
            assertTrue(sqlSegment.contains("cid"), "judge 查询必须包含 cid = 0 条件");
            assertTrue(sqlSegment.contains("gid is null"), "judge 查询必须包含 gid IS NULL 条件");
        }
    }

    @Test
    void multiTagSingleFailedSubmissionIsNotDoubleCountedForWeakHint() {
        // node2 同时关联标签 10 与 20（且含重复 ID），题目 8001 同时带有标签 10 和 20，用户仅 WA 1 次
        node2.setTagIds("10, 20, 10");
        when(acService.list(any())).thenReturn(Collections.emptyList());
        when(judgeService.list(any()))
                .thenReturn(Collections.emptyList())
                .thenReturn(Collections.singletonList(
                        new Judge().setPid(8001L).setStatus(-1).setCid(0L)
                ));
        when(problemTagService.list(any()))
                .thenReturn(Collections.emptyList())
                .thenReturn(Arrays.asList(
                        new ProblemTag().setPid(8001L).setTid(10L),
                        new ProblemTag().setPid(8001L).setTid(20L)
                ));

        LearningGuideVO vo = manager.getLearningGuide("u5", "dave");
        LearningGuideVO.NodeVO n2 = vo.getStages().get(1).getNodes().get(0);
        assertFalse(n2.getWeakHint(), "单次失败提交在多标签题目上不应被重复累加误报薄弱点");
    }

    @Test
    void disabledStageNodesAreFilteredAndEmptyFirstStageDoesNotDeadlockRecommendation() {
        LearningStage emptyStage0 = new LearningStage()
                .setId(10L).setCode("Stage 0").setTitle("空置热身阶段").setSortOrder(0).setStatus(true);
        // 阶段 99 已隐藏，但其下属节点 hiddenStageNode 仍处于 status=true
        LearningNode hiddenStageNode = new LearningNode()
                .setId(99L).setStageId(99L).setTitle("隐藏阶段子节点").setProblemIds("2001").setStatus(true);

        when(stageService.list(any())).thenReturn(Arrays.asList(emptyStage0, stage1, stage2));
        when(nodeService.list(any())).thenReturn(Arrays.asList(node1, node2, hiddenStageNode));

        LearningGuideVO vo = manager.getLearningGuide(null, null);
        assertEquals(2, vo.getTotalNodeCount(), "隐藏阶段下的子节点不应被计入路线图");
        assertEquals(1L, vo.getNextAction().getStageId(), "空阶段不应阻塞推荐阶段推进至第一个非空阶段");
        assertEquals("1001", vo.getNextAction().getProblemId());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void adminValidationRejectsInvalidInputsUnsafeUrlsCyclesAndCleansUpDanglingPrerequisites() throws StatusFailException {
        assertThrows(StatusFailException.class, () -> adminManager.addStage(new LearningStage().setCode("")));

        when(stageService.save(any())).thenReturn(true);
        LearningStage savedStage = adminManager.addStage(new LearningStage().setCode("root").setTitle("基础根基"));
        assertEquals("root", savedStage.getCode());

        // 拦截大小写不敏感的重复阶段编号，但允许更新自身阶段保持原编号
        assertThrows(StatusFailException.class, () ->
                adminManager.addStage(new LearningStage().setCode("stage 1").setTitle("重复阶段")));
        assertThrows(StatusFailException.class, () ->
                adminManager.updateStage(new LearningStage().setId(2L).setCode("STAGE 1").setTitle("与其他阶段冲突")));
        when(stageService.update(any(UpdateWrapper.class))).thenReturn(true);
        assertDoesNotThrow(() ->
                adminManager.updateStage(new LearningStage().setId(1L).setCode("Stage 1").setTitle("语法入门修订")));

        // 数据库唯一索引并发冲突 DuplicateKeyException 转换为友好业务异常
        when(stageService.save(any())).thenThrow(new DuplicateKeyException("uk_learning_stage_code"));
        assertThrows(StatusFailException.class, () ->
                adminManager.addStage(new LearningStage().setCode("math").setTitle("数学与数论")));
        reset(stageService);
        when(stageService.list(any())).thenReturn(Arrays.asList(stage1, stage2));

        when(stageService.getById(99L)).thenReturn(null);
        assertThrows(StatusFailException.class, () -> adminManager.addNode(new LearningNode().setStageId(99L).setTitle("X")));

        when(stageService.getById(1L)).thenReturn(stage1);
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X").setPassThreshold(120)));

        // 拒绝绑定私有题单与团队题单
        when(trainingService.getById(201L)).thenReturn(new Training().setId(201L).setAuth("Private").setStatus(true).setIsGroup(false));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X").setTrainingId(201L)));

        when(trainingService.getById(202L)).thenReturn(new Training().setId(202L).setAuth("Public").setStatus(true).setIsGroup(true));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X").setTrainingId(202L)));

        // 拒绝绑定不存在的题号、私有题号与团队内部题号，允许合法公开题号并在后台列表返回题目元数据
        when(problemService.list(any())).thenReturn(Collections.singletonList(p1001));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X").setProblemIds("1001,9999")));

        Problem privateProb = new Problem().setId(5001L).setProblemId("5001").setTitle("私有题").setAuth(2).setIsGroup(false);
        when(problemService.list(any())).thenReturn(Collections.singletonList(privateProb));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X").setProblemIds("5001")));

        Problem groupProb = new Problem().setId(5002L).setProblemId("5002").setTitle("团队题").setAuth(1).setIsGroup(true);
        when(problemService.list(any())).thenReturn(Collections.singletonList(groupProb));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X").setProblemIds("5002")));

        when(problemService.list(any())).thenReturn(Arrays.asList(p1001, p1002));
        when(nodeService.save(any())).thenReturn(true);
        // 拒绝不存在的算法标签与团队内部私有标签，允许公开算法标签
        when(tagService.list(any())).thenReturn(Collections.singletonList(new Tag().setId(10L)));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X").setTagIds("10,999")));
        when(tagService.list(any())).thenReturn(Collections.singletonList(new Tag().setId(10L).setGid(88L)));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X").setTagIds("10")));
        when(tagService.list(any())).thenReturn(Arrays.asList(new Tag().setId(10L), new Tag().setId(20L)));

        LearningNode savedNode = adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("合法公开绑题").setProblemIds("1001, 1002, 1001").setTagIds("10, 20, 10"));
        assertEquals("1001,1002", savedNode.getProblemIds());
        assertEquals("10,20", savedNode.getTagIds());

        when(problemService.list(any())).thenReturn(Arrays.asList(p2001, p2002));
        List<LearningGuideVO.AdminStageVO> adminList = adminManager.getAdminLearningGuideList();
        assertEquals("有序数组查找", adminList.get(1).getProblemMap().get("2001").getTitle());
        assertEquals(1, adminList.get(1).getProblemMap().get("2001").getDifficulty());

        // 拒绝非数组 docLinks 以及 javascript: / 协议相对 // 恶意链接
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X").setDocLinks("{\"title\":\"bad\"}")));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X")
                        .setDocLinks("[{\"title\":\"XSS\",\"url\":\"javascript:alert(1)\"}]")));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("X")
                        .setDocLinks("[{\"title\":\"OpenRedirect\",\"url\":\"//evil.example.com\"}]")));

        // 允许合法 https 与站内单斜杠相对路径
        String cleanJson = AdminLearningGuideManager.validateAndNormalizeDocLinks(
                "[{\"title\":\"OI Wiki\",\"tag\":\"百科\",\"url\":\"https://oi-wiki.org/basic/binary/\"},{\"title\":\"站内帖子\",\"url\":\"/discussion-detail/1\"}]");
        assertTrue(cleanJson.contains("https://oi-wiki.org/basic/binary/"));

        // 拦截前置节点自依赖与环依赖 (node2 依赖 node1，若将 node1 更新为依赖 node2 则成环)
        node2.setPrerequisiteIds("11");
        when(nodeService.getById(11L)).thenReturn(node1);
        when(nodeService.list(any())).thenReturn(Arrays.asList(node1, node2));
        assertThrows(StatusFailException.class, () -> adminManager.updateNode(
                new LearningNode().setId(11L).setStageId(1L).setTitle("基础 I/O").setPrerequisiteIds("11")));
        assertThrows(StatusFailException.class, () -> adminManager.updateNode(
                new LearningNode().setId(11L).setStageId(1L).setTitle("基础 I/O").setPrerequisiteIds("12")));

        // 删除阶段 1 时一并删除其下节点 11，并自动清理节点 12 上的悬空前置引用 "11"
        when(stageService.removeById(1L)).thenReturn(true);
        when(nodeService.update(any(UpdateWrapper.class))).thenReturn(true);
        adminManager.deleteStage(1L);
        verify(nodeService, times(1)).remove(any());
        verify(stageService, times(1)).removeById(1L);
        verify(nodeService, times(1)).update(any(UpdateWrapper.class));
    }

    @Test
    void skillTreeDagUnlockStatusRequiredCountAndCrossBranchRecommendationWork() {
        LearningStage rootStage = new LearningStage().setId(1L).setCode("root").setTitle("🌱 基础根基").setSortOrder(1).setStatus(true);
        LearningStage thinkingStage = new LearningStage().setId(2L).setCode("thinking").setTitle("⚡ 算法思维").setSortOrder(2).setStatus(true);
        LearningStage dsStage = new LearningStage().setId(3L).setCode("ds").setTitle("🐛 数据结构").setSortOrder(3).setStatus(true);

        // rootIo (done) -> thinkingPrefix (unlocked, untouched) & dsStack (doing with attempted) -> dsBit (needs BOTH prefix & stack -> locked)
        LearningNode rootIo = new LearningNode().setId(101L).setStageId(1L).setTitle("标准 I/O 与语法")
                .setProblemIds("1001,1002,1003").setPassThreshold(67).setTagMasteryTarget(0).setSortOrder(1).setStatus(true);
        LearningNode thinkingPrefix = new LearningNode().setId(201L).setStageId(2L).setTitle("前缀和与差分")
                .setPrerequisiteIds("101").setProblemIds("2001,2002,2003").setPassThreshold(75).setTagMasteryTarget(0).setSortOrder(1).setStatus(true);
        LearningNode dsStack = new LearningNode().setId(301L).setStageId(3L).setTitle("栈、队列与单调结构")
                .setPrerequisiteIds("101,999").setProblemIds("3001,3002").setPassThreshold(67).setTagMasteryTarget(0).setSortOrder(1).setStatus(true);
        LearningNode dsBit = new LearningNode().setId(302L).setStageId(3L).setTitle("树状数组 (BIT)")
                .setPrerequisiteIds("201,301").setTagIds("30").setPassThreshold(67).setTagMasteryTarget(4).setSortOrder(2).setStatus(true);
        LearningNode unboundNode = new LearningNode().setId(303L).setStageId(3L).setTitle("线段树与懒标记")
                .setPrerequisiteIds("302").setPassThreshold(67).setTagMasteryTarget(5).setSortOrder(3).setStatus(true);

        Problem p1003 = new Problem().setId(1003L).setProblemId("1003").setTitle("大整数").setDifficulty(0).setAuth(1).setIsGroup(false);
        Problem p2003 = new Problem().setId(2003L).setProblemId("2003").setTitle("二维前缀和").setDifficulty(2).setAuth(1).setIsGroup(false);
        Problem p3001 = new Problem().setId(3001L).setProblemId("3001").setTitle("单调栈").setDifficulty(2).setAuth(1).setIsGroup(false);
        Problem p3002 = new Problem().setId(3002L).setProblemId("3002").setTitle("单调队列").setDifficulty(2).setAuth(1).setIsGroup(false);

        when(stageService.list(any())).thenReturn(Arrays.asList(rootStage, thinkingStage, dsStage));
        when(nodeService.list(any())).thenReturn(Arrays.asList(rootIo, thinkingPrefix, dsStack, dsBit, unboundNode));
        when(trainingService.list(any())).thenReturn(Collections.emptyList());
        when(problemService.list(any())).thenReturn(Arrays.asList(p1001, p1002, p1003, p2001, p2002, p2003, p3001, p3002));
        // User solved 2/3 of rootIo (67% >= 67% -> done!) and attempted 3001 in dsStack
        when(acService.list(any())).thenReturn(Arrays.asList(
                new UserAcproblem().setUid("u6").setPid(1001L),
                new UserAcproblem().setUid("u6").setPid(1002L)
        ));
        when(judgeService.list(any()))
                .thenReturn(Collections.singletonList(new Judge().setPid(3001L).setStatus(-1).setCid(0L)))
                .thenReturn(Collections.emptyList());
        when(problemTagService.list(any())).thenReturn(Collections.emptyList());

        LearningGuideVO vo = manager.getLearningGuide("u6", "eva");
        LearningGuideVO.NodeVO ioVo = vo.getStages().get(0).getNodes().get(0);
        LearningGuideVO.NodeVO prefixVo = vo.getStages().get(1).getNodes().get(0);
        LearningGuideVO.NodeVO stackVo = vo.getStages().get(2).getNodes().get(0);
        LearningGuideVO.NodeVO bitVo = vo.getStages().get(2).getNodes().get(1);
        LearningGuideVO.NodeVO segVo = vo.getStages().get(2).getNodes().get(2);

        // requiredCount matches passThreshold rounding cleanly
        assertEquals(2, ioVo.getRequiredCount());
        assertEquals("done", ioVo.getUserStatus());
        assertTrue(ioVo.getUnlocked());

        assertEquals(3, prefixVo.getRequiredCount());
        assertEquals("todo", prefixVo.getUserStatus());
        assertTrue(prefixVo.getUnlocked(), "前置 rootIo 已点亮，前缀和应已解锁");

        // disabled/non-existent prereq 999 is filtered out, so dsStack is unlocked
        assertEquals(Collections.singletonList(101L), stackVo.getPrerequisiteIds());
        assertTrue(stackVo.getUnlocked());
        assertEquals("doing", stackVo.getUserStatus());

        // dsBit needs BOTH 201 and 301 -> still locked; tag-only requiredCount == tagMasteryTarget (4)
        assertFalse(bitVo.getUnlocked(), "双前置未全部点亮时应保持待解锁");
        assertEquals(4, bitVo.getRequiredCount());

        // unbound node with no problems and no tagIds must report requiredCount == 0 (not misleading 5)
        assertFalse(segVo.getUnlocked());
        assertEquals(0, segVo.getRequiredCount());
        assertEquals(0, segVo.getProgress());

        // DAG recommendation prioritizes doing+attempted dsStack (stage 3) over untouched unlocked thinkingPrefix (stage 2)
        assertEquals(3L, vo.getNextAction().getStageId());
        assertEquals(301L, vo.getNextAction().getNodeId());
        assertEquals("3001", vo.getNextAction().getProblemId());
        assertEquals("continue_attempted", vo.getNextAction().getReason());
    }

    @Test
    void disabledTagTargetIncidentalTagAcHiddenPrereqContractionAndActionableSiblingPriorityWork() {
        LearningStage rootStage = new LearningStage().setId(1L).setCode("root").setTitle("🌱 基础根基").setSortOrder(1).setStatus(true);
        LearningStage dpStage = new LearningStage().setId(5L).setCode("dp").setTitle("🧠 搜索与 DP").setSortOrder(5).setStatus(true);

        // rootEmpty (unlocked, unbound) vs rootArrays (unlocked, bound problem 1001, tagMasteryTarget=0 with tag 10)
        LearningNode rootEmpty = new LearningNode().setId(101L).setStageId(1L).setTitle("待绑题导读")
                .setPassThreshold(67).setTagMasteryTarget(5).setSortOrder(1).setStatus(true);
        LearningNode rootArrays = new LearningNode().setId(102L).setStageId(1L).setTitle("数组与排序")
                .setProblemIds("1001,1002").setTagIds("10").setPassThreshold(75).setTagMasteryTarget(0).setSortOrder(2).setStatus(true);
        // hiddenDfs is disabled (status=false), linking 102 -> [501 hidden] -> 502
        LearningNode hiddenDfs = new LearningNode().setId(501L).setStageId(5L).setTitle("隐藏中间节点 DFS")
                .setPrerequisiteIds("102").setSortOrder(1).setStatus(false);
        LearningNode lockedDp = new LearningNode().setId(502L).setStageId(5L).setTitle("背包 DP")
                .setPrerequisiteIds("501").setTagIds("50").setPassThreshold(67).setTagMasteryTarget(4).setSortOrder(2).setStatus(true);

        when(stageService.list(any())).thenReturn(Arrays.asList(rootStage, dpStage));
        when(nodeService.list(any())).thenReturn(Arrays.asList(rootEmpty, rootArrays, hiddenDfs, lockedDp));
        when(trainingService.list(any())).thenReturn(Collections.emptyList());
        when(problemService.list(any())).thenReturn(Arrays.asList(p1001, p1002));
        // User incidentally solved external problems 9001 (tag 10) and 9050 (tag 50), but 0 problems in rootArrays
        when(acService.list(any())).thenReturn(Arrays.asList(
                new UserAcproblem().setUid("u7").setPid(9001L),
                new UserAcproblem().setUid("u7").setPid(9050L)
        ));
        when(judgeService.list(any())).thenReturn(Collections.emptyList());
        when(problemTagService.list(any())).thenReturn(Arrays.asList(
                new ProblemTag().setPid(9001L).setTid(10L),
                new ProblemTag().setPid(9050L).setTid(50L)
        ));

        LearningGuideVO vo = manager.getLearningGuide("u7", "frank");
        LearningGuideVO.NodeVO emptyVo = vo.getStages().get(0).getNodes().get(0);
        LearningGuideVO.NodeVO arraysVo = vo.getStages().get(0).getNodes().get(1);
        assertEquals(1, vo.getStages().get(1).getNodes().size(), "禁用节点不应出现在返回列表中");
        LearningGuideVO.NodeVO dpVo = vo.getStages().get(1).getNodes().get(0);

        // 1. tagMasteryTarget=0 关闭标签折算时，全站同标签 AC 不得将节点误标为 doing
        assertEquals("todo", arraysVo.getUserStatus());
        assertTrue(arraysVo.getUnlocked());

        // 2. 隐藏中间节点 501 后，502 应自动折叠继承活跃前置 102，保持未解锁且不被偶然标签 AC 提前点亮为 doing
        assertEquals(Collections.singletonList(102L), dpVo.getPrerequisiteIds());
        assertFalse(dpVo.getUnlocked());
        assertEquals("todo", dpVo.getUserStatus());

        // 3. 同为已解锁起点时，已绑定题目的 rootArrays (102) 应优先于尚未绑题的空节点 rootEmpty (101)
        assertTrue(emptyVo.getUnlocked());
        assertEquals(102L, vo.getNextAction().getNodeId());
        assertEquals("1001", vo.getNextAction().getProblemId());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void largeSolvedAndFailedProblemSetsQueryTagsInBatchesOf500() {
        List<UserAcproblem> manySolved = new ArrayList<>();
        for (long pid = 10001L; pid <= 11205L; pid++) {
            manySolved.add(new UserAcproblem().setUid("u8").setPid(pid));
        }
        List<Judge> manyFailed = new ArrayList<>();
        for (long pid = 20001L; pid <= 20605L; pid++) {
            manyFailed.add(new Judge().setPid(pid).setStatus(-1).setCid(0L));
        }
        when(acService.list(any())).thenReturn(manySolved);
        when(judgeService.list(any()))
                .thenReturn(Collections.emptyList())
                .thenReturn(manyFailed);
        when(problemTagService.list(any())).thenReturn(Collections.emptyList());

        LearningGuideVO vo = manager.getLearningGuide("u8", "heavy_user");
        assertEquals(1205, vo.getTotalAcCount());

        // 1205 solved -> 3 batches (500 + 500 + 205), 605 failed -> 2 batches (500 + 105), total 5 batched queries
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(problemTagService, times(5)).list(captor.capture());
        for (QueryWrapper qw : captor.getAllValues()) {
            String sql = qw.getSqlSegment().toLowerCase(Locale.ROOT);
            assertTrue(sql.contains("pid in"), "分批查询应始终携带 pid IN 条件，避免退化为全库 problem_tag 拉取");
        }
    }

    @Test
    void minDoneNodesUnlockGateWorksStandaloneAndCombinedWithPrerequisites() throws StatusFailException {
        LearningStage basics = new LearningStage().setId(1L).setCode("basics").setTitle("编程根基").setSortOrder(1).setStatus(true);
        LearningStage thinking = new LearningStage().setId(2L).setCode("thinking").setTitle("算法思维").setSortOrder(2).setStatus(true);

        // n1: root, done; n2: root, todo; n3: no prereqs, requires minDoneNodes=2 (locked at 1, unlocked at 2);
        // n4: prereq n1 + minDoneNodes=1 (unlocked at 1 because n1 is done);
        // n5: prereq n1 + minDoneNodes=2 (locked at 1 despite n1 done, because total done < 2)
        LearningNode n1 = new LearningNode().setId(101L).setStageId(1L).setTitle("标准 I/O")
                .setProblemIds("1001").setPassThreshold(100).setTagMasteryTarget(0).setMinDoneNodes(0).setSortOrder(1).setStatus(true);
        LearningNode n2 = new LearningNode().setId(102L).setStageId(1L).setTitle("循环模拟")
                .setProblemIds("1002").setPassThreshold(100).setTagMasteryTarget(0).setMinDoneNodes(0).setSortOrder(2).setStatus(true);
        LearningNode n3 = new LearningNode().setId(201L).setStageId(2L).setTitle("思维构造与不变量")
                .setTagIds("20").setPassThreshold(67).setTagMasteryTarget(3).setMinDoneNodes(2).setSortOrder(1).setStatus(true);
        LearningNode n4 = new LearningNode().setId(202L).setStageId(2L).setTitle("贪心策略")
                .setPrerequisiteIds("101").setProblemIds("2001").setPassThreshold(100).setTagMasteryTarget(0).setMinDoneNodes(1).setSortOrder(2).setStatus(true);
        LearningNode n5 = new LearningNode().setId(203L).setStageId(2L).setTitle("博弈论基础")
                .setPrerequisiteIds("101").setProblemIds("2002").setPassThreshold(100).setTagMasteryTarget(0).setMinDoneNodes(2).setSortOrder(3).setStatus(true);

        when(stageService.list(any())).thenReturn(Arrays.asList(basics, thinking));
        when(nodeService.list(any())).thenReturn(Arrays.asList(n1, n2, n3, n4, n5));
        when(trainingService.list(any())).thenReturn(Collections.emptyList());
        when(problemService.list(any())).thenReturn(Arrays.asList(p1001, p1002, p2001, p2002));
        when(judgeService.list(any())).thenReturn(Collections.emptyList());
        when(problemTagService.list(any())).thenReturn(Collections.singletonList(
                new ProblemTag().setPid(9099L).setTid(20L)
        ));

        // 场景 1：仅完成 1 个节点 (n1)，另有 1 道 tag=20 偶然 AC
        when(acService.list(any())).thenReturn(Arrays.asList(
                new UserAcproblem().setUid("u9").setPid(1001L),
                new UserAcproblem().setUid("u9").setPid(9099L)
        ));
        LearningGuideVO vo1 = manager.getLearningGuide("u9", "grace");
        LearningGuideVO.NodeVO n3v1 = vo1.getStages().get(1).getNodes().get(0);
        LearningGuideVO.NodeVO n4v1 = vo1.getStages().get(1).getNodes().get(1);
        LearningGuideVO.NodeVO n5v1 = vo1.getStages().get(1).getNodes().get(2);

        assertEquals(1, vo1.getDoneNodeCount());
        assertEquals(2, n3v1.getMinDoneNodes());
        assertFalse(n3v1.getUnlocked(), "无前置但未达 minDoneNodes=2 门槛时应保持锁定");
        assertEquals("todo", n3v1.getUserStatus(), "未达完成节点数门槛时，纯标签偶然 AC 不应提前进入 doing");
        assertTrue(n4v1.getUnlocked(), "前置 n1 已完成且已完成节点数 >= 1，应解锁");
        assertFalse(n5v1.getUnlocked(), "前置 n1 已完成但总完成节点数不足 2，应保持锁定");

        // 场景 2：完成 2 个节点 (n1 + n2)，n3 与 n5 全部解锁，n3 因已有标签 AC 自动进入 doing
        when(acService.list(any())).thenReturn(Arrays.asList(
                new UserAcproblem().setUid("u9").setPid(1001L),
                new UserAcproblem().setUid("u9").setPid(1002L),
                new UserAcproblem().setUid("u9").setPid(9099L)
        ));
        LearningGuideVO vo2 = manager.getLearningGuide("u9", "grace");
        LearningGuideVO.NodeVO n3v2 = vo2.getStages().get(1).getNodes().get(0);
        LearningGuideVO.NodeVO n5v2 = vo2.getStages().get(1).getNodes().get(2);

        assertEquals(2, vo2.getDoneNodeCount());
        assertTrue(n3v2.getUnlocked());
        assertEquals("doing", n3v2.getUserStatus());
        assertTrue(n5v2.getUnlocked());

        // 后台校验：拒绝负数 minDoneNodes，允许 0 与正数
        when(stageService.getById(1L)).thenReturn(basics);
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("非法门槛").setMinDoneNodes(-1)));
        when(nodeService.save(any())).thenReturn(true);
        LearningNode validNode = adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("合法门槛").setMinDoneNodes(12));
        assertEquals(12, validNode.getMinDoneNodes());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void adminStrictIdParsingTextLimitAndBatchedProblemListQueryWork() {
        when(stageService.getById(1L)).thenReturn(stage1);

        // 1. 非法 tagIds / prerequisiteIds 必须显式报错，不能静默丢弃
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("非法标签").setTagIds("10, abc")));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("负数标签").setTagIds("-5")));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("非法前置").setPrerequisiteIds("11, xyz")));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("零前置").setPrerequisiteIds("0")));

        // 2. TEXT 字段超过 65535 UTF-8 字节必须友好拦截
        StringBuilder oversized = new StringBuilder();
        for (int i = 0; i < 66000; i++) {
            oversized.append('a');
        }
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("超长模板").setTemplateCpp(oversized.toString())));
        assertThrows(StatusFailException.class, () -> adminManager.addNode(
                new LearningNode().setStageId(1L).setTitle("超长要点").setObjectives(oversized.toString())));

        // 3. 后台列表绑定超过 500 个题号时按 500 批分次 IN 查询
        List<LearningNode> manyNodes = new ArrayList<>();
        for (int g = 0; g < 6; g++) {
            List<String> ids = new ArrayList<>();
            for (int k = 1; k <= 105; k++) {
                ids.add("P" + (g * 1000 + k));
            }
            manyNodes.add(new LearningNode()
                    .setId(1000L + g)
                    .setStageId(1L)
                    .setTitle("节点" + g)
                    .setProblemIds(String.join(",", ids))
                    .setStatus(true));
        }
        when(stageService.list(any())).thenReturn(Collections.singletonList(stage1));
        when(nodeService.list(any())).thenReturn(manyNodes);
        reset(problemService);
        when(problemService.list(any())).thenReturn(Collections.emptyList());

        adminManager.getAdminLearningGuideList();
        // 6 * 105 = 630 distinct problem IDs -> 2 batched queries (500 + 130)
        verify(problemService, times(2)).list(any(QueryWrapper.class));
    }
}
