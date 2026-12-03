package top.hcode.hoj.manager;

import org.apache.shiro.subject.Subject;
import org.apache.shiro.util.ThreadContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationContext;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.test.util.ReflectionTestUtils;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.exception.StatusForbiddenException;
import top.hcode.hoj.common.exception.StatusNotFoundException;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.common.result.ResultStatus;
import top.hcode.hoj.dao.contest.ContestEntityService;
import top.hcode.hoj.dao.contest.ContestProblemEntityService;
import top.hcode.hoj.dao.group.GroupEntityService;
import top.hcode.hoj.dao.judge.JudgeEntityService;
import top.hcode.hoj.dao.problem.*;
import top.hcode.hoj.dao.problem.impl.ProblemEntityServiceImpl;
import top.hcode.hoj.dao.user.UserInfoEntityService;
import top.hcode.hoj.judge.Dispatcher;
import top.hcode.hoj.manager.file.TestCaseManager;
import top.hcode.hoj.manager.group.problem.GroupProblemManager;
import top.hcode.hoj.manager.oj.ContestManager;
import top.hcode.hoj.manager.oj.JudgeManager;
import top.hcode.hoj.mapper.ProblemMapper;
import top.hcode.hoj.pojo.dto.CompileDTO;
import top.hcode.hoj.pojo.dto.ProblemDTO;
import top.hcode.hoj.pojo.dto.TestJudgeDTO;
import top.hcode.hoj.pojo.entity.contest.Contest;
import top.hcode.hoj.pojo.entity.contest.ContestProblem;
import top.hcode.hoj.pojo.entity.group.Group;
import top.hcode.hoj.pojo.entity.problem.Language;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.entity.problem.ProblemCase;
import top.hcode.hoj.pojo.entity.problem.ProblemLanguage;
import top.hcode.hoj.pojo.vo.ProblemCountVO;
import top.hcode.hoj.pojo.vo.ProblemInfoVO;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.utils.Constants;
import top.hcode.hoj.utils.RedisUtils;
import top.hcode.hoj.validator.ContestValidator;
import top.hcode.hoj.validator.GroupValidator;
import top.hcode.hoj.validator.JudgeValidator;
import top.hcode.hoj.validator.ProblemValidator;

