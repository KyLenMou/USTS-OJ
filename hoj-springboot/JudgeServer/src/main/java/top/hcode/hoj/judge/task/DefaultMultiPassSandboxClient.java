package top.hcode.hoj.judge.task;

import cn.hutool.json.JSONArray;
import org.springframework.stereotype.Component;
import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.judge.SandboxRun;

import java.util.List;

/**
 * MultiPassSandboxClient 默认实现，委托给 SandboxRun。
 */
@Component
public class DefaultMultiPassSandboxClient implements MultiPassSandboxClient {

    @Override
    public JSONArray runUserPass(List<String> args,
                                 List<String> envs,
                                 String testCaseInputPath,
                                 String nextPassInFileId,
                                 Long testTime,
                                 Long maxMemory,
                                 Long maxOutputSize,
                                 Integer maxStack,
                                 String exeName,
                                 String userFileId,
                                 String userFileContent) throws SystemError {
        return SandboxRun.multiPassUserRun(
                args,
                envs,
                testCaseInputPath,
                nextPassInFileId,
                testTime,
                maxMemory,
                maxOutputSize,
                maxStack,
                exeName,
                userFileId,
                userFileContent
        );
    }

    @Override
    public JSONArray runValidatorPass(List<String> validatorEnvs,
                                      String validatorExeSrc,
                                      String validatorExeName,
                                      String testCaseInputPath,
                                      String nextPassInFileId,
                                      String testCaseOutputPath,
                                      String userOutFileId,
                                      String feedbackTarFileId) throws SystemError {
        return SandboxRun.multiPassValidatorRun(
                validatorEnvs,
                validatorExeSrc,
                validatorExeName,
                testCaseInputPath,
                nextPassInFileId,
                testCaseOutputPath,
                userOutFileId,
                feedbackTarFileId
        );
    }

    @Override
    public JSONArray runInteractivePass(List<String> userArgs,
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
        return SandboxRun.multiPassInteractiveRun(
                userArgs,
                userEnvs,
                userExeName,
                userFileId,
                userFileContent,
                testTime,
                maxMemory,
                maxOutputSize,
                maxStack,
                validatorEnvs,
                validatorExeSrc,
                validatorExeName,
                testCaseInputPath,
                nextPassInFileId,
                testCaseOutputPath,
                feedbackTarFileId
        );
    }

    @Override
    public void delFileSafe(String fileId) {
        SandboxRun.delFileSafe(fileId);
    }
}
