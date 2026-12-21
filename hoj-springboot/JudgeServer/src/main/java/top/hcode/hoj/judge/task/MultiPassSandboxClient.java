package top.hcode.hoj.judge.task;

import cn.hutool.json.JSONArray;
import top.hcode.hoj.common.exception.SystemError;

import java.util.List;

/**
 * Multi-Pass 沙箱调用抽象接口，用于解耦静态 SandboxRun 以便单元测试注入 Stub/Mock。
 */
public interface MultiPassSandboxClient {

    JSONArray runUserPass(List<String> args,
                          List<String> envs,
                          String testCaseInputPath,
                          String nextPassInFileId,
                          Long testTime,
                          Long maxMemory,
                          Long maxOutputSize,
                          Integer maxStack,
                          String exeName,
                          String userFileId,
                          String userFileContent) throws SystemError;

    JSONArray runValidatorPass(List<String> validatorEnvs,
                               String validatorExeSrc,
                               String validatorExeName,
                               String testCaseInputPath,
                               String nextPassInFileId,
                               String testCaseOutputPath,
                               String userOutFileId,
                               String feedbackTarFileId) throws SystemError;

    default JSONArray runInteractivePass(List<String> userArgs,
                                         List<String> userEnvs,
                                         String userExeName,
                                         String userFileId,
                                         String userFileContent,
                                         Long testTime,
                                         Long maxMemory,
                                         Long maxOutputSize,
                                         Integer maxStack,
                                         List<String> validatorEnvs,
                                         String validatorExeSrc,
                                         String validatorExeName,
                                         String testCaseInputPath,
                                         String nextPassInFileId,
                                         String testCaseOutputPath,
                                         String feedbackTarFileId) throws SystemError {
        throw new SystemError("Interactive Multi-Pass is not supported by this sandbox client.", null, null);
    }

    void delFileSafe(String fileId);
}
