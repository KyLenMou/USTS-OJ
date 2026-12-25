package top.hcode.hoj.pojo.vo;

import lombok.Data;
import lombok.experimental.Accessors;
import top.hcode.hoj.pojo.entity.guide.LearningNode;
import top.hcode.hoj.pojo.entity.guide.LearningStage;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

@Data
@Accessors(chain = true)
public class LearningGuideVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Boolean authenticated;

    private String username;

    private Integer totalAcCount;

    private Integer pathSolvedCount;

    private Integer pathTotalCount;

    private Integer doneNodeCount;

    private Integer totalNodeCount;

    private Long recommendedStageId;

    private OnboardingVO onboarding;

    private NextActionVO nextAction;

    private List<StageVO> stages = new ArrayList<>();

    @Data
    @Accessors(chain = true)
    public static class OnboardingVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private Boolean showOnboarding;
        private Boolean accountDone;
        private Boolean firstAcDone;
        private Boolean startedNodeDone;
        private String warmupProblemId;
        private String warmupProblemTitle;
        private Long warmupTrainingId;
    }

    @Data
    @Accessors(chain = true)
    public static class NextActionVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long stageId;
        private String stageCode;
        private String stageTitle;
        private Long nodeId;
        private String nodeTitle;
        private String problemId;
        private String problemTitle;
        private Long trainingId;
        /** continue_attempted | next_problem | open_node | all_done */
        private String reason;
    }

    @Data
    @Accessors(chain = true)
    public static class StageVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long id;
        private String code;
        private String title;
        private String subtitle;
        private String targetLevel;
        private Integer sortOrder;
        private Boolean status;
        private Integer acCount;
        private Integer totalCount;
        private Boolean allDone;
        private List<NodeVO> nodes = new ArrayList<>();
    }

    @Data
    @Accessors(chain = true)
    public static class NodeVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long id;
        private Long stageId;
        private String title;
        private String brief;
        private String difficulty;
        private String estHours;
        private Long trainingId;
        private String problemIds;
        private String tagIds;
        private List<Long> prerequisiteIds = new ArrayList<>();
        private List<String> objectives = new ArrayList<>();
        private String templateCpp;
        private String templatePython;
        private String templateJava;
        private String docLinks;
        private Integer passThreshold;
        private Integer tagMasteryTarget;
        private Integer sortOrder;
        private Boolean status;
        private Integer acCount;
        private Integer totalCount;
        private Integer requiredCount;
        private Integer tagAcCount;
        private Integer progress;
        /** todo | doing | done */
        private String userStatus;
        private Boolean unlocked;
        private Boolean masteredByTags;
        private Boolean weakHint;
        private List<ProblemItemVO> problems = new ArrayList<>();
    }

    @Data
    @Accessors(chain = true)
    public static class ProblemItemVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private Long id;
        private String problemId;
        private String title;
        private Integer difficulty;
        private Long trainingId;
        /** ac | attempted | todo */
        private String userStatus;
    }

    @Data
    @Accessors(chain = true)
    public static class AdminStageVO implements Serializable {
        private static final long serialVersionUID = 1L;
        private LearningStage stage;
        private List<LearningNode> nodes = new ArrayList<>();
    }
}
