package top.hcode.hoj.judge.task;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.judge.AbstractJudge;
import top.hcode.hoj.judge.Compiler;
import top.hcode.hoj.judge.SandboxRun;
import top.hcode.hoj.judge.entity.JudgeDTO;
import top.hcode.hoj.judge.entity.JudgeGlobalDTO;
import top.hcode.hoj.judge.entity.LanguageConfig;
import top.hcode.hoj.judge.entity.SandBoxRes;
import top.hcode.hoj.util.Constants;
import top.hcode.hoj.util.JudgeUtils;

import java.io.File;
import java.util.List;
import java.util.Objects;

/**
 * 符合 ICPC / DOMjudge Multi-Pass 标准的通信题评测机。
 * 支持固定 2 轮 Run-Twice 以及 k >= 2 轮（上限 16）动态多轮评测。
 */
@Slf4j(topic = "hoj")
@Component
public class MultiPassJudge extends AbstractJudge {

    private static final int MIN_PASSES = 2;
    private static final int MAX_PASSES_LIMIT = 16;
    private static final int VALIDATOR_EXIT_AC = 42;
    private static final int VALIDATOR_EXIT_WA = 43;
    private static final int MAX_ERR_MSG_LEN = 65535;

    private final MultiPassSandboxClient sandboxClient;
    private final PassRunner passRunner;

    @Autowired
    public MultiPassJudge(MultiPassSandboxClient sandboxClient, PassRunner passRunner) {
        this.sandboxClient = sandboxClient;
        this.passRunner = passRunner;
    }

    public MultiPassJudge(MultiPassSandboxClient sandboxClient) {
        this(sandboxClient, new StandardPassRunner(sandboxClient));
    }

