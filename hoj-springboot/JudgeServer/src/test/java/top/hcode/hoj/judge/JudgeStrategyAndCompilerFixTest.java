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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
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
