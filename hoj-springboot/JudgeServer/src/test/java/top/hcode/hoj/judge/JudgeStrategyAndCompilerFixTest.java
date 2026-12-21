package top.hcode.hoj.judge;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import top.hcode.hoj.common.CommonResult;
import top.hcode.hoj.common.ResultStatus;
import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.controller.JudgeController;
import top.hcode.hoj.judge.entity.JudgeGlobalDTO;
import top.hcode.hoj.judge.entity.LanguageConfig;
import top.hcode.hoj.judge.task.MultiPassJudge;
import top.hcode.hoj.pojo.dto.CompileDTO;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.service.JudgeService;
import top.hcode.hoj.util.Constants;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class JudgeStrategyAndCompilerFixTest {

    @Test
    public void extraProgramCompileLockIsSharedByPidAndDistinctAcrossProblems() {
        Object firstLock = Compiler.getExtraProgramCompileLock(101L);
        Object secondLock = Compiler.getExtraProgramCompileLock(101L);
        Object otherProblemLock = Compiler.getExtraProgramCompileLock(102L);

        assertNotNull(firstLock);
        assertSame(firstLock, secondLock);
        assertNotSame(firstLock, otherProblemLock);

        Object nullLock1 = Compiler.getExtraProgramCompileLock(null);
        Object nullLock2 = Compiler.getExtraProgramCompileLock(null);
        assertNotNull(nullLock1);
        assertNotSame(nullLock1, nullLock2);
    }

    @Test
    public void multiPassValidatorDirBindsToPidAndSanitizedVersion() {
        String base = Constants.JudgeDir.MULTI_PASS_WORKPLACE_DIR.getContent() + File.separator + "101" + File.separator;
        String v1Dir = Compiler.getMultiPassValidatorDir(101L, "1733200000001");
        String v2Dir = Compiler.getMultiPassValidatorDir(101L, "1733200000002");

        assertEquals(base + "1733200000001", v1Dir);
        assertEquals(base + "1733200000002", v2Dir);
        assertNotEquals(v1Dir, v2Dir);

        assertEquals(base + "default", Compiler.getMultiPassValidatorDir(101L, null));
        assertEquals(base + "default", Compiler.getMultiPassValidatorDir(101L, ""));

        String traversalDir = Compiler.getMultiPassValidatorDir(101L, "../../etc/passwd");
        assertTrue(traversalDir.startsWith(base));
        String versionSegment = traversalDir.substring(base.length());
        assertFalse(versionSegment.contains(".."));
        assertFalse(versionSegment.contains("/"));
        assertFalse(versionSegment.contains("\\"));
        assertNotEquals(Compiler.getMultiPassValidatorDir(101L, "a/b"),
                Compiler.getMultiPassValidatorDir(101L, "a:b"));
    }

    @Test
    public void judgeRunWiresVersionBoundValidatorPathIntoJudgeGlobalDto() throws Exception {
        JudgeRun judgeRun = new JudgeRun();
        LanguageConfigLoader loader = mock(LanguageConfigLoader.class);
        MultiPassJudge multiPassJudge = mock(MultiPassJudge.class);

        ReflectionTestUtils.setField(judgeRun, "languageConfigLoader", loader);
        ReflectionTestUtils.setField(judgeRun, "multiPassJudge", multiPassJudge);

        LanguageConfig userCfg = new LanguageConfig();
        userCfg.setExeName("main");
        userCfg.setRunCommand("/w/main");

        LanguageConfig mpCfg = new LanguageConfig();
        mpCfg.setExeName("validator");
        mpCfg.setRunCommand("/w/validator");

        when(loader.getLanguageConfigByName("C++")).thenReturn(userCfg);
        when(loader.getLanguageConfigByName("MULTIPASS-C++")).thenReturn(mpCfg);

        when(multiPassJudge.judge(any(), any())).thenReturn(new JSONObject().set("status", 0).set("time", 10L).set("memory", 1024L));

        Problem problem = new Problem()
                .setId(55L)
                .setProblemId("P55")
                .setType(Constants.Contest.TYPE_ACM.getCode())
                .setTimeLimit(1000)
                .setMemoryLimit(256)
                .setStackLimit(128)
                .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode())
                .setSpjLanguage("C++")
                .setCaseVersion("1733200009999")
                .setMaxPasses(3)
                .setIsRemoveEndBlank(true)
                .setIsFileIO(false);

        JSONObject testCasesInfo = new JSONObject();
        testCasesInfo.set("testCases", new JSONArray().put(new JSONObject()
                .set("caseId", 1L)
                .set("inputName", "1.in")
                .set("outputName", "1.ans")
                .set("outputSize", 16L)
                .set("score", 100)
                .set("groupNum", 1)));

        judgeRun.judgeAllCase(777L, problem, "C++", "/judge/test_case/problem_55", testCasesInfo,
                "u_file_1", null, false, Constants.JudgeCaseMode.DEFAULT.getMode());

        ArgumentCaptor<JudgeGlobalDTO> dtoCaptor = ArgumentCaptor.forClass(JudgeGlobalDTO.class);
        verify(multiPassJudge).judge(any(), dtoCaptor.capture());

        String expectedValidatorPath = Compiler.getMultiPassValidatorDir(55L, "1733200009999")
                + File.separator + "validator";
        assertEquals(expectedValidatorPath, dtoCaptor.getValue().getMultiPassValidatorPath());
    }

    @Test
    public void checkOrCompileExtraProgramThrowsSystemErrorOnUnsupportedMultiPassLanguage() throws Exception {
        JudgeStrategy judgeStrategy = new JudgeStrategy();
        LanguageConfigLoader languageConfigLoader = mock(LanguageConfigLoader.class);
        ReflectionTestUtils.setField(judgeStrategy, "languageConfigLoader", languageConfigLoader);
        when(languageConfigLoader.getLanguageConfigByName("MULTIPASS-Python")).thenReturn(null);

        Problem problem = new Problem()
                .setId(101L)
                .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode())
                .setSpjLanguage("Python")
                .setSpjCode("print(42)");

        Method method = JudgeStrategy.class.getDeclaredMethod("checkOrCompileExtraProgram", Problem.class);
        method.setAccessible(true);

        InvocationTargetException ex = assertThrows(InvocationTargetException.class,
                () -> method.invoke(judgeStrategy, problem));
        assertTrue(ex.getCause() instanceof SystemError);
        SystemError systemError = (SystemError) ex.getCause();
        assertEquals("Unsupported multi-pass validator language:Python", systemError.getMessage());
        assertEquals("Unsupported multi-pass validator language:Python", systemError.getStderr());
    }

    @Test
    public void judgeControllerCompileMultiPassReturnsSystemErrorOnUnsupportedLanguage() throws Exception {
        JudgeController controller = new JudgeController();
        JudgeService judgeService = mock(JudgeService.class);
        ReflectionTestUtils.setField(controller, "judgeService", judgeService);
        ReflectionTestUtils.setField(controller, "judgeToken", "tok");

        String msg = "Unsupported multi-pass validator language:Python";
        doThrow(new SystemError(msg, msg, msg)).when(judgeService)
                .compileMultiPass(any(), any(), any(), any());

        CompileDTO dto = new CompileDTO();
        dto.setToken("tok");
        dto.setCode("print(42)");
        dto.setLanguage("Python");
        dto.setPid(101L);

        CommonResult<Void> result = controller.compileMultiPass(dto);
        assertEquals(ResultStatus.SYSTEM_ERROR.getStatus(), result.getStatus());
        assertEquals(msg, result.getMsg());
    }

    @Test
    public void cleanupOldMultiPassValidatorDirsRetainsCurrentAndLatestVersions() throws Exception {
        File problemDir = Files.createTempDirectory("mp-cleanup-test").toFile();
        try {
            File v1 = new File(problemDir, "v1");
            File v2 = new File(problemDir, "v2");
            File v3 = new File(problemDir, "v3");
            File v4 = new File(problemDir, "v4");
            File current = new File(problemDir, "v5");
            File[] dirs = new File[]{v1, v2, v3, v4, current};
            long baseTime = 1_700_000_000_000L;
            for (int i = 0; i < dirs.length; i++) {
                assertTrue(dirs[i].mkdirs());
                File marker = new File(dirs[i], "validator");
                assertTrue(marker.createNewFile());
                assertTrue(dirs[i].setLastModified(baseTime + i * 10_000L));
            }
            // 即使 current 的 mtime 较旧也必须保留
            assertTrue(current.setLastModified(baseTime - 10_000L));

            JudgeStrategy.cleanupOldMultiPassValidatorDirs(current);

            assertTrue(current.exists());
            assertTrue(v4.exists());
            assertTrue(v3.exists());
            assertFalse(v2.exists());
            assertFalse(v1.exists());
        } finally {
            cn.hutool.core.io.FileUtil.del(problemDir);
        }
    }

    @Test
    public void pinnedMultiPassValidatorSurvivesConcurrentUpdatesAndIsCleanedAfterRelease() throws Exception {
        File problemDir = Files.createTempDirectory("mp-concurrent-pin-test").toFile();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Long pid = 9001L;
        try {
            long baseTime = 1_700_000_000_000L;
            File v1 = createFakeValidatorDir(problemDir, "v1", baseTime);

            AtomicReference<File> pinA = new AtomicReference<>();
            AtomicReference<File> pinB = new AtomicReference<>();
            CountDownLatch bothPinned = new CountDownLatch(2);
            CountDownLatch allowARelease = new CountDownLatch(1);
            CountDownLatch aReleased = new CountDownLatch(1);
            CountDownLatch allowBRelease = new CountDownLatch(1);

            // 提交 S1a 先编译并锁定 v1
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v1, pinA);
            assertEquals(v1, pinA.get());

            // 提交 S1b 通过缓存命中并发锁定同一个 v1
            boolean pinnedExisting = JudgeStrategy.tryPinExistingMultiPassValidatorDir(
                    pid, v1, new File(v1, "validator").getPath(), new File(v1, "version").getPath(), "v1", pinB);
            assertTrue(pinnedExisting);
            assertEquals(v1, pinB.get());

            Future<Boolean> subA = pool.submit(() -> {
                bothPinned.countDown();
                assertTrue(allowARelease.await(10, TimeUnit.SECONDS));
                boolean stillReadableBeforeRelease = new File(v1, "validator").isFile();
                JudgeStrategy.releaseMultiPassValidatorDir(pid, pinA.get());
                aReleased.countDown();
                return stillReadableBeforeRelease;
            });

            Future<Boolean> subB = pool.submit(() -> {
                bothPinned.countDown();
                assertTrue(allowBRelease.await(10, TimeUnit.SECONDS));
                boolean stillReadableBeforeRelease = new File(v1, "validator").isFile();
                JudgeStrategy.releaseMultiPassValidatorDir(pid, pinB.get());
                return stillReadableBeforeRelease;
            });

            assertTrue(bothPinned.await(5, TimeUnit.SECONDS));

            // 模拟同一道题在 S1a/S1b 运行期间连续更新并编译 4 个新版本（v2..v5）
            File v2 = createFakeValidatorDir(problemDir, "v2", baseTime + 10_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v2, null);
            File v3 = createFakeValidatorDir(problemDir, "v3", baseTime + 20_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v3, null);
            File v4 = createFakeValidatorDir(problemDir, "v4", baseTime + 30_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v4, null);
            File v5 = createFakeValidatorDir(problemDir, "v5", baseTime + 40_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v5, null);

            // 运行中的旧版本 v1 必须存活，未被引用的旧版本 v2 已被清理，最新 3 版 v3..v5 保留
            assertTrue(new File(v1, "validator").isFile(), "In-use v1 validator must not be deleted");
            assertFalse(v2.exists(), "Unreferenced stale v2 should be cleaned up");
            assertTrue(v3.exists());
            assertTrue(v4.exists());
            assertTrue(v5.exists());

            // 释放第一个引用后，第二个提交仍在运行，v1 仍需保留
            allowARelease.countDown();
            assertTrue(aReleased.await(5, TimeUnit.SECONDS));
            assertTrue(subA.get(5, TimeUnit.SECONDS));
            assertTrue(new File(v1, "validator").isFile(), "v1 must stay alive while another submission still uses it");

            // 最后一个使用 v1 的提交结束后，v1 应立即被回收，仅保留最新 3 个版本
            allowBRelease.countDown();
            assertTrue(subB.get(5, TimeUnit.SECONDS));
            assertFalse(v1.exists(), "Stale v1 should be cleaned up once all active submissions finish");
            assertTrue(v3.exists());
            assertTrue(v4.exists());
            assertTrue(v5.exists());
        } finally {
            pool.shutdownNow();
            cn.hutool.core.io.FileUtil.del(problemDir);
        }
    }

    @Test
    public void parallelBatchFailureRetainsValidatorForRunningCaseUntilItExits() throws Exception {
        File problemDir = Files.createTempDirectory("mp-batch-failure-pin-test").toFile();
        ExecutorService pool = Executors.newFixedThreadPool(2);
        Long pid = 9002L;
        try {
            long baseTime = 1_700_000_000_000L;
            File v1 = createFakeValidatorDir(problemDir, "v1", baseTime);
            File v1Validator = new File(v1, "validator");

            AtomicReference<File> outerPin = new AtomicReference<>();
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v1, outerPin);

            CountDownLatch aAndBStarted = new CountDownLatch(2);
            CountDownLatch allowBToContinuePass2 = new CountDownLatch(1);
            AtomicBoolean bSawValidatorAliveOnPass2 = new AtomicBoolean(false);

            LanguageConfigLoader loader = mock(LanguageConfigLoader.class);
            MultiPassJudge multiPassJudge = mock(MultiPassJudge.class);

            LanguageConfig userCfg = new LanguageConfig();
            userCfg.setExeName("main");
            userCfg.setRunCommand("/w/main");

            LanguageConfig mpCfg = new LanguageConfig();
            mpCfg.setExeName("validator");
            mpCfg.setRunCommand("/w/validator");

            when(loader.getLanguageConfigByName("C++")).thenReturn(userCfg);
            when(loader.getLanguageConfigByName("MULTIPASS-C++")).thenReturn(mpCfg);

            when(multiPassJudge.judge(any(), any())).thenAnswer(invocation -> {
                top.hcode.hoj.judge.entity.JudgeDTO caseDto = invocation.getArgument(0);
                int num = caseDto.getTestCaseNum();
                if (num == 1) {
                    // Case A 与 Case B 并行启动后抛异常，使批处理提前退出
                    aAndBStarted.countDown();
                    assertTrue(aAndBStarted.await(5, TimeUnit.SECONDS));
                    throw new RuntimeException("Case A simulated failure");
                }
                if (num == 2) {
                    // Case B 保持运行，模拟正在等待并继续下一轮评测
                    aAndBStarted.countDown();
                    assertTrue(allowBToContinuePass2.await(10, TimeUnit.SECONDS));
                    bSawValidatorAliveOnPass2.set(v1Validator.isFile());
                    return new JSONObject().set("status", 0).set("time", 10L).set("memory", 1024L);
                }
                // Case C 排在 2 线程池队列中，A 抛异常后会被取消或完成后释放引用，均不应泄漏目录引用
                return new JSONObject().set("status", 0).set("time", 10L).set("memory", 1024L);
            });

            JudgeRun judgeRun = new JudgeRun() {
                @Override
                String resolveMultiPassValidatorPath(Problem problem, LanguageConfig multiPassConfig) {
                    return v1Validator.getAbsolutePath();
                }

                @Override
                ExecutorService getExecutorService() {
                    return pool;
                }
            };
            ReflectionTestUtils.setField(judgeRun, "languageConfigLoader", loader);
            ReflectionTestUtils.setField(judgeRun, "multiPassJudge", multiPassJudge);

            Problem problem = new Problem()
                    .setId(pid)
                    .setProblemId("P9002")
                    .setType(Constants.Contest.TYPE_OI.getCode())
                    .setTimeLimit(1000)
                    .setMemoryLimit(256)
                    .setStackLimit(128)
                    .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode())
                    .setSpjLanguage("C++")
                    .setCaseVersion("v1")
                    .setMaxPasses(3)
                    .setIsRemoveEndBlank(true)
                    .setIsFileIO(false);

            JSONArray cases = new JSONArray();
            for (int i = 1; i <= 3; i++) {
                cases.put(new JSONObject()
                        .set("caseId", (long) i)
                        .set("inputName", i + ".in")
                        .set("outputName", i + ".ans")
                        .set("outputSize", 16L)
                        .set("score", 50)
                        .set("groupNum", 1));
            }
            JSONObject testCasesInfo = new JSONObject().set("testCases", cases);

            // 模拟 JudgeStrategy.judge：A 抛异常导致 judgeAllCase 提前退出，外层 finally 立即释放提交级引用
            ExecutionException ex = assertThrows(ExecutionException.class, () -> {
                try {
                    judgeRun.judgeAllCase(888L, problem, "C++", "/judge/test_case/problem_9002", testCasesInfo,
                            "u_file_parallel", null, false, Constants.JudgeCaseMode.DEFAULT.getMode());
                } finally {
                    JudgeStrategy.releaseMultiPassValidatorDir(pid, outerPin.get());
                }
            });
            assertTrue(ex.getCause().getMessage().contains("Case A simulated failure"));

            // 此时外层提交已退出且释放外层引用，但 Case B 仍在运行；连续更新并编译 v2..v5 触发旧版本清理
            File v2 = createFakeValidatorDir(problemDir, "v2", baseTime + 10_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v2, null);
            File v3 = createFakeValidatorDir(problemDir, "v3", baseTime + 20_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v3, null);
            File v4 = createFakeValidatorDir(problemDir, "v4", baseTime + 30_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v4, null);
            File v5 = createFakeValidatorDir(problemDir, "v5", baseTime + 40_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v5, null);

            // B 尚未结束前，v1 目录及校验器仍须存在；未被引用的 v2 已被清理
            assertTrue(v1Validator.isFile(), "v1 validator must stay alive while Case B is still running");
            assertFalse(v2.exists(), "Unreferenced stale v2 should be cleaned up");
            assertTrue(v3.exists());
            assertTrue(v4.exists());
            assertTrue(v5.exists());

            // 放行 Case B 完成后续轮次，等待线程池内已启动任务彻底退出其 finally
            allowBToContinuePass2.countDown();
            pool.shutdown();
            assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS), "Running Case B did not terminate in time");

            assertTrue(bSawValidatorAliveOnPass2.get(), "Case B must still see v1/validator during subsequent pass");
            assertFalse(v1.exists(), "Stale v1 should be reclaimed once Case B exits (no reference leak from A/B/C)");
            assertTrue(v3.exists());
            assertTrue(v4.exists());
            assertTrue(v5.exists());
        } finally {
            pool.shutdownNow();
            cn.hutool.core.io.FileUtil.del(problemDir);
        }
    }

    @Test
    public void malformedLaterTestCaseDoesNotRunTasksOrLeakValidatorPin() throws Exception {
        File problemDir = Files.createTempDirectory("mp-malformed-case-pin-test").toFile();
        ExecutorService pool = mock(ExecutorService.class);
        Long pid = 9003L;
        try {
            long baseTime = 1_700_000_000_000L;
            File v1 = createFakeValidatorDir(problemDir, "v1", baseTime);
            File v1Validator = new File(v1, "validator");

            AtomicReference<File> outerPin = new AtomicReference<>();
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v1, outerPin);

            LanguageConfigLoader loader = mock(LanguageConfigLoader.class);
            MultiPassJudge multiPassJudge = mock(MultiPassJudge.class);

            LanguageConfig userCfg = new LanguageConfig();
            userCfg.setExeName("main");
            userCfg.setRunCommand("/w/main");

            LanguageConfig mpCfg = new LanguageConfig();
            mpCfg.setExeName("validator");
            mpCfg.setRunCommand("/w/validator");

            when(loader.getLanguageConfigByName("C++")).thenReturn(userCfg);
            when(loader.getLanguageConfigByName("MULTIPASS-C++")).thenReturn(mpCfg);

            JudgeRun judgeRun = new JudgeRun() {
                @Override
                String resolveMultiPassValidatorPath(Problem problem, LanguageConfig multiPassConfig) {
                    return v1Validator.getAbsolutePath();
                }

                @Override
                ExecutorService getExecutorService() {
                    return pool;
                }
            };
            ReflectionTestUtils.setField(judgeRun, "languageConfigLoader", loader);
            ReflectionTestUtils.setField(judgeRun, "multiPassJudge", multiPassJudge);

            Problem problem = new Problem()
                    .setId(pid)
                    .setProblemId("P9003")
                    .setType(Constants.Contest.TYPE_OI.getCode())
                    .setTimeLimit(1000)
                    .setMemoryLimit(256)
                    .setStackLimit(128)
                    .setJudgeMode(Constants.JudgeMode.MULTI_PASS.getMode())
                    .setSpjLanguage("C++")
                    .setCaseVersion("v1")
                    .setMaxPasses(3)
                    .setIsRemoveEndBlank(true)
                    .setIsFileIO(false);

            // 第 1 条测试点正常，第 2 条测试点格式错误导致任务列表组装阶段抛异常
            JSONArray cases = new JSONArray();
            cases.put(new JSONObject()
                    .set("caseId", 1L)
                    .set("inputName", "1.in")
                    .set("outputName", "1.ans")
                    .set("outputSize", 16L)
                    .set("score", 50)
                    .set("groupNum", 1));
            cases.put("malformed-testcase-entry");
            JSONObject testCasesInfo = new JSONObject().set("testCases", cases);

            assertThrows(ClassCastException.class, () -> {
                try {
                    judgeRun.judgeAllCase(889L, problem, "C++", "/judge/test_case/problem_9003", testCasesInfo,
                            "u_file_malformed", null, false, Constants.JudgeCaseMode.DEFAULT.getMode());
                } finally {
                    JudgeStrategy.releaseMultiPassValidatorDir(pid, outerPin.get());
                }
            });

            // 确认没有任何任务提交或运行
            verifyNoInteractions(pool);
            verifyNoInteractions(multiPassJudge);

            // 连续更新并编译到 v5，验证 v1 没有任何泄漏引用并能被正常回收
            File v2 = createFakeValidatorDir(problemDir, "v2", baseTime + 10_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v2, null);
            File v3 = createFakeValidatorDir(problemDir, "v3", baseTime + 20_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v3, null);
            File v4 = createFakeValidatorDir(problemDir, "v4", baseTime + 30_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v4, null);
            File v5 = createFakeValidatorDir(problemDir, "v5", baseTime + 40_000L);
            JudgeStrategy.pinCompiledMultiPassValidatorDir(pid, v5, null);

            assertFalse(v1.exists(), "v1 must be reclaimed when task assembly failed before submission");
            assertFalse(v2.exists());
            assertTrue(v3.exists());
            assertTrue(v4.exists());
            assertTrue(v5.exists());
        } finally {
            cn.hutool.core.io.FileUtil.del(problemDir);
        }
    }

    private File createFakeValidatorDir(File problemDir, String version, long lastModified) throws Exception {
        File dir = new File(problemDir, version);
        assertTrue(dir.mkdirs());
        File exe = new File(dir, "validator");
        assertTrue(exe.createNewFile());
        File ver = new File(dir, "version");
        Files.write(ver.toPath(), version.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        assertTrue(dir.setLastModified(lastModified));
        return dir;
    }
}