import java.util.Collections;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MultiPassValidationAndSecurityTest {

    private Subject subject;
    private AccountProfile profile;

    @BeforeEach
    void setUp() {
        subject = mock(Subject.class);
        profile = new AccountProfile();
        profile.setUid("u-member");
        profile.setUsername("member");
        when(subject.getPrincipal()).thenReturn(profile);
        ThreadContext.bind(subject);
    }

    @AfterEach
    void tearDown() {
        ThreadContext.remove();
        new RedisUtils().setRedisTemplate(null);
    }

    @Test
    void validateMultiPassConfigHandlesDefaultsBoundsAndFileIOConflict() throws Exception {
        ProblemValidator validator = new ProblemValidator();

        Problem defaulted = new Problem().setMaxPasses(null).setIsMultiPassInteractive(null).setIsFileIO(false);
        validator.validateMultiPassConfig(defaulted);
        assertEquals(2, defaulted.getMaxPasses());
        assertEquals(Boolean.FALSE, defaulted.getIsMultiPassInteractive());

        assertDoesNotThrow(() -> validator.validateMultiPassConfig(new Problem().setMaxPasses(16).setIsFileIO(false)));
        assertThrows(StatusFailException.class,
                () -> validator.validateMultiPassConfig(new Problem().setMaxPasses(1).setIsFileIO(false)));
        assertThrows(StatusFailException.class,
                () -> validator.validateMultiPassConfig(new Problem().setMaxPasses(17).setIsFileIO(false)));
        assertThrows(StatusFailException.class,
                () -> validator.validateMultiPassConfig(new Problem().setMaxPasses(2).setIsFileIO(true)));
    }

    @Test
    void contestProblemDetailsScrubsValidatorSourceAndExtraFiles() throws Exception {
        ContestManager manager = new ContestManager();
        ContestEntityService contestEntityService = mock(ContestEntityService.class);
        ContestValidator contestValidator = mock(ContestValidator.class);
        ContestProblemEntityService contestProblemEntityService = mock(ContestProblemEntityService.class);
        ProblemEntityService problemEntityService = mock(ProblemEntityService.class);
        ProblemTagEntityService problemTagEntityService = mock(ProblemTagEntityService.class);
        TagEntityService tagEntityService = mock(TagEntityService.class);
        ProblemLanguageEntityService problemLanguageEntityService = mock(ProblemLanguageEntityService.class);
        LanguageEntityService languageEntityService = mock(LanguageEntityService.class);
        UserInfoEntityService userInfoEntityService = mock(UserInfoEntityService.class);
        JudgeEntityService judgeEntityService = mock(JudgeEntityService.class);
        CodeTemplateEntityService codeTemplateEntityService = mock(CodeTemplateEntityService.class);

        ReflectionTestUtils.setField(manager, "contestEntityService", contestEntityService);
        ReflectionTestUtils.setField(manager, "contestValidator", contestValidator);
        ReflectionTestUtils.setField(manager, "contestProblemEntityService", contestProblemEntityService);
        ReflectionTestUtils.setField(manager, "problemEntityService", problemEntityService);
        ReflectionTestUtils.setField(manager, "problemTagEntityService", problemTagEntityService);
        ReflectionTestUtils.setField(manager, "tagEntityService", tagEntityService);
        ReflectionTestUtils.setField(manager, "problemLanguageEntityService", problemLanguageEntityService);
        ReflectionTestUtils.setField(manager, "languageEntityService", languageEntityService);
        ReflectionTestUtils.setField(manager, "userInfoEntityService", userInfoEntityService);
        ReflectionTestUtils.setField(manager, "judgeEntityService", judgeEntityService);
        ReflectionTestUtils.setField(manager, "codeTemplateEntityService", codeTemplateEntityService);

        Contest contest = new Contest()
                .setId(1L)
                .setUid("host")
                .setStatus(Constants.Contest.STATUS_RUNNING.getCode())
                .setStartTime(new Date(System.currentTimeMillis() - 60_000L))
                .setEndTime(new Date(System.currentTimeMillis() + 60_000L));
        when(contestEntityService.getById(1L)).thenReturn(contest);
        when(contestProblemEntityService.getOne(any())).thenReturn(
                new ContestProblem().setId(100L).setCid(1L).setPid(10L).setDisplayId("A").setDisplayTitle("Secret Pass")
        );

        Problem problem = new Problem()
                .setId(10L)
                .setAuth(1)
                .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode())
                .setMaxPasses(3)
                .setSpjLanguage("C++")
                .setSpjCode("int main(){return 42;}")
                .setJudgeExtraFile("{\"testlib.h\":\"secret\"}");
        when(problemEntityService.getById(10L)).thenReturn(problem);
        when(problemTagEntityService.list(any())).thenReturn(Collections.emptyList());
        when(problemLanguageEntityService.list(any())).thenReturn(
                Collections.singletonList(new ProblemLanguage().setPid(10L).setLid(1L))
        );
        when(languageEntityService.listByIds(any())).thenReturn(
                Collections.singletonList(new Language().setId(1L).setName("C++").setSeq(1))
        );
        when(userInfoEntityService.getSuperAdminUidList()).thenReturn(new java.util.ArrayList<>());
        when(judgeEntityService.getContestProblemCount(anyLong(), anyLong(), anyLong(), any(), any(), anyList()))
                .thenReturn(new ProblemCountVO());
        when(codeTemplateEntityService.list(any())).thenReturn(Collections.emptyList());

        ProblemInfoVO vo = manager.getContestProblemDetails(1L, "A", false);
        assertNull(vo.getProblem().getSpjCode());
        assertNull(vo.getProblem().getSpjLanguage());
        assertNull(vo.getProblem().getJudgeExtraFile());
        assertEquals(Constants.JudgeMode.MULTI_PASS.getMode(), vo.getProblem().getJudgeMode());
        assertEquals(3, vo.getProblem().getMaxPasses());
    }

    @Test
    @SuppressWarnings("unchecked")
    void testJudgeRejectsMultiPassProblems() {
        JudgeManager judgeManager = new JudgeManager();
        JudgeValidator judgeValidator = mock(JudgeValidator.class);
        RedisTemplate<String, Object> redisTemplate = mock(RedisTemplate.class);
        ValueOperations<String, Object> valueOps = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOps);
        when(valueOps.increment(anyString(), anyLong())).thenReturn(1L);

        RedisUtils redisUtils = new RedisUtils();
        redisUtils.setRedisTemplate(redisTemplate);
        ProblemEntityService problemEntityService = mock(ProblemEntityService.class);

        ReflectionTestUtils.setField(judgeManager, "judgeValidator", judgeValidator);
        ReflectionTestUtils.setField(judgeManager, "redisUtils", redisUtils);
        ReflectionTestUtils.setField(judgeManager, "problemEntityService", problemEntityService);

        when(problemEntityService.getById(10L)).thenReturn(
                new Problem().setId(10L).setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode())
        );

        TestJudgeDTO dto = new TestJudgeDTO().setPid(10L).setCode("int main(){}").setLanguage("C++");
        StatusFailException ex = assertThrows(StatusFailException.class, () -> judgeManager.submitProblemTestJudge(dto));
        assertTrue(ex.getMessage().contains("Multi-Pass"));
    }

    @Test
    void downloadTestcaseHandlesMissingProblemAndBlocksNonAdminGroupMemberOnMultiPass() {
        TestCaseManager testCaseManager = new TestCaseManager();
        ProblemEntityService problemEntityService = mock(ProblemEntityService.class);
        GroupValidator groupValidator = mock(GroupValidator.class);
        ReflectionTestUtils.setField(testCaseManager, "problemEntityService", problemEntityService);
        ReflectionTestUtils.setField(testCaseManager, "groupValidator", groupValidator);

        when(problemEntityService.getById(99L)).thenReturn(null);
        assertThrows(StatusFailException.class, () -> testCaseManager.downloadTestcase(99L, null));

        Problem groupMultiPass = new Problem()
                .setId(20L)
                .setGid(5L)
                .setAuthor(null)
                .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode());
        when(problemEntityService.getById(20L)).thenReturn(groupMultiPass);
        when(groupValidator.isGroupAdmin("u-member", 5L)).thenReturn(false);

        assertThrows(StatusForbiddenException.class, () -> testCaseManager.downloadTestcase(20L, null));
    }

    @Test
    void groupCompileMultiPassRejectsMissingOrCrossGroupProblem() {
        GroupProblemManager manager = new GroupProblemManager();
        GroupEntityService groupEntityService = mock(GroupEntityService.class);
        ProblemEntityService problemEntityService = mock(ProblemEntityService.class);
        GroupValidator groupValidator = mock(GroupValidator.class);
        Dispatcher dispatcher = mock(Dispatcher.class);

        ReflectionTestUtils.setField(manager, "groupEntityService", groupEntityService);
        ReflectionTestUtils.setField(manager, "problemEntityService", problemEntityService);
        ReflectionTestUtils.setField(manager, "groupValidator", groupValidator);
        ReflectionTestUtils.setField(manager, "dispatcher", dispatcher);
        ReflectionTestUtils.setField(manager, "judgeToken", "test-token");

        when(groupEntityService.getById(5L)).thenReturn(new Group().setId(5L).setStatus(0));
        when(groupValidator.isGroupAdmin("u-member", 5L)).thenReturn(true);

        CompileDTO missingProblem = new CompileDTO();
        missingProblem.setPid(404L);
        missingProblem.setCode("int main(){return 42;}");
        missingProblem.setLanguage("C++");
        when(problemEntityService.getById(404L)).thenReturn(null);
        assertThrows(StatusNotFoundException.class, () -> manager.compileMultiPass(missingProblem, 5L));

        CompileDTO crossGroupProblem = new CompileDTO();
        crossGroupProblem.setPid(88L);
        crossGroupProblem.setCode("int main(){return 42;}");
        crossGroupProblem.setLanguage("C++");
        when(problemEntityService.getById(88L)).thenReturn(new Problem().setId(88L).setGid(99L));
        assertThrows(StatusForbiddenException.class, () -> manager.compileMultiPass(crossGroupProblem, 5L));

        CompileDTO publicProblem = new CompileDTO();
        publicProblem.setPid(77L);
        publicProblem.setCode("int main(){return 42;}");
        publicProblem.setLanguage("C++");
        when(problemEntityService.getById(77L)).thenReturn(new Problem().setId(77L).setGid(null));
        assertThrows(StatusForbiddenException.class, () -> manager.compileMultiPass(publicProblem, 5L));

        verifyNoInteractions(dispatcher);
    }

    @Test
    void groupCompileMultiPassPropagatesDispatchFailuresAndSucceedsWhenOk() {
        GroupProblemManager manager = new GroupProblemManager();
        GroupEntityService groupEntityService = mock(GroupEntityService.class);
        ProblemEntityService problemEntityService = mock(ProblemEntityService.class);
        GroupValidator groupValidator = mock(GroupValidator.class);
        Dispatcher dispatcher = mock(Dispatcher.class);

        ReflectionTestUtils.setField(manager, "groupEntityService", groupEntityService);
        ReflectionTestUtils.setField(manager, "problemEntityService", problemEntityService);
        ReflectionTestUtils.setField(manager, "groupValidator", groupValidator);
        ReflectionTestUtils.setField(manager, "dispatcher", dispatcher);
        ReflectionTestUtils.setField(manager, "judgeToken", "test-token");

        when(groupEntityService.getById(5L)).thenReturn(new Group().setId(5L).setStatus(0));
        when(groupValidator.isGroupAdmin("u-member", 5L)).thenReturn(true);
        when(problemEntityService.getById(20L)).thenReturn(new Problem().setId(20L).setGid(5L));

        CompileDTO dto = new CompileDTO();
        dto.setPid(20L);
        dto.setCode("int main(){return 42;}");
        dto.setLanguage("C++");

        when(dispatcher.dispatch(eq(Constants.TaskType.COMPILE_MULTI_PASS), any())).thenReturn(null);
        assertThrows(StatusFailException.class, () -> manager.compileMultiPass(dto, 5L));

        when(dispatcher.dispatch(eq(Constants.TaskType.COMPILE_MULTI_PASS), any()))
                .thenReturn(CommonResult.errorResponse("validator compile failed", ResultStatus.SYSTEM_ERROR));
        StatusFailException failEx = assertThrows(StatusFailException.class, () -> manager.compileMultiPass(dto, 5L));
        assertEquals("validator compile failed", failEx.getMessage());

        when(dispatcher.dispatch(eq(Constants.TaskType.COMPILE_MULTI_PASS), any()))
                .thenReturn(CommonResult.successResponse());
        assertDoesNotThrow(() -> manager.compileMultiPass(dto, 5L));
        assertEquals("test-token", dto.getToken());
    }

    @Test
    void problemValidatorSyncAndValidateJudgeModeRejectsMismatchAndUnifiesEmptyField() throws Exception {
        ProblemValidator validator = new ProblemValidator();

        ProblemDTO mismatch = new ProblemDTO()
                .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode())
                .setProblem(new Problem().setJudgeMode(Constants.JudgeMode.DEFAULT.getMode()));
        assertThrows(StatusFailException.class, () -> validator.syncAndValidateJudgeMode(mismatch));

        ProblemDTO dtoOnly = new ProblemDTO()
                .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode())
                .setProblem(new Problem().setJudgeMode(null));
        assertEquals(Constants.JudgeMode.MULTI_PASS.getMode(), validator.syncAndValidateJudgeMode(dtoOnly));
        assertEquals(Constants.JudgeMode.MULTI_PASS.getMode(), dtoOnly.getProblem().getJudgeMode());

        ProblemDTO problemOnly = new ProblemDTO()
                .setJudgeMode(null)
                .setProblem(new Problem().setJudgeMode(Constants.JudgeMode.DEFAULT.getMode()));
        assertEquals(Constants.JudgeMode.DEFAULT.getMode(), validator.syncAndValidateJudgeMode(problemOnly));
        assertEquals(Constants.JudgeMode.DEFAULT.getMode(), problemOnly.getJudgeMode());
    }

    @Test
    void problemEntityServiceUnifiesJudgeModeAcrossPersistenceAndTestcaseInit() {
        ProblemEntityServiceImpl service = new ProblemEntityServiceImpl();
        ProblemMapper problemMapper = mock(ProblemMapper.class);
        ProblemCaseEntityService problemCaseEntityService = mock(ProblemCaseEntityService.class);
        ProblemLanguageEntityService problemLanguageEntityService = mock(ProblemLanguageEntityService.class);
        ProblemTagEntityService problemTagEntityService = mock(ProblemTagEntityService.class);
        CodeTemplateEntityService codeTemplateEntityService = mock(CodeTemplateEntityService.class);
        ApplicationContext applicationContext = mock(ApplicationContext.class);
        ProblemEntityServiceImpl asyncDelegate = mock(ProblemEntityServiceImpl.class);

        ReflectionTestUtils.setField(service, "problemMapper", problemMapper);
        ReflectionTestUtils.setField(service, "problemCaseEntityService", problemCaseEntityService);
        ReflectionTestUtils.setField(service, "problemLanguageEntityService", problemLanguageEntityService);
        ReflectionTestUtils.setField(service, "problemTagEntityService", problemTagEntityService);
        ReflectionTestUtils.setField(service, "codeTemplateEntityService", codeTemplateEntityService);
        ReflectionTestUtils.setField(service, "applicationContext", applicationContext);

        when(applicationContext.getBean(ProblemEntityServiceImpl.class)).thenReturn(asyncDelegate);
        when(problemLanguageEntityService.saveOrUpdateBatch(anyList())).thenReturn(true);
        when(problemCaseEntityService.saveOrUpdateBatch(anyList())).thenReturn(true);
        when(problemMapper.selectCount(any())).thenReturn(0);
        when(problemMapper.insert(any())).thenAnswer(inv -> {
            Problem p = inv.getArgument(0);
            p.setId(101L);
            return 1;
        });

        // 1. Conflicting judgeMode between outer DTO and inner Problem must be rejected
        ProblemDTO mismatch = new ProblemDTO()
                .setJudgeMode(Constants.JudgeMode.DEFAULT.getMode())
                .setProblem(new Problem()
                        .setProblemId("P101")
                        .setType(Constants.Contest.TYPE_ACM.getCode())
                        .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode()))
                .setLanguages(Collections.emptyList())
                .setIsUploadTestCase(true)
                .setSamples(Collections.singletonList(new ProblemCase().setInput("1.in").setOutput("1.ans")));
        assertThrows(RuntimeException.class, () -> service.adminAddProblem(mismatch));

        // 2. When only problem.judgeMode="default" is set and dto.judgeMode is null, both persistence and testcase init must receive "default"
        ProblemDTO problemOnlyDefault = new ProblemDTO()
                .setJudgeMode(null)
                .setProblem(new Problem()
                        .setProblemId("P102")
                        .setType(Constants.Contest.TYPE_ACM.getCode())
                        .setJudgeMode(Constants.JudgeMode.DEFAULT.getMode())
                        .setIsMultiPassInteractive(true)
                        .setJudgeCaseMode(Constants.JudgeCaseMode.DEFAULT.getMode())
                        .setSpjCode("unused")
                        .setSpjLanguage("C++"))
                .setLanguages(Collections.emptyList())
                .setIsUploadTestCase(true)
                .setUploadTestcaseDir("/tmp/up_102")
                .setSamples(Collections.singletonList(new ProblemCase().setInput("1.in").setOutput("1.out")));

        assertTrue(service.adminAddProblem(problemOnlyDefault));
        assertEquals(Constants.JudgeMode.DEFAULT.getMode(), problemOnlyDefault.getProblem().getJudgeMode());
        assertEquals(Constants.JudgeMode.DEFAULT.getMode(), problemOnlyDefault.getJudgeMode());
        assertEquals(Boolean.FALSE, problemOnlyDefault.getProblem().getIsMultiPassInteractive());
        assertNull(problemOnlyDefault.getProblem().getSpjCode());
        assertNull(problemOnlyDefault.getProblem().getSpjLanguage());
        verify(asyncDelegate).initUploadTestCase(
                eq(Constants.JudgeMode.DEFAULT.getMode()),
                eq(Constants.JudgeCaseMode.DEFAULT.getMode()),
                anyString(),
                eq(101L),
                eq("/tmp/up_102"),
                anyList());

        // Changing the mode must refresh the version and testcase metadata even without a client hint.
        Problem savedProblem = new Problem().setId(101L)
                .setJudgeMode(Constants.JudgeMode.DEFAULT.getMode())
                .setCaseVersion("previous-version");
        ProblemDTO dtoOnlyMultiPassUpdate = new ProblemDTO()
                .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode())
                .setProblem(new Problem()
                        .setId(101L)
                        .setProblemId("P102")
                        .setIsRemote(false)
                        .setType(Constants.Contest.TYPE_ACM.getCode())
                        .setJudgeMode(null)
                        .setJudgeCaseMode(Constants.JudgeCaseMode.DEFAULT.getMode())
                        .setIsFileIO(false))
                .setLanguages(Collections.emptyList())
                .setTags(Collections.emptyList())
                .setCodeTemplates(Collections.emptyList())
                .setIsUploadTestCase(true)
                .setChangeModeCode(false)
                .setSamples(Collections.singletonList(new ProblemCase().setId(1L).setInput("1.in").setOutput("1.ans")));
        when(problemMapper.selectOne(any())).thenReturn(savedProblem);
        when(problemMapper.updateById(any())).thenReturn(1);
        when(problemTagEntityService.listByMap(any())).thenReturn(Collections.emptyList());
        when(problemLanguageEntityService.listByMap(any())).thenReturn(Collections.emptyList());
        when(codeTemplateEntityService.listByMap(any())).thenReturn(Collections.emptyList());
        when(problemCaseEntityService.listByMap(any())).thenReturn(
                Collections.singletonList(new ProblemCase().setId(1L).setInput("1.in").setOutput("1.ans")));

        assertTrue(service.adminUpdateProblem(dtoOnlyMultiPassUpdate));
        Problem updatedProblem = dtoOnlyMultiPassUpdate.getProblem();
        assertEquals(Constants.JudgeMode.MULTI_PASS.getMode(), updatedProblem.getJudgeMode());
        assertEquals(2, updatedProblem.getMaxPasses());
        assertEquals(Boolean.FALSE, updatedProblem.getIsMultiPassInteractive());
        String multiPassVersion = updatedProblem.getCaseVersion();
        assertNotEquals(savedProblem.getCaseVersion(), multiPassVersion);
        verify(asyncDelegate).initUploadTestCase(
                eq(Constants.JudgeMode.MULTI_PASS.getMode()),
                eq(Constants.JudgeCaseMode.DEFAULT.getMode()),
                eq(multiPassVersion),
                eq(101L),
                isNull(),
                anyList());

        savedProblem.setJudgeMode(updatedProblem.getJudgeMode()).setCaseVersion(multiPassVersion);
        dtoOnlyMultiPassUpdate.setSamples(Collections.emptyList());
        updatedProblem.setCaseVersion("stale-client-version");
        assertTrue(service.adminUpdateProblem(dtoOnlyMultiPassUpdate));
        assertEquals(multiPassVersion, updatedProblem.getCaseVersion());

        updatedProblem.setSpjCode("changed validator");
        assertTrue(service.adminUpdateProblem(dtoOnlyMultiPassUpdate));
        String newCodeVersion = updatedProblem.getCaseVersion();
        assertNotEquals(multiPassVersion, newCodeVersion);

        savedProblem.setSpjCode(updatedProblem.getSpjCode()).setCaseVersion(newCodeVersion);
        updatedProblem.setJudgeExtraFile("{\"helper.h\":\"updated\"}");
        assertTrue(service.adminUpdateProblem(dtoOnlyMultiPassUpdate));
        assertNotEquals(newCodeVersion, updatedProblem.getCaseVersion());
    }
}
