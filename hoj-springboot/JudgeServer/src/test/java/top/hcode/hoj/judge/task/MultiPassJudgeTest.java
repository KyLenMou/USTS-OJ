package top.hcode.hoj.judge.task;

import cn.hutool.core.io.FileUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import org.junit.jupiter.api.Test;
import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.judge.SandboxRun;
import top.hcode.hoj.judge.entity.JudgeDTO;
import top.hcode.hoj.judge.entity.JudgeGlobalDTO;
import top.hcode.hoj.judge.entity.LanguageConfig;
import top.hcode.hoj.util.Constants;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * MultiPassJudge 7 项核心单元测试（符合 ICPC / DOMjudge Multi-Pass 标准）
 */
public class MultiPassJudgeTest {

    private JudgeDTO createJudgeDTO() {
        return JudgeDTO.builder()
                .testCaseNum(1)
                .testCaseInputPath("/judge/test_case/problem_1001/1.in")
                .testCaseOutputPath("/judge/test_case/problem_1001/1.ans")
                .maxOutputSize(64 * 1024 * 1024L)
                .build();
    }

    private JudgeGlobalDTO createJudgeGlobalDTO(int maxPasses) {
        LanguageConfig userRunConfig = new LanguageConfig();
        userRunConfig.setExeName("main");
        userRunConfig.setRunCommand("/w/main");
        userRunConfig.setRunEnvs(Collections.singletonList("PATH=/usr/bin:/bin"));

        LanguageConfig validatorConfig = new LanguageConfig();
        validatorConfig.setExeName("validator");
        validatorConfig.setRunCommand("/w/validator");
        validatorConfig.setRunEnvs(Collections.singletonList("PATH=/usr/bin:/bin"));

        return JudgeGlobalDTO.builder()
                .problemId(1001L)
                .judgeMode(Constants.JudgeMode.MULTI_PASS)
                .userFileId("compiled_user_exe")
                .testTime(1200L)
                .maxTime(1000L)
                .maxMemory(256L)
                .maxStack(128)
                .runConfig(userRunConfig)
                .multiPassRunConfig(validatorConfig)
                .maxPasses(maxPasses)
                .build();
    }

    private JSONArray userResult(String originalStatus, int exitStatus, long timeMs, long memoryKb, String stdoutFileId) {
        JSONObject obj = new JSONObject();
        obj.set("originalStatus", originalStatus);
        obj.set("status", SandboxRun.RESULT_MAP_STATUS.get(originalStatus));
        obj.set("exitStatus", exitStatus);
        obj.set("time", timeMs * 1_000_000L);
        obj.set("memory", memoryKb * 1024L);
        obj.set("files", new JSONObject().set("stderr", ""));
        JSONObject fileIds = new JSONObject();
        if (stdoutFileId != null) {
            fileIds.set("stdout", stdoutFileId);
        }
        obj.set("fileIds", fileIds);
        return new JSONArray().put(obj);
    }

    private JSONArray validatorResult(String originalStatus, int exitStatus, String nextPassInId, String feedbackOutId, String judgeMsg, String stderr) {
        return validatorResult(originalStatus, exitStatus, nextPassInId, feedbackOutId, judgeMsg, null, stderr);
    }

    private JSONArray validatorResult(String originalStatus, int exitStatus, String nextPassInId, String feedbackOutId,
                                      String judgeMsg, String teamMsg, String stderr) {
        JSONObject obj = new JSONObject();
        obj.set("originalStatus", originalStatus);
        obj.set("status", SandboxRun.RESULT_MAP_STATUS.get(originalStatus));
        obj.set("exitStatus", exitStatus);
        JSONObject files = new JSONObject();
        if (judgeMsg != null) {
            files.set("judgemessage.txt", judgeMsg);
        }
        if (teamMsg != null) {
            files.set("teammessage.txt", teamMsg);
        }
        if (stderr != null) {
            files.set("stderr", stderr);
        }
        obj.set("files", files);
        JSONObject fileIds = new JSONObject();
        if (nextPassInId != null) {
            fileIds.set("nextpass.in", nextPassInId);
        }
        if (feedbackOutId != null) {
            fileIds.set("feedback_out.tar", feedbackOutId);
        }
        obj.set("fileIds", fileIds);
        return new JSONArray().put(obj);
    }

