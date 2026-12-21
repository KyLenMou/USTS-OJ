package top.hcode.hoj.judge.task;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.judge.entity.JudgeDTO;
import top.hcode.hoj.judge.entity.JudgeGlobalDTO;
import top.hcode.hoj.judge.entity.LanguageConfig;
import top.hcode.hoj.util.JudgeUtils;

import java.util.List;

/**
 * 标准单轮选手程序执行器实现。
 */
@Component
public class StandardPassRunner implements PassRunner {

    private final MultiPassSandboxClient sandboxClient;

    @Autowired
    public StandardPassRunner(MultiPassSandboxClient sandboxClient) {
        this.sandboxClient = sandboxClient;
    }

    @Override
    public PassResult runPass(int pass,
                              JudgeDTO judgeDTO,
                              JudgeGlobalDTO judgeGlobalDTO,
                              String nextPassInFileId) throws SystemError {
        LanguageConfig runConfig = judgeGlobalDTO.getRunConfig();
        List<String> args = JudgeUtils.translateCommandline(runConfig.getRunCommand());

        JSONArray resultList = sandboxClient.runUserPass(
                args,
                runConfig.getRunEnvs(),
                judgeDTO.getTestCaseInputPath(),
                nextPassInFileId,
                judgeGlobalDTO.getTestTime(),
                judgeGlobalDTO.getMaxMemory(),
                judgeDTO.getMaxOutputSize(),
                judgeGlobalDTO.getMaxStack(),
                runConfig.getExeName(),
                judgeGlobalDTO.getUserFileId(),
                judgeGlobalDTO.getUserFileContent()
        );

        JSONObject userRes = (JSONObject) resultList.get(0);
        JSONObject files = userRes.getJSONObject("files");
        JSONObject fileIds = userRes.getJSONObject("fileIds");

        long timeNs = userRes.getLong("time", 0L);
        long memoryBytes = userRes.getLong("memory", 0L);

        return PassResult.builder()
                .status(userRes.getInt("status"))
                .originalStatus(userRes.getStr("originalStatus"))
                .exitCode(userRes.getLong("exitStatus", 0L))
                .timeMs(timeNs / 1_000_000L)
                .memoryKb(memoryBytes / 1024L)
                .stderr(files != null ? files.getStr("stderr") : null)
                .userOutFileId(fileIds != null ? fileIds.getStr("stdout") : null)
                .build();
    }
}