    @Override
    public JSONObject judge(JudgeDTO judgeDTO, JudgeGlobalDTO judgeGlobalDTO) throws SystemError {
        int maxPasses = normalizeMaxPasses(judgeGlobalDTO.getMaxPasses());

        LanguageConfig multiPassRunConfig = judgeGlobalDTO.getMultiPassRunConfig();
        if (multiPassRunConfig == null) {
            return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), 0L, 0L,
                    "Multi-Pass validator language configuration is missing.");
        }

        String validatorExeName = multiPassRunConfig.getExeName();
        String validatorExeSrc = !StringUtils.isEmpty(judgeGlobalDTO.getMultiPassValidatorPath())
                ? judgeGlobalDTO.getMultiPassValidatorPath()
                : Compiler.getMultiPassValidatorDir(judgeGlobalDTO.getProblemId(), null)
                  + File.separator + validatorExeName;

        long maxTime = 0L;
        long maxMemory = 0L;
        String nextPassInFileId = null;
        String feedbackTarFileId = null;

        boolean interactive = Boolean.TRUE.equals(judgeGlobalDTO.getIsMultiPassInteractive());

        try (SandboxFileScope caseScope = new SandboxFileScope(sandboxClient::delFileSafe)) {
            for (int pass = 1; pass <= maxPasses; pass++) {
                try (SandboxFileScope passScope = new SandboxFileScope(sandboxClient::delFileSafe)) {
                    PassResult passResult;
                    JSONObject valRes;

                    if (interactive) {
                        // 1. 交互模式：同轮并发启动选手程序与 Validator（双向管道通信）
                        LanguageConfig runConfig = judgeGlobalDTO.getRunConfig();
                        List<String> userArgs = JudgeUtils.translateCommandline(runConfig.getRunCommand());

                        JSONArray pairResult = sandboxClient.runInteractivePass(
                                userArgs,
                                runConfig.getRunEnvs(),
                                runConfig.getExeName(),
                                judgeGlobalDTO.getUserFileId(),
                                judgeGlobalDTO.getUserFileContent(),
                                judgeGlobalDTO.getTestTime(),
                                judgeGlobalDTO.getMaxMemory(),
                                judgeDTO.getMaxOutputSize(),
                                judgeGlobalDTO.getMaxStack(),
                                multiPassRunConfig.getRunEnvs(),
                                validatorExeSrc,
                                validatorExeName,
                                judgeDTO.getTestCaseInputPath(),
                                nextPassInFileId,
                                judgeDTO.getTestCaseOutputPath(),
                                feedbackTarFileId
                        );

                        if (pairResult != null && pairResult.size() > 1) {
                            JSONObject cacheIds = pairResult.getJSONObject(1).getJSONObject("fileIds");
                            if (cacheIds != null) {
                                passScope.track(cacheIds.getStr("nextpass.in"));
                                passScope.track(cacheIds.getStr("feedback_out.tar"));
                            }
                        }
                        if (pairResult == null || pairResult.size() != 2) {
                            return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                                    String.format("[Pass %d] Interactive Multi-Pass returned incomplete result.", pass));
                        }

                        JSONObject userRes = (JSONObject) pairResult.get(0);
                        valRes = (JSONObject) pairResult.get(1);

                        JSONObject userFiles = userRes.getJSONObject("files");
                        passResult = PassResult.builder()
                                .status(userRes.getInt("status"))
                                .originalStatus(userRes.getStr("originalStatus"))
                                .exitCode(userRes.getLong("exitStatus", 0L))
                                .timeMs(userRes.getLong("time", 0L) / 1_000_000L)
                                .memoryKb(userRes.getLong("memory", 0L) / 1024L)
                                .stderr(userFiles != null ? userFiles.getStr("stderr") : null)
                                .build();

                        long passTime = passResult.getTimeMs() != null ? passResult.getTimeMs() : 0L;
                        long passMemory = passResult.getMemoryKb() != null ? passResult.getMemoryKb() : 0L;
                        maxTime = Math.max(maxTime, passTime);
                        maxMemory = Math.max(maxMemory, passMemory);

                        // 跨轮脚本或沙箱文件回传异常一律归因于系统错误，避免覆盖为选手 RE 或误判 AC
                        JSONObject wrapperOrFileError = checkValidatorWrapperOrFileError(
                                pass, judgeGlobalDTO, valRes, maxTime, maxMemory);
                        if (wrapperOrFileError != null) {
                            return wrapperOrFileError;
                        }

                        // 使用同一时钟上的沙箱事件合并两端判定。
                        JSONObject userFailure = checkInteractiveUserPassFailure(
                                pass, passResult, userRes, valRes, judgeGlobalDTO, maxTime, maxMemory);
                        if (userFailure != null) {
                            return userFailure;
                        }
                    } else {
                        // 1. 非交互模式：先执行本轮选手程序
                        passResult = passRunner.runPass(pass, judgeDTO, judgeGlobalDTO, nextPassInFileId);
                        passScope.track(passResult.getUserOutFileId());

                        long passTime = passResult.getTimeMs() != null ? passResult.getTimeMs() : 0L;
                        long passMemory = passResult.getMemoryKb() != null ? passResult.getMemoryKb() : 0L;
                        maxTime = Math.max(maxTime, passTime);
                        maxMemory = Math.max(maxMemory, passMemory);

                        // 2. 选手运行结果校验与异常短路（非 AC 绝不调用 Validator）
                        JSONObject userFailure = checkUserPassFailure(pass, passResult, judgeGlobalDTO, maxTime, maxMemory);
                        if (userFailure != null) {
                            return userFailure;
                        }

                        // 3. 调用本轮 ICPC / DOMjudge Output Validator
                        JSONArray validatorResultList = sandboxClient.runValidatorPass(
                                multiPassRunConfig.getRunEnvs(),
                                validatorExeSrc,
                                validatorExeName,
                                judgeDTO.getTestCaseInputPath(),
                                nextPassInFileId,
                                judgeDTO.getTestCaseOutputPath(),
                                passResult.getUserOutFileId(),
                                feedbackTarFileId
                        );

                        if (validatorResultList == null || validatorResultList.isEmpty()) {
                            return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                                    String.format("[Pass %d] Validator returned empty result.", pass));
                        }

                        valRes = (JSONObject) validatorResultList.get(0);
                        JSONObject cacheIds = valRes.getJSONObject("fileIds");
                        if (cacheIds != null) {
                            passScope.track(cacheIds.getStr("nextpass.in"));
                            passScope.track(cacheIds.getStr("feedback_out.tar"));
                        }

                        JSONObject wrapperOrFileError = checkValidatorWrapperOrFileError(
                                pass, judgeGlobalDTO, valRes, maxTime, maxMemory);
                        if (wrapperOrFileError != null) {
                            return wrapperOrFileError;
                        }
                    }
                    JSONObject valFileIds = valRes.getJSONObject("fileIds");
                    String newNextInId = valFileIds != null ? valFileIds.getStr("nextpass.in") : null;
                    String newFeedbackId = valFileIds != null ? valFileIds.getStr("feedback_out.tar") : null;
                    passScope.track(newNextInId);
                    passScope.track(newFeedbackId);

                    JSONObject valFiles = valRes.getJSONObject("files");
                    String judgeMessage = valFiles != null ? valFiles.getStr("judgemessage.txt") : null;
                    String teamMessage = valFiles != null ? valFiles.getStr("teammessage.txt") : null;
                    String valStderr = valFiles != null ? valFiles.getStr("stderr") : null;

                    String valOriginalStatus = valRes.getStr("originalStatus");
                    Integer exitStatus = valRes.getInt("exitStatus");

                    // 4. 严格按 DOMjudge 协议解析 Validator 结果（judgemessage.txt 与 stderr 仅用于服务端裁判日志，不进入选手可见 errMsg/user_output）
                    if (!"Nonzero Exit Status".equals(valOriginalStatus)) {
                        logJudgeDiagnostics(judgeGlobalDTO.getProblemId(), pass,
                                "ABNORMAL_STATUS(" + valOriginalStatus + ")", judgeMessage, valStderr);
                        return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                                String.format("[Pass %d] Validator abnormal status: %s, exitCode: %s",
                                        pass, valOriginalStatus, exitStatus));
                    }

                    // 协议规定：只要产出 nextpass.in 但退出码不是 42，均视为 Judge Error / SE
                    if (!StringUtils.isEmpty(newNextInId) && !Objects.equals(exitStatus, VALIDATOR_EXIT_AC)) {
                        logJudgeDiagnostics(judgeGlobalDTO.getProblemId(), pass,
                                "NEXTPASS_WITH_NON42(" + exitStatus + ")", judgeMessage, valStderr);
                        return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                                String.format("[Pass %d] Validator created nextpass.in with unexpected exit code: %s (expected %d)",
                                        pass, exitStatus, VALIDATOR_EXIT_AC));
                    }

                    if (exitStatus != null && exitStatus == VALIDATOR_EXIT_WA) {
                        logJudgeDiagnostics(judgeGlobalDTO.getProblemId(), pass, "WA", judgeMessage, valStderr);
                        String msg = !StringUtils.isEmpty(teamMessage)
                                ? String.format("[Pass %d] %s", pass, teamMessage.trim())
                                : String.format("[Pass %d] Wrong Answer", pass);
                        return buildResult(Constants.Judge.STATUS_WRONG_ANSWER.getStatus(), maxTime, maxMemory, msg);
                    }

                    if (exitStatus == null || exitStatus != VALIDATOR_EXIT_AC) {
                        logJudgeDiagnostics(judgeGlobalDTO.getProblemId(), pass,
                                "UNEXPECTED_EXIT(" + exitStatus + ")", judgeMessage, valStderr);
                        return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                                String.format("[Pass %d] Unexpected validator exit code: %s", pass, exitStatus));
                    }

                    // exitStatus == 42 且无 nextpass.in => 最终 AC
                    if (StringUtils.isEmpty(newNextInId)) {
                        logJudgeDiagnostics(judgeGlobalDTO.getProblemId(), pass, "AC", judgeMessage, valStderr);
                        String msg = !StringUtils.isEmpty(teamMessage)
                                ? String.format("[Pass %d] %s", pass, teamMessage.trim())
                                : null;
                        return buildResult(Constants.Judge.STATUS_ACCEPTED.getStatus(), maxTime, maxMemory, msg);
                    }

                    // exitStatus == 42 且产出 nextpass.in，但已达到最大轮数上限 => SE
                    if (pass == maxPasses) {
                        return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                                String.format("[Pass %d] Validator produced more passes than allowed (maxPasses=%d)", pass, maxPasses));
                    }

                    // 推进下一轮：所有权转移至 caseScope + 立即释放上一轮的跨轮缓存
                    passScope.detach(newNextInId);
                    caseScope.track(newNextInId);
                    if (!StringUtils.isEmpty(newFeedbackId)) {
                        passScope.detach(newFeedbackId);
                        caseScope.track(newFeedbackId);
                    }
                    caseScope.releaseNow(nextPassInFileId);
                    caseScope.releaseNow(feedbackTarFileId);

                    nextPassInFileId = newNextInId;
                    feedbackTarFileId = newFeedbackId;
                }
            }
        }

        return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                "Multi-Pass judge exited unexpectedly.");
    }

    private JSONObject checkValidatorWrapperOrFileError(int pass,
                                                        JudgeGlobalDTO judgeGlobalDTO,
                                                        JSONObject valRes,
                                                        long maxTime,
                                                        long maxMemory) {
        JSONObject valFiles = valRes.getJSONObject("files");
        String wrapperError = valFiles != null ? valFiles.getStr(SandboxRun.MP_WRAPPER_ERROR_FILE) : null;
        String judgeMessage = valFiles != null ? valFiles.getStr("judgemessage.txt") : null;
        String valStderr = valFiles != null ? valFiles.getStr("stderr") : null;
        if (!StringUtils.isEmpty(wrapperError)) {
            String trimmedError = wrapperError.trim();
            logJudgeDiagnostics(judgeGlobalDTO.getProblemId(), pass,
                    "WRAPPER_ERROR(" + trimmedError + ")", judgeMessage, valStderr);
            return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                    String.format("[Pass %d] Multi-Pass file handling failed: %s", pass, trimmedError));
        }
        JSONArray fileErrors = valRes.getJSONArray("fileError");
        if (fileErrors != null && !fileErrors.isEmpty()) {
            logJudgeDiagnostics(judgeGlobalDTO.getProblemId(), pass,
                    "FILE_ERROR(" + fileErrors + ")", judgeMessage, valStderr);
            return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                    String.format("[Pass %d] Multi-Pass sandbox file transfer failed.", pass));
        }
        return null;
    }

    private JSONObject checkInteractiveUserPassFailure(int pass,
                                                       PassResult passResult,
                                                       JSONObject userRes,
                                                       JSONObject valRes,
                                                       JudgeGlobalDTO judgeGlobalDTO,
                                                       long maxTime,
                                                       long maxMemory) {
        long userCompletedAt = userRes.getLong("completedAt", 0L);
        long validatorCompletedAt = valRes.getLong("completedAt", 0L);
        if (userCompletedAt <= 0 || validatorCompletedAt <= 0) {
            return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                    String.format("[Pass %d] Interactive Multi-Pass requires the USTS-OJ sandbox.", pass));
        }
        if (valRes.getLong("pipeOverflowAt", 0L) > 0) {
            return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                    String.format("[Pass %d] Validator output limit exceeded.", pass));
        }
        long userOverflowAt = userRes.getLong("pipeOverflowAt", 0L);
        boolean validatorTimedOut = Boolean.TRUE.equals(valRes.getBool("interactionTimedOut"));
        boolean validatorAccepted = "Nonzero Exit Status".equals(valRes.getStr("originalStatus"))
                && Objects.equals(valRes.getInt("exitStatus"), VALIDATOR_EXIT_AC);
        if (!validatorAccepted && !validatorTimedOut && validatorCompletedAt < userCompletedAt
                && (userOverflowAt == 0 || validatorCompletedAt < userOverflowAt)) {
            return null;
        }
        if (userOverflowAt > 0) {
            return buildResult(Constants.Judge.STATUS_RUNTIME_ERROR.getStatus(), maxTime, maxMemory,
                    String.format("[Pass %d] The output character length of the program exceeds the limit", pass));
        }
        boolean userTimedOut = Boolean.TRUE.equals(userRes.getBool("interactionTimedOut"));
        if (userTimedOut) {
            return buildResult(Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(), maxTime, maxMemory,
                    String.format("[Pass %d] Time Limit Exceeded (Interaction wall-clock limit exceeded)", pass));
        }
        JSONObject userFailure = checkUserPassFailure(pass, passResult, judgeGlobalDTO, maxTime, maxMemory);
        if (userFailure != null) {
            return userFailure;
        }
        if (validatorTimedOut) {
            return buildResult(Constants.Judge.STATUS_SYSTEM_ERROR.getStatus(), maxTime, maxMemory,
                    String.format("[Pass %d] Validator exceeded the wall-clock limit.", pass));
        }
        return null;
    }

    private JSONObject checkUserPassFailure(int pass,
                                            PassResult passResult,
                                            JudgeGlobalDTO judgeGlobalDTO,
                                            long maxTime,
                                            long maxMemory) {
        Integer passStatus = passResult.getStatus();
        long passTime = passResult.getTimeMs() != null ? passResult.getTimeMs() : 0L;
        long passMemory = passResult.getMemoryKb() != null ? passResult.getMemoryKb() : 0L;

        if (Objects.equals(passStatus, Constants.Judge.STATUS_ACCEPTED.getStatus())) {
            if (judgeGlobalDTO.getMaxTime() != null && passTime > judgeGlobalDTO.getMaxTime()) {
                return buildResult(Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(), maxTime, maxMemory,
                        String.format("[Pass %d] Time Limit Exceeded", pass));
            }
            if (judgeGlobalDTO.getMaxMemory() != null && passMemory > judgeGlobalDTO.getMaxMemory() * 1024L) {
                return buildResult(Constants.Judge.STATUS_MEMORY_LIMIT_EXCEEDED.getStatus(), maxTime, maxMemory,
                        String.format("[Pass %d] Memory Limit Exceeded", pass));
            }
            return null;
        }

        if (Objects.equals(passStatus, Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus())) {
            return buildResult(Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(), maxTime, maxMemory,
                    String.format("[Pass %d] Time Limit Exceeded", pass));
        }

        if (Objects.equals(passStatus, Constants.Judge.STATUS_MEMORY_LIMIT_EXCEEDED.getStatus())) {
            return buildResult(Constants.Judge.STATUS_MEMORY_LIMIT_EXCEEDED.getStatus(), maxTime, maxMemory,
                    String.format("[Pass %d] Memory Limit Exceeded", pass));
        }

        Long exitCode = passResult.getExitCode();
        if (exitCode != null && exitCode != 0L) {
            String errMsg;
            if (exitCode > 0 && exitCode < SandboxRun.signals.size()) {
                errMsg = String.format("[Pass %d] The program return exit status code: %s (%s)",
                        pass, exitCode, SandboxRun.signals.get(exitCode.intValue()));
            } else {
                errMsg = String.format("[Pass %d] The program return exit status code: %s", pass, exitCode);
            }
            return buildResult(Constants.Judge.STATUS_RUNTIME_ERROR.getStatus(), maxTime, maxMemory, errMsg);
        }

        int finalStatus = passStatus != null ? passStatus : Constants.Judge.STATUS_SYSTEM_ERROR.getStatus();
        String errMsg = null;
        if ("Output Limit Exceeded".equals(passResult.getOriginalStatus())) {
            errMsg = String.format("[Pass %d] The output character length of the program exceeds the limit", pass);
        } else if (!StringUtils.isEmpty(passResult.getOriginalStatus())) {
            errMsg = String.format("[Pass %d] %s", pass, passResult.getOriginalStatus());
        }
        return buildResult(finalStatus, maxTime, maxMemory, errMsg);
    }

    private void logJudgeDiagnostics(Long problemId, int pass, String outcome, String judgeMessage, String valStderr) {
        if (!StringUtils.isEmpty(judgeMessage) || !StringUtils.isEmpty(valStderr)) {
            log.info("[MultiPass] problemId={}, pass={}, outcome={}, judgeMessage={}, validatorStderr={}",
                    problemId, pass, outcome, truncateForLog(judgeMessage), truncateForLog(valStderr));
        }
    }

    private String truncateForLog(String text) {
        if (StringUtils.isEmpty(text)) {
            return "";
        }
        String trimmed = text.trim();
        return trimmed.length() > 1024 ? trimmed.substring(0, 1024) + "...(truncated)" : trimmed;
    }

    private int normalizeMaxPasses(Integer maxPasses) {
        if (maxPasses == null || maxPasses < MIN_PASSES) {
            return MIN_PASSES;
        }
        return Math.min(maxPasses, MAX_PASSES_LIMIT);
    }

    private JSONObject buildResult(int status, long time, long memory, String errMsg) {
        JSONObject result = new JSONObject();
        result.set("status", status);
        result.set("time", time);
        result.set("memory", memory);
        if (!StringUtils.isEmpty(errMsg)) {
            result.set("errMsg", errMsg.substring(0, Math.min(MAX_ERR_MSG_LEN, errMsg.length())));
        }
        return result;
    }

    @Override
    public JSONArray judgeCase(JudgeDTO judgeDTO, JudgeGlobalDTO judgeGlobalDTO) throws SystemError {
        return null;
    }

    @Override
    public JSONObject checkResult(SandBoxRes sandBoxRes, JudgeDTO judgeDTO, JudgeGlobalDTO judgeGlobalDTO) throws SystemError {
        return null;
    }

    @Override
    public JSONObject checkMultipleResult(SandBoxRes userSandBoxRes, SandBoxRes interactiveSandBoxRes, JudgeDTO judgeDTO, JudgeGlobalDTO judgeGlobalDTO) {
        return null;
    }
}