    /**
     * 场景 1：标准 2 轮 Run-Twice（AC 与 WA），并验证裁判专用反馈与 stderr 不泄露到选手结果
     */
    @Test
    public void test1_standardRunTwiceAcAndWa() throws SystemError {
        // 1A: AC with judge-only message & stderr (must NOT leak to errMsg)
        RecordingSandboxClient acClient = new RecordingSandboxClient();
        acClient.enqueueUser(userResult("Accepted", 0, 120, 4096, "u_out_1"));
        acClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "next_1", "fb_1", null, null));
        acClient.enqueueUser(userResult("Accepted", 0, 250, 8192, "u_out_2"));
        acClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, null, "fb_2", "all good (secret ans=42)", null, "validator debug stderr"));

        JudgeGlobalDTO versionedDto = createJudgeGlobalDTO(2);
        versionedDto.setMultiPassValidatorPath("/judge/multi_pass/1001/1733200001/validator");

        MultiPassJudge judge = new MultiPassJudge(acClient);
        JSONObject acRes = judge.judge(createJudgeDTO(), versionedDto);

        assertEquals(Constants.Judge.STATUS_ACCEPTED.getStatus(), acRes.getInt("status"));
        assertNull(acRes.getStr("errMsg"));
        assertEquals(250L, acRes.getLong("time"));
        assertEquals(8192L, acRes.getLong("memory"));
        assertEquals(2, acClient.userCalls);
        assertEquals(2, acClient.validatorCalls);
        assertNull(acClient.userNextPassInArgs.get(0));
        assertEquals("next_1", acClient.userNextPassInArgs.get(1));
        assertEquals("/judge/multi_pass/1001/1733200001/validator", acClient.validatorExeSrcArgs.get(0));
        assertEquals("/judge/multi_pass/1001/1733200001/validator", acClient.validatorExeSrcArgs.get(1));

        // 1B: WA on Pass 2 with judgemessage.txt + stderr, no teammessage.txt (must NOT leak answer/stderr)
        RecordingSandboxClient waClient = new RecordingSandboxClient();
        waClient.enqueueUser(userResult("Accepted", 0, 100, 4096, "wa_u_1"));
        waClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "wa_next_1", "wa_fb_1", null, null));
        waClient.enqueueUser(userResult("Accepted", 0, 180, 6144, "wa_u_2"));
        waClient.enqueueValidator(validatorResult("Nonzero Exit Status", 43, null, "wa_fb_2",
                "Decoded array mismatch at index 3: expected 99 got 10", null, "stderr hidden case detail"));

        MultiPassJudge waJudge = new MultiPassJudge(waClient);
        JSONObject waRes = waJudge.judge(createJudgeDTO(), createJudgeGlobalDTO(2));

        assertEquals(Constants.Judge.STATUS_WRONG_ANSWER.getStatus(), waRes.getInt("status"));
        assertEquals("[Pass 2] Wrong Answer", waRes.getStr("errMsg"));
        assertFalse(waRes.getStr("errMsg").contains("expected 99"));
        assertFalse(waRes.getStr("errMsg").contains("hidden case detail"));

        // 1C: WA with explicit contestant-facing teammessage.txt surfaces ONLY teammessage.txt
        RecordingSandboxClient teamWaClient = new RecordingSandboxClient();
        teamWaClient.enqueueUser(userResult("Accepted", 0, 100, 4096, "twa_u_1"));
        teamWaClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "twa_next_1", "twa_fb_1", null, null));
        teamWaClient.enqueueUser(userResult("Accepted", 0, 150, 4096, "twa_u_2"));
        teamWaClient.enqueueValidator(validatorResult("Nonzero Exit Status", 43, null, "twa_fb_2",
                "SECRET_EXPECTED=123", "Invalid permutation size", "SECRET_TRACE"));

        JSONObject teamWaRes = new MultiPassJudge(teamWaClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2));
        assertEquals(Constants.Judge.STATUS_WRONG_ANSWER.getStatus(), teamWaRes.getInt("status"));
        assertEquals("[Pass 2] Invalid permutation size", teamWaRes.getStr("errMsg"));
        assertFalse(teamWaRes.getStr("errMsg").contains("SECRET_EXPECTED"));
        assertFalse(teamWaRes.getStr("errMsg").contains("SECRET_TRACE"));
    }

    /**
     * 场景 2：动态 3 轮 Multi-Pass，持续透传 feedback_out.tar -> feedback_in.tar，第 3 轮判 AC
     */
    @Test
    public void test2_dynamicThreePassFeedbackPropagation() throws SystemError {
        RecordingSandboxClient client = new RecordingSandboxClient();
        client.enqueueUser(userResult("Accepted", 0, 100, 3000, "u1"));
        client.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "next1", "fb1", null, null));
        client.enqueueUser(userResult("Accepted", 0, 200, 5000, "u2"));
        client.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "next2", "fb2", null, null));
        client.enqueueUser(userResult("Accepted", 0, 150, 4000, "u3"));
        client.enqueueValidator(validatorResult("Nonzero Exit Status", 42, null, "fb3", "3-pass AC", "Completed in 3 passes", null));

        MultiPassJudge judge = new MultiPassJudge(client);
        JSONObject res = judge.judge(createJudgeDTO(), createJudgeGlobalDTO(5));

        assertEquals(Constants.Judge.STATUS_ACCEPTED.getStatus(), res.getInt("status"));
        assertEquals("[Pass 3] Completed in 3 passes", res.getStr("errMsg"));
        assertEquals(3, client.userCalls);
        assertEquals(3, client.validatorCalls);
        assertNull(client.validatorFeedbackInArgs.get(0));
        assertEquals("fb1", client.validatorFeedbackInArgs.get(1));
        assertEquals("fb2", client.validatorFeedbackInArgs.get(2));
        assertEquals(200L, res.getLong("time"));
        assertEquals(5000L, res.getLong("memory"));
    }

    /**
     * 场景 3：nextpass.in 清理回归与 MP_WRAPPER_SCRIPT 断言
     */
    @Test
    public void test3_nextPassInCleanupRegressionAndWrapperScript() throws SystemError {
        int rmIdx = SandboxRun.MP_WRAPPER_SCRIPT.indexOf("rm -f /w/feedback/nextpass.in");
        int execIdx = SandboxRun.MP_WRAPPER_SCRIPT.indexOf("\"$1\" \"$2\" \"$3\" /w/feedback/ < \"$4\"");
        assertTrue(rmIdx > 0, "MP_WRAPPER_SCRIPT must contain rm -f /w/feedback/nextpass.in");
        assertTrue(execIdx > rmIdx, "rm -f /w/feedback/nextpass.in must execute before validator invocation");
        assertTrue(SandboxRun.MP_WRAPPER_SCRIPT.contains("teammessage.txt"),
                "MP_WRAPPER_SCRIPT must export teammessage.txt if present");
        assertFalse(SandboxRun.MP_WRAPPER_SCRIPT.contains("rm -f /w/feedback/judgemessage.txt"),
                "MP_WRAPPER_SCRIPT must preserve judgemessage.txt across passes per ICPC 2025-09 spec");

        RecordingSandboxClient client = new RecordingSandboxClient();
        client.enqueueUser(userResult("Accepted", 0, 50, 2048, "u1"));
        client.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "next1", "fb1", null, null));
        client.enqueueUser(userResult("Accepted", 0, 60, 2048, "u2"));
        client.enqueueValidator(validatorResult("Nonzero Exit Status", 42, null, "fb2", null, null));

        MultiPassJudge judge = new MultiPassJudge(client);
        JSONObject res = judge.judge(createJudgeDTO(), createJudgeGlobalDTO(4));

        assertEquals(Constants.Judge.STATUS_ACCEPTED.getStatus(), res.getInt("status"));
        assertEquals(2, client.validatorCalls);
    }

    /**
     * 场景 4：超出 max_passes 上限判 STATUS_SYSTEM_ERROR
     */
    @Test
    public void test4_exceedMaxPassesReturnsSystemError() throws SystemError {
        RecordingSandboxClient client = new RecordingSandboxClient();
        client.enqueueUser(userResult("Accepted", 0, 80, 4096, "u1"));
        client.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "next1", "fb1", null, null));
        client.enqueueUser(userResult("Accepted", 0, 90, 4096, "u2"));
        client.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "next2_overflow", "fb2", null, null));

        MultiPassJudge judge = new MultiPassJudge(client);
        JSONObject res = judge.judge(createJudgeDTO(), createJudgeGlobalDTO(2));

        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), res.getInt("status"));
        assertTrue(res.getStr("errMsg").contains("maxPasses"));
        assertEquals(2, client.userCalls);
        assertEquals(2, client.validatorCalls);
    }

    /**
     * 场景 5：单轮异常短路与最大资源聚合（TLE / RE / MLE）
     */
    @Test
    public void test5_userFailureShortCircuitAndMaxResourceAggregation() throws SystemError {
        // 5A: Pass 2 TLE
        RecordingSandboxClient tleClient = new RecordingSandboxClient();
        tleClient.enqueueUser(userResult("Accepted", 0, 300, 20480, "u1"));
        tleClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "next1", "fb1", null, null));
        tleClient.enqueueUser(userResult("Time Limit Exceeded", 0, 1200, 10240, "u2"));

        JSONObject tleRes = new MultiPassJudge(tleClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2));
        assertEquals(Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(), tleRes.getInt("status"));
        assertEquals(1, tleClient.validatorCalls);
        assertEquals(1200L, tleRes.getLong("time"));
        assertEquals(20480L, tleRes.getLong("memory"));

        // 5B: Pass 2 RE
        RecordingSandboxClient reClient = new RecordingSandboxClient();
        reClient.enqueueUser(userResult("Accepted", 0, 300, 20480, "u1"));
        reClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "next1", "fb1", null, null));
        reClient.enqueueUser(userResult("Signalled", 11, 1200, 10240, "u2"));

        JSONObject reRes = new MultiPassJudge(reClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2));
        assertEquals(Constants.Judge.STATUS_RUNTIME_ERROR.getStatus(), reRes.getInt("status"));
        assertEquals(1, reClient.validatorCalls);
        assertEquals(1200L, reRes.getLong("time"));
        assertEquals(20480L, reRes.getLong("memory"));
        assertTrue(reRes.getStr("errMsg").contains("[Pass 2]"));
        assertTrue(reRes.getStr("errMsg").contains("Segmentation fault"));

        // 5C: Pass 2 MLE
        RecordingSandboxClient mleClient = new RecordingSandboxClient();
        mleClient.enqueueUser(userResult("Accepted", 0, 300, 20480, "u1"));
        mleClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "next1", "fb1", null, null));
        mleClient.enqueueUser(userResult("Memory Limit Exceeded", 0, 1200, 10240, "u2"));

        JSONObject mleRes = new MultiPassJudge(mleClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2));
        assertEquals(Constants.Judge.STATUS_MEMORY_LIMIT_EXCEEDED.getStatus(), mleRes.getInt("status"));
        assertEquals(1, mleClient.validatorCalls);
        assertEquals(1200L, mleRes.getLong("time"));
        assertEquals(20480L, mleRes.getLong("memory"));
    }

    /**
     * 场景 6：Validator 异常退出全部判 STATUS_SYSTEM_ERROR
     */
    @Test
    public void test6_validatorAbnormalExitReturnsSystemError() throws SystemError {
        Object[][] abnormalCases = new Object[][]{
                {"Accepted", 0},
                {"Nonzero Exit Status", 1},
                {"Signalled", 11},
                {"Time Limit Exceeded", 0}
        };

        for (Object[] c : abnormalCases) {
            String origStatus = (String) c[0];
            int exitCode = (Integer) c[1];

            RecordingSandboxClient client = new RecordingSandboxClient();
            client.enqueueUser(userResult("Accepted", 0, 100, 4096, "u1"));
            client.enqueueValidator(validatorResult(origStatus, exitCode, null, "fb1", null, "validator crash"));

            JSONObject res = new MultiPassJudge(client).judge(createJudgeDTO(), createJudgeGlobalDTO(2));
            assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), res.getInt("status"),
                    "Expected SE for validator status=" + origStatus + ", exitCode=" + exitCode);
            assertFalse(res.getStr("errMsg").contains("validator crash"),
                    "Validator stderr diagnostics must not leak into user-visible errMsg");
        }
    }

    /**
     * 场景 7：缓存零泄漏与按轮即时回收断言（覆盖 AC、WA、TLE、SE 与中途抛出 SystemError 异常路径）
     */
    @Test
    public void test7_cacheZeroLeakAndImmediatePerPassReclamation() throws SystemError {
        // 7A: 3-pass AC — 验证按轮即时回收 + 全局精确删除一次
        List<String> events = new ArrayList<>();
        Map<String, AtomicInteger> deleteCounts = new LinkedHashMap<>();

        MultiPassSandboxClient trackingClient = new MultiPassSandboxClient() {
            int pass = 0;

            @Override
            public JSONArray runUserPass(List<String> args, List<String> envs, String testCaseInputPath,
                                         String nextPassInFileId, Long testTime, Long maxMemory, Long maxOutputSize,
                                         Integer maxStack, String exeName, String userFileId, String userFileContent) {
                pass++;
                events.add("USER_PASS_" + pass);
                if (pass == 2) {
                    // 进入 Pass 2 时，Pass 1 的 user_out_1 必须已被即时回收
                    assertTrue(deleteCounts.containsKey("u_1"), "u_1 must be reclaimed before Pass 2 starts");
                    assertFalse(deleteCounts.containsKey("next_1"), "next_1 must still be alive for Pass 2");
                    assertFalse(deleteCounts.containsKey("fb_1"), "fb_1 must still be alive for Pass 2");
                } else if (pass == 3) {
                    // 进入 Pass 3 时，Pass 2 的 u_2 以及被替换的旧 next_1 / fb_1 必须均已即时回收
                    assertTrue(deleteCounts.containsKey("u_2"), "u_2 must be reclaimed before Pass 3 starts");
                    assertTrue(deleteCounts.containsKey("next_1"), "old next_1 must be reclaimed before Pass 3 starts");
                    assertTrue(deleteCounts.containsKey("fb_1"), "old fb_1 must be reclaimed before Pass 3 starts");
                }
                return userResult("Accepted", 0, 100, 4096, "u_" + pass);
            }

            @Override
            public JSONArray runValidatorPass(List<String> validatorEnvs, String validatorExeSrc, String validatorExeName,
                                              String testCaseInputPath, String nextPassInFileId, String testCaseOutputPath,
                                              String userOutFileId, String feedbackTarFileId) {
                events.add("VAL_PASS_" + pass);
                if (pass < 3) {
                    return validatorResult("Nonzero Exit Status", 42, "next_" + pass, "fb_" + pass, null, null);
                }
                return validatorResult("Nonzero Exit Status", 42, null, "fb_3", null, null);
            }

            @Override
            public void delFileSafe(String fileId) {
                events.add("DEL_" + fileId);
                deleteCounts.computeIfAbsent(fileId, k -> new AtomicInteger()).incrementAndGet();
            }
        };

        JSONObject acRes = new MultiPassJudge(trackingClient).judge(createJudgeDTO(), createJudgeGlobalDTO(4));
        assertEquals(Constants.Judge.STATUS_ACCEPTED.getStatus(), acRes.getInt("status"));
        assertAllDeletedExactlyOnce(deleteCounts, "u_1", "u_2", "u_3", "next_1", "next_2", "fb_1", "fb_2", "fb_3");

        // 7B: WA path (validator exits 43 without nextpass.in)
        RecordingSandboxClient waClient = new RecordingSandboxClient();
        waClient.enqueueUser(userResult("Accepted", 0, 50, 2048, "wa_u1"));
        waClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "wa_n1", "wa_f1", null, null));
        waClient.enqueueUser(userResult("Accepted", 0, 60, 2048, "wa_u2"));
        waClient.enqueueValidator(validatorResult("Nonzero Exit Status", 43, null, "wa_f2", "WA", null));
        assertEquals(Constants.Judge.STATUS_WRONG_ANSWER.getStatus(),
                new MultiPassJudge(waClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2)).getInt("status"));
        assertAllDeletedExactlyOnce(waClient.deleteCounts, "wa_u1", "wa_n1", "wa_f1", "wa_u2", "wa_f2");

        // 7C: TLE path
        RecordingSandboxClient tleClient = new RecordingSandboxClient();
        tleClient.enqueueUser(userResult("Accepted", 0, 50, 2048, "tle_u1"));
        tleClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "tle_n1", "tle_f1", null, null));
        tleClient.enqueueUser(userResult("Time Limit Exceeded", 0, 1200, 2048, "tle_u2"));
        assertEquals(Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(),
                new MultiPassJudge(tleClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2)).getInt("status"));
        assertAllDeletedExactlyOnce(tleClient.deleteCounts, "tle_u1", "tle_n1", "tle_f1", "tle_u2");

        // 7D: SE path (exceed maxPasses)
        RecordingSandboxClient seClient = new RecordingSandboxClient();
        seClient.enqueueUser(userResult("Accepted", 0, 50, 2048, "se_u1"));
        seClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "se_n1", "se_f1", null, null));
        seClient.enqueueUser(userResult("Accepted", 0, 60, 2048, "se_u2"));
        seClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "se_n2", "se_f2", null, null));
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(),
                new MultiPassJudge(seClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2)).getInt("status"));
        assertAllDeletedExactlyOnce(seClient.deleteCounts, "se_u1", "se_n1", "se_f1", "se_u2", "se_n2", "se_f2");

        // 7E: Exception path (SystemError thrown mid-pass on Pass 2 validator)
        RecordingSandboxClient exClient = new RecordingSandboxClient();
        exClient.enqueueUser(userResult("Accepted", 0, 50, 2048, "ex_u1"));
        exClient.enqueueValidator(validatorResult("Nonzero Exit Status", 42, "ex_n1", "ex_f1", null, null));
        exClient.enqueueUser(userResult("Accepted", 0, 60, 2048, "ex_u2"));
        exClient.throwOnValidatorCall = 2;

        assertThrows(SystemError.class, () ->
                new MultiPassJudge(exClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2)));
        assertAllDeletedExactlyOnce(exClient.deleteCounts, "ex_u1", "ex_n1", "ex_f1", "ex_u2");
    }

    /**
     * 场景 8：Validator 退出码非 42（如 43）却仍产出 nextpass.in 时按协议判 STATUS_SYSTEM_ERROR 并零泄漏回收
     */
    @Test
    public void test8_non42ExitWithNextPassInReturnsSystemError() throws SystemError {
        RecordingSandboxClient client = new RecordingSandboxClient();
        client.enqueueUser(userResult("Accepted", 0, 75, 4096, "bad_u1"));
        client.enqueueValidator(validatorResult("Nonzero Exit Status", 43, "illegal_next_1", "bad_fb_1", null, "buggy validator"));

        MultiPassJudge judge = new MultiPassJudge(client);
        JSONObject res = judge.judge(createJudgeDTO(), createJudgeGlobalDTO(3));

        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), res.getInt("status"));
        assertTrue(res.getStr("errMsg").contains("[Pass 1]"));
        assertTrue(res.getStr("errMsg").contains("nextpass.in"));
        assertFalse(res.getStr("errMsg").contains("buggy validator"));
        assertEquals(1, client.userCalls);
        assertEquals(1, client.validatorCalls);
        assertAllDeletedExactlyOnce(client.deleteCounts, "bad_u1", "illegal_next_1", "bad_fb_1");
    }

    private void assertAllDeletedExactlyOnce(Map<String, AtomicInteger> deleteCounts, String... expectedIds) {
        assertEquals(expectedIds.length, deleteCounts.size(),
                "Deleted fileId set mismatch: " + deleteCounts.keySet());
        for (String id : expectedIds) {
            assertTrue(deleteCounts.containsKey(id), "Missing deletion for fileId: " + id);
            assertEquals(1, deleteCounts.get(id).get(), "Expected exactly 1 deletion for fileId: " + id);
        }
    }

    private static class RecordingSandboxClient implements MultiPassSandboxClient {
        final Queue<JSONArray> userQueue = new ArrayDeque<>();
        final Queue<JSONArray> validatorQueue = new ArrayDeque<>();
        final List<String> userNextPassInArgs = new ArrayList<>();
        final List<String> validatorFeedbackInArgs = new ArrayList<>();
        final List<String> validatorExeSrcArgs = new ArrayList<>();
        final Map<String, AtomicInteger> deleteCounts = new LinkedHashMap<>();
        int userCalls = 0;
        int validatorCalls = 0;
        int throwOnValidatorCall = -1;

        void enqueueUser(JSONArray res) {
            userQueue.add(res);
        }

        void enqueueValidator(JSONArray res) {
            validatorQueue.add(res);
        }

        @Override
        public JSONArray runUserPass(List<String> args, List<String> envs, String testCaseInputPath,
                                     String nextPassInFileId, Long testTime, Long maxMemory, Long maxOutputSize,
                                     Integer maxStack, String exeName, String userFileId, String userFileContent) {
            userCalls++;
            userNextPassInArgs.add(nextPassInFileId);
            return userQueue.poll();
        }

        @Override
        public JSONArray runValidatorPass(List<String> validatorEnvs, String validatorExeSrc, String validatorExeName,
                                          String testCaseInputPath, String nextPassInFileId, String testCaseOutputPath,
                                          String userOutFileId, String feedbackTarFileId) throws SystemError {
            validatorCalls++;
            validatorExeSrcArgs.add(validatorExeSrc);
            validatorFeedbackInArgs.add(feedbackTarFileId);
            if (validatorCalls == throwOnValidatorCall) {
                throw new SystemError("Simulated sandbox failure", null, "connection reset");
            }
            return validatorQueue.poll();
        }

        @Override
        public void delFileSafe(String fileId) {
            deleteCounts.computeIfAbsent(fileId, k -> new AtomicInteger()).incrementAndGet();
        }
    }

    /**
     * 场景 8：Multi-Pass + Interactive 交互多轮 AC、SIGPIPE 归因 WA、RE 缓存清理及 Wrapper 断言
     */
    @Test
    public void test8_interactiveMultiPassAcSigpipeWaAndCrashCleanup() throws SystemError {
        assertTrue(SandboxRun.MP_INTERACTIVE_WRAPPER_SCRIPT.contains("rm -f /w/feedback/nextpass.in"));
        assertTrue(SandboxRun.MP_INTERACTIVE_WRAPPER_SCRIPT.contains("\"$1\" \"$2\" \"$3\" /w/feedback/\n"));
        assertFalse(SandboxRun.MP_INTERACTIVE_WRAPPER_SCRIPT.contains("< \"$4\""));
        assertTrue(SandboxRun.MP_INTERACTIVE_WRAPPER_SCRIPT.contains("exec 1>/dev/null 0</dev/null"));

        // 8A: 2 轮交互 AC
        InteractiveStubClient acClient = new InteractiveStubClient();
        acClient.enqueuePair(
                userResult("Accepted", 0, 50, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 42, "next_1", "fb_1", null, null).getJSONObject(0)
        );
        acClient.enqueuePair(
                userResult("Accepted", 0, 120, 4096, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 42, null, "fb_2", "guessed x=1500", null, null).getJSONObject(0)
        );

        JudgeGlobalDTO dto = createJudgeGlobalDTO(2);
        dto.setIsMultiPassInteractive(true);
        JSONObject acRes = new MultiPassJudge(acClient).judge(createJudgeDTO(), dto);

        assertEquals(Constants.Judge.STATUS_ACCEPTED.getStatus(), acRes.getInt("status"));
        assertEquals(120L, acRes.getLong("time"));
        assertEquals(4096L, acRes.getLong("memory"));
        assertEquals(2, acClient.interactiveCalls);
        assertNull(acClient.nextPassInArgs.get(0));
        assertEquals("next_1", acClient.nextPassInArgs.get(1));
        assertEquals("fb_1", acClient.feedbackInArgs.get(1));
        assertTrue(acClient.deletedFiles.containsAll(Arrays.asList("next_1", "fb_1", "fb_2")));

        // 8B: Pass 2 选手因 Validator 提前判 WA(43) 收到 SIGPIPE(13) -> 判 WA 而非 RE
        InteractiveStubClient sigpipeClient = new InteractiveStubClient();
        sigpipeClient.enqueuePair(
                userResult("Accepted", 0, 40, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 42, "sp_next", "sp_fb1", null, null).getJSONObject(0)
        );
        sigpipeClient.enqueueValidatorFinishesFirst(
                userResult("Signalled", 13, 60, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 43, null, "sp_fb2", "too many queries", "Query limit exceeded", null).getJSONObject(0)
        );

        JSONObject waRes = new MultiPassJudge(sigpipeClient).judge(createJudgeDTO(), dto);
        assertEquals(Constants.Judge.STATUS_WRONG_ANSWER.getStatus(), waRes.getInt("status"));
        assertEquals("[Pass 2] Query limit exceeded", waRes.getStr("errMsg"));
        assertTrue(sigpipeClient.deletedFiles.containsAll(Arrays.asList("sp_next", "sp_fb1", "sp_fb2")));

        // 8C: Pass 2 选手 SIGSEGV(11) 崩溃 -> 即使 Validator 读到 EOF 退 43，也判 RE 且清理缓存
        InteractiveStubClient crashClient = new InteractiveStubClient();
        crashClient.enqueuePair(
                userResult("Accepted", 0, 40, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 42, "cr_next", "cr_fb1", null, null).getJSONObject(0)
        );
        crashClient.enqueuePair(
                userResult("Signalled", 11, 60, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 43, null, "cr_fb2", "unexpected EOF", null).getJSONObject(0)
        );

        JSONObject reRes = new MultiPassJudge(crashClient).judge(createJudgeDTO(), dto);
        assertEquals(Constants.Judge.STATUS_RUNTIME_ERROR.getStatus(), reRes.getInt("status"));
        assertTrue(reRes.getStr("errMsg").contains("Segmentation fault"));
        assertTrue(crashClient.deletedFiles.containsAll(Arrays.asList("cr_next", "cr_fb1", "cr_fb2")));

        // 8D: Pass 2 Validator 崩溃/超时/异常退出导致选手 SIGPIPE(13) -> 判 SE 而非 RE，且清理缓存
        InteractiveStubClient valCrashClient = new InteractiveStubClient();
        valCrashClient.enqueuePair(
                userResult("Accepted", 0, 40, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 42, "vc_next", "vc_fb1", null, null).getJSONObject(0)
        );
        valCrashClient.enqueueValidatorFinishesFirst(
                userResult("Signalled", 13, 60, 2048, null).getJSONObject(0),
                validatorResult("Signalled", 11, null, "vc_fb2", "val segfault", null).getJSONObject(0)
        );

        JSONObject valCrashRes = new MultiPassJudge(valCrashClient).judge(createJudgeDTO(), dto);
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), valCrashRes.getInt("status"));
        assertTrue(valCrashRes.getStr("errMsg").contains("Validator abnormal status: Signalled"));
        assertTrue(valCrashClient.deletedFiles.containsAll(Arrays.asList("vc_next", "vc_fb1", "vc_fb2")));

        InteractiveStubClient valBadCodeClient = new InteractiveStubClient();
        valBadCodeClient.enqueueValidatorFinishesFirst(
                userResult("Signalled", 13, 50, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 1, "vb_next", "vb_fb1", null, null).getJSONObject(0)
        );

        JSONObject valBadCodeRes = new MultiPassJudge(valBadCodeClient).judge(createJudgeDTO(), dto);
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), valBadCodeRes.getInt("status"));
        assertTrue(valBadCodeClient.deletedFiles.containsAll(Arrays.asList("vb_next", "vb_fb1")));

        // 8E: Pass 1 Validator 正常退出 42 时选手仍因 SIGPIPE(13) 挂掉 -> 判 RE
        InteractiveStubClient extraWriteClient = new InteractiveStubClient();
        extraWriteClient.enqueuePair(
                userResult("Signalled", 13, 50, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 42, null, "ew_fb1", null, null).getJSONObject(0)
        );

        JSONObject ewRes = new MultiPassJudge(extraWriteClient).judge(createJudgeDTO(), dto);
        assertEquals(Constants.Judge.STATUS_RUNTIME_ERROR.getStatus(), ewRes.getInt("status"));
        assertTrue(ewRes.getStr("errMsg").contains("Broken pipe"));
        assertTrue(extraWriteClient.deletedFiles.contains("ew_fb1"));

        // 8F: 选手先达到 CPU 时间限制，随后裁判读到 EOF 并返回 WA。
        InteractiveStubClient tleSigpipeClient = new InteractiveStubClient();
        tleSigpipeClient.enqueuePair(
                userResult("Time Limit Exceeded", 9, 1500, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 43, null, "tle_fb1", null, null).getJSONObject(0)
        );

        JSONObject tleRes = new MultiPassJudge(tleSigpipeClient).judge(createJudgeDTO(), dto);
        assertEquals(Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(), tleRes.getInt("status"));
        assertTrue(tleSigpipeClient.deletedFiles.contains("tle_fb1"));
    }

    @Test
    public void interactiveValidatorRejectionSurvivesNonzeroUserExit() throws SystemError {
        InteractiveStubClient sandbox = new InteractiveStubClient();
        sandbox.enqueueValidatorFinishesFirst(
                userResult("Nonzero Exit Status", 7, 50, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 43, null, "feedback", null, null).getJSONObject(0)
        );
        assertEquals(Constants.Judge.STATUS_WRONG_ANSWER.getStatus(), judgeInteractive(sandbox).getInt("status"));
        assertTrue(sandbox.deletedFiles.contains("feedback"));
    }

    @Test
    public void interactiveOutputLimitIsAttributedToTheOverflowingProgram() throws SystemError {
        InteractiveStubClient userOverflow = new InteractiveStubClient();
        userOverflow.enqueuePair(
                userResult("Accepted", 0, 50, 2048, null).getJSONObject(0).set("pipeOverflowAt", 5L),
                validatorResult("Nonzero Exit Status", 42, null, "output-fb", null, null).getJSONObject(0)
        );
        assertEquals(Constants.Judge.STATUS_RUNTIME_ERROR.getStatus(), judgeInteractive(userOverflow).getInt("status"));
        assertTrue(userOverflow.deletedFiles.contains("output-fb"));

        InteractiveStubClient validatorOverflow = new InteractiveStubClient();
        validatorOverflow.enqueueValidatorFinishesFirst(
                userResult("Nonzero Exit Status", 7, 50, 2048, null).getJSONObject(0),
                validatorResult("Nonzero Exit Status", 42, null, "validator-fb", null, null)
                        .getJSONObject(0).set("pipeOverflowAt", 5L)
        );
        JSONObject result = judgeInteractive(validatorOverflow);
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), result.getInt("status"));
        assertTrue(result.getStr("errMsg").contains("Validator output limit exceeded"));
        assertTrue(validatorOverflow.deletedFiles.contains("validator-fb"));
    }

    @Test
    public void interactiveWallClockTimeoutDistinguishesUserTleAndValidatorSe() throws SystemError {
        // 选手忘记 flush / sleep / 与裁判互等死锁：选手未正常退出即触发墙钟超时，判 TLE
        InteractiveStubClient deadlockSandbox = new InteractiveStubClient();
        deadlockSandbox.enqueuePair(
                userResult("Signalled", 9, 2, 2048, null).getJSONObject(0).set("interactionTimedOut", true),
                validatorResult("Nonzero Exit Status", 42, null, "timeout-fb", null, null)
                        .getJSONObject(0).set("interactionTimedOut", true)
        );
        JSONObject deadlockResult = judgeInteractive(deadlockSandbox);
        assertEquals(Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(), deadlockResult.getInt("status"));
        assertTrue(deadlockResult.getStr("errMsg").contains("Time Limit Exceeded"));
        assertTrue(deadlockSandbox.deletedFiles.contains("timeout-fb"));

        // 选手已正常退出，仅裁判自身卡死直到墙钟超时：判 SE
        InteractiveStubClient validatorHangSandbox = new InteractiveStubClient();
        validatorHangSandbox.enqueuePair(
                userResult("Accepted", 0, 20, 2048, null).getJSONObject(0),
                validatorResult("Signalled", 9, null, "val-timeout-fb", null, null)
                        .getJSONObject(0).set("interactionTimedOut", true)
        );
        JSONObject validatorHangResult = judgeInteractive(validatorHangSandbox);
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), validatorHangResult.getInt("status"));
        assertTrue(validatorHangResult.getStr("errMsg").contains("Validator exceeded the wall-clock limit"));
        assertTrue(validatorHangSandbox.deletedFiles.contains("val-timeout-fb"));
    }

    @Test
    public void normalModeWrapperAndFileTransferErrorsReturnSystemError() throws Exception {
        // 1) 通过 MultiPassJudge 验证：即使沙箱报 fileError 或脚本写出 mp_wrapper_error.txt，也不会误判 AC
        RecordingSandboxClient fileErrorClient = new RecordingSandboxClient();
        fileErrorClient.enqueueUser(userResult("Accepted", 0, 30, 2048, "u_out_fe"));
        JSONArray feVal = validatorResult("Nonzero Exit Status", 42, null, "fb_fe", null, null);
        feVal.getJSONObject(0).set("fileError", new JSONArray().put(
                new JSONObject().set("name", "nextpass.in").set("type", "CopyOutSizeExceeded")));
        fileErrorClient.enqueueValidator(feVal);

        JSONObject feRes = new MultiPassJudge(fileErrorClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2));
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), feRes.getInt("status"));
        assertAllDeletedExactlyOnce(fileErrorClient.deleteCounts, "u_out_fe", "fb_fe");

        if (!new File("/bin/sh").canExecute()) {
            return;
        }

        // 2) 真实执行普通模式 wrapper：损坏的 feedback_in.tar 必须阻止校验器运行并判 SE（不得误判 AC）
        WrapperExecResult corruptRes = runWrapperScript(SandboxRun.MP_WRAPPER_SCRIPT, false, true,
                "touch \"$3/validator_ran\"\nexit 42\n", false);
        assertEquals(125, corruptRes.exitCode);
        assertFalse(corruptRes.validatorRan, "Corrupted feedback_in.tar must abort before running validator");
        assertNotNull(corruptRes.wrapperError);
        assertTrue(corruptRes.wrapperError.contains("Failed to extract feedback_in.tar"));
        assertFalse(corruptRes.nextPassExists);
        assertFalse(corruptRes.feedbackOutExists);

        RecordingSandboxClient corruptClient = new RecordingSandboxClient();
        corruptClient.enqueueUser(userResult("Accepted", 0, 20, 2048, "u_out_corrupt"));
        corruptClient.enqueueValidator(toValidatorResult(corruptRes));
        JSONObject corruptJudgeRes = new MultiPassJudge(corruptClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2));
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), corruptJudgeRes.getInt("status"));
        assertTrue(corruptJudgeRes.getStr("errMsg").contains("Failed to extract feedback_in.tar"));

        // 3) 真实执行普通模式 wrapper：移交 nextpass.in 失败（目录而非普通文件）必须判 SE
        WrapperExecResult handoffRes = runWrapperScript(SandboxRun.MP_WRAPPER_SCRIPT, false, false,
                "mkdir -p \"$3/nextpass.in\"\nexit 42\n", false);
        assertEquals(125, handoffRes.exitCode);
        assertNotNull(handoffRes.wrapperError);
        assertTrue(handoffRes.wrapperError.contains("nextpass.in"));

        RecordingSandboxClient handoffClient = new RecordingSandboxClient();
        handoffClient.enqueueUser(userResult("Accepted", 0, 20, 2048, "u_out_handoff"));
        handoffClient.enqueueValidator(toValidatorResult(handoffRes));
        JSONObject handoffJudgeRes = new MultiPassJudge(handoffClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2));
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), handoffJudgeRes.getInt("status"));
        assertTrue(handoffJudgeRes.getStr("errMsg").contains("nextpass.in"));

        // 4) 真实执行普通模式 wrapper：打包 feedback_out.tar 失败必须判 SE
        WrapperExecResult archiveRes = runWrapperScript(SandboxRun.MP_WRAPPER_SCRIPT, false, false,
                "printf 'state' > \"$3/state.txt\"\nexit 42\n", true);
        assertEquals(125, archiveRes.exitCode);
        assertNotNull(archiveRes.wrapperError);
        assertTrue(archiveRes.wrapperError.contains("Failed to archive feedback_out.tar"));

        RecordingSandboxClient archiveClient = new RecordingSandboxClient();
        archiveClient.enqueueUser(userResult("Accepted", 0, 20, 2048, "u_out_archive"));
        archiveClient.enqueueValidator(toValidatorResult(archiveRes));
        JSONObject archiveJudgeRes = new MultiPassJudge(archiveClient).judge(createJudgeDTO(), createJudgeGlobalDTO(2));
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), archiveJudgeRes.getInt("status"));
        assertTrue(archiveJudgeRes.getStr("errMsg").contains("Failed to archive feedback_out.tar"));
    }

    @Test
    public void interactiveModeWrapperAndFileTransferErrorsReturnSystemError() throws Exception {
        // 1) 交互模式沙箱报 fileError 必须判 SE 并回收缓存
        InteractiveStubClient feSandbox = new InteractiveStubClient();
        JSONObject feVal = validatorResult("Nonzero Exit Status", 42, null, "ifb_fe", null, null).getJSONObject(0);
        feVal.set("fileError", new JSONArray().put(
                new JSONObject().set("name", "feedback_out.tar").set("type", "CopyOutSizeExceeded")));
        feSandbox.enqueuePair(userResult("Accepted", 0, 25, 2048, null).getJSONObject(0), feVal);
        JSONObject feRes = judgeInteractive(feSandbox);
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), feRes.getInt("status"));
        assertTrue(feSandbox.deletedFiles.contains("ifb_fe"));

        if (!new File("/bin/sh").canExecute()) {
            return;
        }

        // 2) 真实执行交互模式 wrapper：损坏的 feedback_in.tar 必须阻止校验器运行并判 SE（即使选手因 EOF 非 0 退出也不判 RE/AC）
        WrapperExecResult corruptRes = runWrapperScript(SandboxRun.MP_INTERACTIVE_WRAPPER_SCRIPT, true, true,
                "touch \"$3/validator_ran\"\nexit 42\n", false);
        assertEquals(125, corruptRes.exitCode);
        assertFalse(corruptRes.validatorRan, "Corrupted feedback_in.tar must abort before running interactive validator");
        assertNotNull(corruptRes.wrapperError);
        assertTrue(corruptRes.wrapperError.contains("Failed to extract feedback_in.tar"));

        InteractiveStubClient corruptSandbox = new InteractiveStubClient();
        corruptSandbox.enqueuePair(
                userResult("Nonzero Exit Status", 1, 5, 2048, null).getJSONObject(0),
                toValidatorResult(corruptRes).getJSONObject(0)
        );
        JSONObject corruptJudgeRes = judgeInteractive(corruptSandbox);
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), corruptJudgeRes.getInt("status"));
        assertTrue(corruptJudgeRes.getStr("errMsg").contains("Failed to extract feedback_in.tar"));

        // 3) 真实执行交互模式 wrapper：移交 nextpass.in 失败必须判 SE
        WrapperExecResult handoffRes = runWrapperScript(SandboxRun.MP_INTERACTIVE_WRAPPER_SCRIPT, true, false,
                "mkdir -p \"$3/nextpass.in\"\nexit 42\n", false);
        assertEquals(125, handoffRes.exitCode);
        assertNotNull(handoffRes.wrapperError);
        assertTrue(handoffRes.wrapperError.contains("nextpass.in"));

        InteractiveStubClient handoffSandbox = new InteractiveStubClient();
        handoffSandbox.enqueuePair(
                userResult("Accepted", 0, 15, 2048, null).getJSONObject(0),
                toValidatorResult(handoffRes).getJSONObject(0)
        );
        JSONObject handoffJudgeRes = judgeInteractive(handoffSandbox);
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), handoffJudgeRes.getInt("status"));
        assertTrue(handoffJudgeRes.getStr("errMsg").contains("nextpass.in"));

        // 4) 真实执行交互模式 wrapper：打包 feedback_out.tar 失败必须判 SE
        WrapperExecResult archiveRes = runWrapperScript(SandboxRun.MP_INTERACTIVE_WRAPPER_SCRIPT, true, false,
                "printf 'state' > \"$3/state.txt\"\nexit 42\n", true);
        assertEquals(125, archiveRes.exitCode);
        assertNotNull(archiveRes.wrapperError);
        assertTrue(archiveRes.wrapperError.contains("Failed to archive feedback_out.tar"));

        InteractiveStubClient archiveSandbox = new InteractiveStubClient();
        archiveSandbox.enqueuePair(
                userResult("Accepted", 0, 15, 2048, null).getJSONObject(0),
                toValidatorResult(archiveRes).getJSONObject(0)
        );
        JSONObject archiveJudgeRes = judgeInteractive(archiveSandbox);
        assertEquals(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), archiveJudgeRes.getInt("status"));
        assertTrue(archiveJudgeRes.getStr("errMsg").contains("Failed to archive feedback_out.tar"));
    }

    private static class WrapperExecResult {
        int exitCode;
        String wrapperError;
        boolean validatorRan;
        boolean nextPassExists;
        boolean feedbackOutExists;
    }

    private WrapperExecResult runWrapperScript(String templateScript,
                                               boolean interactive,
                                               boolean corruptFeedbackIn,
                                               String validatorBody,
                                               boolean blockFeedbackOutTar) throws Exception {
        File workDir = Files.createTempDirectory("mp-wrapper-test").toFile();
        try {
            String dirPath = workDir.getAbsolutePath();
            String adaptedScript = templateScript.replace("/w", dirPath);
            File wrapperFile = new File(workDir, "wrapper.sh");
            Files.write(wrapperFile.toPath(), adaptedScript.getBytes(StandardCharsets.UTF_8));

            File validatorFile = new File(workDir, "validator.sh");
            String validatorScript = "#!/bin/sh\n" + validatorBody;
            Files.write(validatorFile.toPath(), validatorScript.getBytes(StandardCharsets.UTF_8));
            assertTrue(validatorFile.setExecutable(true));

            File passIn = new File(workDir, "pass.in");
            File caseAns = new File(workDir, "case.ans");
            File userOut = new File(workDir, "user.out");
            Files.write(passIn.toPath(), "1 2\n".getBytes(StandardCharsets.UTF_8));
            Files.write(caseAns.toPath(), "3\n".getBytes(StandardCharsets.UTF_8));
            Files.write(userOut.toPath(), "3\n".getBytes(StandardCharsets.UTF_8));

            if (corruptFeedbackIn) {
                Files.write(new File(workDir, "feedback_in.tar").toPath(),
                        "not-a-valid-tar-archive".getBytes(StandardCharsets.UTF_8));
            }
            if (blockFeedbackOutTar) {
                assertTrue(new File(workDir, "feedback_out.tar").mkdir());
            }

            List<String> cmd = new ArrayList<>();
            cmd.add("/bin/sh");
            cmd.add(wrapperFile.getAbsolutePath());
            cmd.add(validatorFile.getAbsolutePath());
            cmd.add(passIn.getAbsolutePath());
            cmd.add(caseAns.getAbsolutePath());
            if (!interactive) {
                cmd.add(userOut.getAbsolutePath());
            }

            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(false);
            Process proc = pb.start();
            assertTrue(proc.waitFor(10, TimeUnit.SECONDS), "Wrapper script timed out");

            WrapperExecResult result = new WrapperExecResult();
            result.exitCode = proc.exitValue();
            File errFile = new File(workDir, SandboxRun.MP_WRAPPER_ERROR_FILE);
            if (errFile.isFile()) {
                result.wrapperError = new String(Files.readAllBytes(errFile.toPath()), StandardCharsets.UTF_8).trim();
            }
            result.validatorRan = new File(workDir, "feedback/validator_ran").exists();
            result.nextPassExists = new File(workDir, "nextpass.in").isFile();
            result.feedbackOutExists = new File(workDir, "feedback_out.tar").isFile();
            return result;
        } finally {
            FileUtil.del(workDir);
        }
    }

    private JSONArray toValidatorResult(WrapperExecResult execRes) {
        String status = execRes.exitCode == 0 ? "Accepted" : "Nonzero Exit Status";
        JSONArray arr = validatorResult(
                status,
                execRes.exitCode,
                execRes.nextPassExists ? "next_unexpected" : null,
                execRes.feedbackOutExists ? "fb_unexpected" : null,
                null,
                null
        );
        if (execRes.wrapperError != null) {
            arr.getJSONObject(0).getJSONObject("files").set(SandboxRun.MP_WRAPPER_ERROR_FILE, execRes.wrapperError);
        }
        return arr;
    }

    private JSONObject judgeInteractive(InteractiveStubClient sandbox) throws SystemError {
        JudgeGlobalDTO dto = createJudgeGlobalDTO(2);
        dto.setIsMultiPassInteractive(true);
        return new MultiPassJudge(sandbox).judge(createJudgeDTO(), dto);
    }

    private static class InteractiveStubClient implements MultiPassSandboxClient {
        final Queue<JSONArray> pairQueue = new LinkedList<>();
        final List<String> nextPassInArgs = new ArrayList<>();
        final List<String> feedbackInArgs = new ArrayList<>();
        final Set<String> deletedFiles = new HashSet<>();
        int interactiveCalls = 0;

        void enqueuePair(JSONObject userRes, JSONObject valRes) {
            pairQueue.add(new JSONArray().put(userRes.set("completedAt", 10L)).put(valRes.set("completedAt", 20L)));
        }

        void enqueueValidatorFinishesFirst(JSONObject userRes, JSONObject valRes) {
            pairQueue.add(new JSONArray().put(userRes.set("completedAt", 20L)).put(valRes.set("completedAt", 10L)));
        }

        @Override
        public JSONArray runUserPass(List<String> args, List<String> envs, String testCaseInputPath,
                                     String nextPassInFileId, Long testTime, Long maxMemory, Long maxOutputSize,
                                     Integer maxStack, String exeName, String userFileId, String userFileContent) {
            throw new AssertionError("Should not invoke non-interactive runUserPass");
        }

        @Override
        public JSONArray runValidatorPass(List<String> validatorEnvs, String validatorExeSrc, String validatorExeName,
                                          String testCaseInputPath, String nextPassInFileId, String testCaseOutputPath,
                                          String userOutFileId, String feedbackTarFileId) {
            throw new AssertionError("Should not invoke non-interactive runValidatorPass");
        }

        @Override
        public JSONArray runInteractivePass(List<String> userArgs, List<String> userEnvs, String userExeName,
                                            String userFileId, String userFileContent, Long testTime,
                                            Long maxMemory, Long maxOutputSize, Integer maxStack,
                                            List<String> validatorEnvs, String validatorExeSrc,
                                            String validatorExeName, String testCaseInputPath,
                                            String nextPassInFileId, String testCaseOutputPath,
                                            String feedbackTarFileId) {
            interactiveCalls++;
            nextPassInArgs.add(nextPassInFileId);
            feedbackInArgs.add(feedbackTarFileId);
            return pairQueue.poll();
        }

        @Override
        public void delFileSafe(String fileId) {
            if (fileId != null) {
                deletedFiles.add(fileId);
            }
        }
    }
}
