package top.hcode.hoj.judge.task;

import lombok.Builder;
import lombok.Data;

/**
 * 单轮选手程序运行的结构化结果。
 */
@Data
@Builder
public class PassResult {

    private Integer status;

    private String originalStatus;

    private Long exitCode;

    private Long timeMs;

    private Long memoryKb;

    private String stderr;

    private String userOutFileId;
}
