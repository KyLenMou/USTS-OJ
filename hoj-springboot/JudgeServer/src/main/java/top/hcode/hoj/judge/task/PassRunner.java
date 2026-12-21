package top.hcode.hoj.judge.task;

import top.hcode.hoj.common.exception.SystemError;
import top.hcode.hoj.judge.entity.JudgeDTO;
import top.hcode.hoj.judge.entity.JudgeGlobalDTO;

/**
 * 单轮选手程序执行器抽象接口（预留后续扩展 multi-pass + interactive 能力）。
 */
public interface PassRunner {

    PassResult runPass(int pass,
                       JudgeDTO judgeDTO,
                       JudgeGlobalDTO judgeGlobalDTO,
                       String nextPassInFileId) throws SystemError;
}
