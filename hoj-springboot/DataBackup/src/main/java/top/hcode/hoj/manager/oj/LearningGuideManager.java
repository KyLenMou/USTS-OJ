package top.hcode.hoj.manager.oj;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import org.apache.shiro.SecurityUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import top.hcode.hoj.dao.guide.LearningNodeEntityService;
import top.hcode.hoj.dao.guide.LearningStageEntityService;
import top.hcode.hoj.dao.judge.JudgeEntityService;
import top.hcode.hoj.dao.problem.ProblemEntityService;
import top.hcode.hoj.dao.problem.ProblemTagEntityService;
import top.hcode.hoj.dao.training.TrainingEntityService;
import top.hcode.hoj.dao.training.TrainingProblemEntityService;
import top.hcode.hoj.dao.user.UserAcproblemEntityService;
import top.hcode.hoj.pojo.entity.guide.LearningNode;
import top.hcode.hoj.pojo.entity.guide.LearningStage;
import top.hcode.hoj.pojo.entity.judge.Judge;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.entity.problem.ProblemTag;
import top.hcode.hoj.pojo.entity.training.Training;
import top.hcode.hoj.pojo.entity.training.TrainingProblem;
import top.hcode.hoj.pojo.entity.user.UserAcproblem;
import top.hcode.hoj.pojo.vo.LearningGuideVO;
import top.hcode.hoj.shiro.AccountProfile;
import top.hcode.hoj.utils.Constants;

import javax.annotation.Resource;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class LearningGuideManager {

    private static final int DEFAULT_PASS_THRESHOLD = 75;
    private static final int ONBOARDING_HIDE_AC_THRESHOLD = 10;
    private static final long WEAK_TAG_WINDOW_MS = 30L * 24 * 3600 * 1000;
    private static final int WEAK_TAG_FAIL_THRESHOLD = 2;

    @Resource
    private LearningStageEntityService learningStageEntityService;

    @Resource
    private LearningNodeEntityService learningNodeEntityService;

    @Resource
    private TrainingEntityService trainingEntityService;

    @Resource
    private TrainingProblemEntityService trainingProblemEntityService;

    @Resource
    private ProblemEntityService problemEntityService;

    @Resource
    private ProblemTagEntityService problemTagEntityService;

    @Resource
    private UserAcproblemEntityService userAcproblemEntityService;

    @Resource
    private JudgeEntityService judgeEntityService;

    public LearningGuideVO getLearningGuide() {
        AccountProfile user = (AccountProfile) SecurityUtils.getSubject().getPrincipal();
        String uid = user != null ? user.getUid() : null;
        String username = user != null ? user.getUsername() : null;
        return getLearningGuide(uid, username);
    }

    public LearningGuideVO getLearningGuide(String uid, String username) {
        boolean authenticated = !StringUtils.isEmpty(uid);

        List<LearningStage> stages = learningStageEntityService.list(
                new QueryWrapper<LearningStage>()
                        .eq("status", true)
                        .orderByAsc("sort_order", "id")
        );
        List<LearningNode> nodes = learningNodeEntityService.list(
                new QueryWrapper<LearningNode>()
                        .eq("status", true)
                        .orderByAsc("sort_order", "id")
        );

        Map<Long, List<Problem>> nodeProblemsMap = resolveNodeProblems(nodes);

        Set<Long> allNodePids = new LinkedHashSet<>();
        for (List<Problem> list : nodeProblemsMap.values()) {
            for (Problem p : list) {
                allNodePids.add(p.getId());
            }
        }

        Set<Long> allConfiguredTagIds = new LinkedHashSet<>();
        Map<Long, List<Long>> nodeTagIdMap = new HashMap<>();
        for (LearningNode node : nodes) {
            List<Long> tids = parseLongIds(node.getTagIds());
            nodeTagIdMap.put(node.getId(), tids);
            allConfiguredTagIds.addAll(tids);
        }

        Set<Long> solvedPids = Collections.emptySet();
        Set<Long> attemptedNodePids = Collections.emptySet();
        Map<Long, Set<Long>> solvedPidsByTag = Collections.emptyMap();
        Map<Long, Integer> recentFailsByTag = Collections.emptyMap();

        if (authenticated) {
            solvedPids = loadSolvedPids(uid);
            attemptedNodePids = loadAttemptedPids(uid, allNodePids, solvedPids);
            if (!allConfiguredTagIds.isEmpty()) {
                solvedPidsByTag = loadSolvedPidsByTag(allConfiguredTagIds, solvedPids);
                recentFailsByTag = loadRecentFailsByTag(uid, allConfiguredTagIds, solvedPids);
            }
        }

        Map<Long, List<LearningNode>> nodesByStage = new LinkedHashMap<>();
        for (LearningNode node : nodes) {
            nodesByStage.computeIfAbsent(node.getStageId(), k -> new ArrayList<>()).add(node);
        }

        List<LearningGuideVO.StageVO> stageVOs = new ArrayList<>();
        Set<Long> uniquePathPids = new LinkedHashSet<>();
        Set<Long> uniquePathSolvedPids = new LinkedHashSet<>();
        int doneNodeCount = 0;
        int totalNodeCount = 0;
        boolean anyNodeStarted = false;
        String warmupProblemId = null;
        String warmupProblemTitle = null;

        for (LearningStage stage : stages) {
            List<LearningNode> stageNodes = nodesByStage.getOrDefault(stage.getId(), Collections.emptyList());
            List<LearningGuideVO.NodeVO> nodeVOs = new ArrayList<>();
            int stageAc = 0;
            int stageTotal = 0;
            boolean stageAllDone = !stageNodes.isEmpty();

            for (LearningNode node : stageNodes) {
                totalNodeCount++;
                List<Problem> nodeProblems = nodeProblemsMap.getOrDefault(node.getId(), Collections.emptyList());
                if (warmupProblemId == null && !nodeProblems.isEmpty()) {
                    warmupProblemId = nodeProblems.get(0).getProblemId();
                    warmupProblemTitle = nodeProblems.get(0).getTitle();
                }

                List<LearningGuideVO.ProblemItemVO> problemItems = new ArrayList<>();
                int nodeAc = 0;
                boolean nodeAttempted = false;
                for (Problem p : nodeProblems) {
                    uniquePathPids.add(p.getId());
                    String pStatus;
                    if (solvedPids.contains(p.getId())) {
                        pStatus = "ac";
                        nodeAc++;
                        uniquePathSolvedPids.add(p.getId());
                    } else if (attemptedNodePids.contains(p.getId())) {
                        pStatus = "attempted";
                        nodeAttempted = true;
                    } else {
                        pStatus = "todo";
                    }
                    problemItems.add(new LearningGuideVO.ProblemItemVO()
                            .setId(p.getId())
                            .setProblemId(p.getProblemId())
                            .setTitle(p.getTitle())
                            .setDifficulty(p.getDifficulty())
                            .setUserStatus(pStatus));
                }

                if (nodeAc > 0 || nodeAttempted) {
                    anyNodeStarted = true;
                }

                List<Long> nodeTagIds = nodeTagIdMap.getOrDefault(node.getId(), Collections.emptyList());
                Set<Long> tagMatchedSolvedPids = new HashSet<>();
                int recentTagFails = 0;
                for (Long tid : nodeTagIds) {
                    tagMatchedSolvedPids.addAll(solvedPidsByTag.getOrDefault(tid, Collections.emptySet()));
                    recentTagFails += recentFailsByTag.getOrDefault(tid, 0);
                }
                int tagAcCount = tagMatchedSolvedPids.size();

                int passThreshold = (node.getPassThreshold() != null && node.getPassThreshold() >= 1 && node.getPassThreshold() <= 100)
                        ? node.getPassThreshold() : DEFAULT_PASS_THRESHOLD;
                int tagTarget = (node.getTagMasteryTarget() != null && node.getTagMasteryTarget() > 0)
                        ? node.getTagMasteryTarget() : 0;

                int nodeTotal = problemItems.size();
                int progress;
                if (nodeTotal > 0) {
                    progress = Math.min(100, (int) Math.round(nodeAc * 100.0 / nodeTotal));
                } else if (tagTarget > 0) {
                    progress = Math.min(100, (int) Math.round(tagAcCount * 100.0 / tagTarget));
                } else {
                    progress = 0;
                }

                boolean clearedByProblems = nodeTotal > 0 && progress >= passThreshold;
                boolean clearedByTags = tagTarget > 0 && tagAcCount >= tagTarget;
                boolean masteredByTags = clearedByTags && !clearedByProblems;

                String nodeStatus;
                if (clearedByProblems || clearedByTags) {
                    nodeStatus = "done";
                    doneNodeCount++;
                } else if (nodeAc > 0 || nodeAttempted || tagAcCount > 0) {
                    nodeStatus = "doing";
                    stageAllDone = false;
                } else {
                    nodeStatus = "todo";
                    stageAllDone = false;
                }

                boolean weakHint = !"done".equals(nodeStatus) && recentTagFails >= WEAK_TAG_FAIL_THRESHOLD;

                stageAc += nodeAc;
                stageTotal += nodeTotal;

                nodeVOs.add(new LearningGuideVO.NodeVO()
                        .setId(node.getId())
                        .setStageId(node.getStageId())
                        .setTitle(node.getTitle())
                        .setBrief(node.getBrief())
                        .setDifficulty(node.getDifficulty())
                        .setEstHours(node.getEstHours())
                        .setTrainingId(node.getTrainingId())
                        .setProblemIds(node.getProblemIds())
                        .setTagIds(node.getTagIds())
                        .setPrerequisiteIds(parseLongIds(node.getPrerequisiteIds()))
                        .setObjectives(splitLines(node.getObjectives()))
                        .setTemplateCpp(node.getTemplateCpp())
                        .setTemplatePython(node.getTemplatePython())
                        .setTemplateJava(node.getTemplateJava())
                        .setDocLinks(node.getDocLinks())
                        .setPassThreshold(passThreshold)
                        .setTagMasteryTarget(tagTarget)
                        .setSortOrder(node.getSortOrder())
                        .setStatus(node.getStatus())
                        .setAcCount(nodeAc)
                        .setTotalCount(nodeTotal)
                        .setTagAcCount(tagAcCount)
                        .setProgress(progress)
                        .setUserStatus(nodeStatus)
                        .setMasteredByTags(masteredByTags)
                        .setWeakHint(weakHint)
                        .setProblems(problemItems));
            }

            stageVOs.add(new LearningGuideVO.StageVO()
                    .setId(stage.getId())
                    .setCode(stage.getCode())
                    .setTitle(stage.getTitle())
                    .setSubtitle(stage.getSubtitle())
                    .setTargetLevel(stage.getTargetLevel())
                    .setSortOrder(stage.getSortOrder())
                    .setStatus(stage.getStatus())
                    .setAcCount(stageAc)
                    .setTotalCount(stageTotal)
                    .setAllDone(stageAllDone)
                    .setNodes(nodeVOs));
        }

        // 计算推荐当前阶段与下一步行动
        Long recommendedStageId = null;
        LearningGuideVO.NextActionVO nextAction = null;

        for (LearningGuideVO.StageVO stageVO : stageVOs) {
            if (!Boolean.TRUE.equals(stageVO.getAllDone())) {
                recommendedStageId = stageVO.getId();
                nextAction = pickNextAction(stageVO);
                break;
            }
        }
        if (recommendedStageId == null && !stageVOs.isEmpty()) {
            LearningGuideVO.StageVO lastStage = stageVOs.get(stageVOs.size() - 1);
            recommendedStageId = lastStage.getId();
            nextAction = new LearningGuideVO.NextActionVO()
                    .setStageId(lastStage.getId())
                    .setStageCode(lastStage.getCode())
                    .setStageTitle(lastStage.getTitle())
                    .setReason("all_done");
        }

        boolean firstStageDone = !stageVOs.isEmpty() && Boolean.TRUE.equals(stageVOs.get(0).getAllDone());
        int totalAcCount = solvedPids.size();
        boolean showOnboarding = !authenticated || (totalAcCount < ONBOARDING_HIDE_AC_THRESHOLD && !firstStageDone);

        LearningGuideVO.OnboardingVO onboarding = new LearningGuideVO.OnboardingVO()
                .setShowOnboarding(showOnboarding)
                .setAccountDone(authenticated)
                .setFirstAcDone(totalAcCount >= 1)
                .setStartedNodeDone(anyNodeStarted)
                .setWarmupProblemId(warmupProblemId)
                .setWarmupProblemTitle(warmupProblemTitle);

        return new LearningGuideVO()
                .setAuthenticated(authenticated)
                .setUsername(username)
                .setTotalAcCount(totalAcCount)
                .setPathSolvedCount(uniquePathSolvedPids.size())
                .setPathTotalCount(uniquePathPids.size())
                .setDoneNodeCount(doneNodeCount)
                .setTotalNodeCount(totalNodeCount)
                .setRecommendedStageId(recommendedStageId)
                .setOnboarding(onboarding)
                .setNextAction(nextAction)
                .setStages(stageVOs);
    }

    private LearningGuideVO.NextActionVO pickNextAction(LearningGuideVO.StageVO stageVO) {
        LearningGuideVO.NodeVO targetNode = null;
        for (LearningGuideVO.NodeVO node : stageVO.getNodes()) {
            if (!"done".equals(node.getUserStatus())) {
                targetNode = node;
                break;
            }
        }
        if (targetNode == null && !stageVO.getNodes().isEmpty()) {
            targetNode = stageVO.getNodes().get(0);
        }
        if (targetNode == null) {
            return new LearningGuideVO.NextActionVO()
                    .setStageId(stageVO.getId())
                    .setStageCode(stageVO.getCode())
                    .setStageTitle(stageVO.getTitle())
                    .setReason("open_node");
        }

        // 优先推荐节点内已尝试未AC的题目，其次推荐第一道未开始题目
        LearningGuideVO.ProblemItemVO attempted = null;
        LearningGuideVO.ProblemItemVO firstTodo = null;
        for (LearningGuideVO.ProblemItemVO p : targetNode.getProblems()) {
            if ("attempted".equals(p.getUserStatus()) && attempted == null) {
                attempted = p;
            } else if ("todo".equals(p.getUserStatus()) && firstTodo == null) {
                firstTodo = p;
            }
        }
        LearningGuideVO.ProblemItemVO picked = attempted != null ? attempted : firstTodo;
        String reason = attempted != null ? "continue_attempted" : (firstTodo != null ? "next_problem" : "open_node");

        return new LearningGuideVO.NextActionVO()
                .setStageId(stageVO.getId())
                .setStageCode(stageVO.getCode())
                .setStageTitle(stageVO.getTitle())
                .setNodeId(targetNode.getId())
                .setNodeTitle(targetNode.getTitle())
                .setProblemId(picked != null ? picked.getProblemId() : null)
                .setProblemTitle(picked != null ? picked.getTitle() : null)
                .setReason(reason);
    }

    private Map<Long, List<Problem>> resolveNodeProblems(List<LearningNode> nodes) {
        if (CollectionUtils.isEmpty(nodes)) {
            return Collections.emptyMap();
        }

        Set<Long> trainingIds = nodes.stream()
                .map(LearningNode::getTrainingId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, List<TrainingProblem>> trainingProblemsByTid = new HashMap<>();
        Set<Long> trainingPids = new LinkedHashSet<>();

        if (!trainingIds.isEmpty()) {
            List<Training> publicTrainings = trainingEntityService.list(
                    new QueryWrapper<Training>()
                            .in("id", trainingIds)
                            .eq("status", true)
                            .eq("auth", Constants.Training.AUTH_PUBLIC.getValue())
                            .and(w -> w.eq("is_group", false).or().isNull("is_group"))
            );
            Set<Long> validTrainingIds = publicTrainings.stream()
                    .map(Training::getId)
                    .collect(Collectors.toSet());

            if (!validTrainingIds.isEmpty()) {
                List<TrainingProblem> tps = trainingProblemEntityService.list(
                        new QueryWrapper<TrainingProblem>()
                                .in("tid", validTrainingIds)
                                .orderByAsc("`rank`", "id")
                );
                for (TrainingProblem tp : tps) {
                    trainingProblemsByTid.computeIfAbsent(tp.getTid(), k -> new ArrayList<>()).add(tp);
                    trainingPids.add(tp.getPid());
                }
            }
        }

        Set<String> manualDisplayIds = new LinkedHashSet<>();
        Map<Long, List<String>> nodeManualIds = new HashMap<>();
        for (LearningNode node : nodes) {
            List<String> ids = parseStringIds(node.getProblemIds());
            nodeManualIds.put(node.getId(), ids);
            manualDisplayIds.addAll(ids);
        }

        Map<Long, Problem> problemById = new HashMap<>();
        if (!trainingPids.isEmpty()) {
            List<Problem> list = problemEntityService.list(
                    new QueryWrapper<Problem>()
                            .select("id", "problem_id", "title", "difficulty", "auth", "is_group")
                            .in("id", trainingPids)
                            .eq("auth", 1)
                            .and(w -> w.eq("is_group", false).or().isNull("is_group"))
            );
            for (Problem p : list) {
                problemById.put(p.getId(), p);
            }
        }

        Map<String, Problem> problemByDisplayId = new HashMap<>();
        if (!manualDisplayIds.isEmpty()) {
            List<Problem> list = problemEntityService.list(
                    new QueryWrapper<Problem>()
                            .select("id", "problem_id", "title", "difficulty", "auth", "is_group")
                            .in("problem_id", manualDisplayIds)
                            .eq("auth", 1)
                            .and(w -> w.eq("is_group", false).or().isNull("is_group"))
            );
            for (Problem p : list) {
                problemByDisplayId.put(p.getProblemId(), p);
            }
        }

        Map<Long, List<Problem>> result = new HashMap<>();
        for (LearningNode node : nodes) {
            Map<Long, Problem> dedup = new LinkedHashMap<>();
            if (node.getTrainingId() != null) {
                for (TrainingProblem tp : trainingProblemsByTid.getOrDefault(node.getTrainingId(), Collections.emptyList())) {
                    Problem p = problemById.get(tp.getPid());
                    if (p != null) {
                        dedup.putIfAbsent(p.getId(), p);
                    }
                }
            }
            for (String displayId : nodeManualIds.getOrDefault(node.getId(), Collections.emptyList())) {
                Problem p = problemByDisplayId.get(displayId);
                if (p != null) {
                    dedup.putIfAbsent(p.getId(), p);
                }
            }
            result.put(node.getId(), new ArrayList<>(dedup.values()));
        }
        return result;
    }

    private Set<Long> loadSolvedPids(String uid) {
        List<UserAcproblem> acList = userAcproblemEntityService.list(
                new QueryWrapper<UserAcproblem>()
                        .select("DISTINCT pid")
                        .eq("uid", uid)
        );
        if (CollectionUtils.isEmpty(acList)) {
            return Collections.emptySet();
        }
        return acList.stream()
                .map(UserAcproblem::getPid)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private Set<Long> loadAttemptedPids(String uid, Set<Long> candidatePids, Set<Long> solvedPids) {
        if (CollectionUtils.isEmpty(candidatePids)) {
            return Collections.emptySet();
        }
        List<Long> unsolvedCandidates = candidatePids.stream()
                .filter(pid -> !solvedPids.contains(pid))
                .collect(Collectors.toList());
        if (unsolvedCandidates.isEmpty()) {
            return Collections.emptySet();
        }
        List<Judge> judges = judgeEntityService.list(
                new QueryWrapper<Judge>()
                        .select("DISTINCT pid")
                        .eq("uid", uid)
                        .in("pid", unsolvedCandidates)
                        .ne("status", Constants.Judge.STATUS_ACCEPTED.getStatus())
        );
        if (CollectionUtils.isEmpty(judges)) {
            return Collections.emptySet();
        }
        return judges.stream()
                .map(Judge::getPid)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    private Map<Long, Set<Long>> loadSolvedPidsByTag(Set<Long> tagIds, Set<Long> solvedPids) {
        if (CollectionUtils.isEmpty(tagIds) || CollectionUtils.isEmpty(solvedPids)) {
            return Collections.emptyMap();
        }
        List<ProblemTag> rows = problemTagEntityService.list(
                new QueryWrapper<ProblemTag>()
                        .select("pid", "tid")
                        .in("tid", tagIds)
                        .in("pid", solvedPids)
        );
        Map<Long, Set<Long>> map = new HashMap<>();
        for (ProblemTag pt : rows) {
            map.computeIfAbsent(pt.getTid(), k -> new HashSet<>()).add(pt.getPid());
        }
        return map;
    }

    private Map<Long, Integer> loadRecentFailsByTag(String uid, Set<Long> tagIds, Set<Long> solvedPids) {
        Date since = new Date(System.currentTimeMillis() - WEAK_TAG_WINDOW_MS);
        List<Integer> failStatuses = Arrays.asList(
                Constants.Judge.STATUS_WRONG_ANSWER.getStatus(),
                Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(),
                Constants.Judge.STATUS_MEMORY_LIMIT_EXCEEDED.getStatus(),
                Constants.Judge.STATUS_RUNTIME_ERROR.getStatus()
        );
        List<Judge> failedJudges = judgeEntityService.list(
                new QueryWrapper<Judge>()
                        .select("pid")
                        .eq("uid", uid)
                        .in("status", failStatuses)
                        .ge("submit_time", since)
        );
        if (CollectionUtils.isEmpty(failedJudges)) {
            return Collections.emptyMap();
        }
        Map<Long, Integer> failCountByPid = new HashMap<>();
        for (Judge j : failedJudges) {
            if (j.getPid() != null && !solvedPids.contains(j.getPid())) {
                failCountByPid.merge(j.getPid(), 1, Integer::sum);
            }
        }
        if (failCountByPid.isEmpty()) {
            return Collections.emptyMap();
        }
        List<ProblemTag> pts = problemTagEntityService.list(
                new QueryWrapper<ProblemTag>()
                        .select("pid", "tid")
                        .in("tid", tagIds)
                        .in("pid", failCountByPid.keySet())
        );
        Map<Long, Integer> failsByTag = new HashMap<>();
        for (ProblemTag pt : pts) {
            failsByTag.merge(pt.getTid(), failCountByPid.getOrDefault(pt.getPid(), 0), Integer::sum);
        }
        return failsByTag;
    }

    public static List<Long> parseLongIds(String csv) {
        if (StringUtils.isEmpty(csv)) {
            return Collections.emptyList();
        }
        List<Long> res = new ArrayList<>();
        for (String part : csv.split("[,，\\s]+")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                try {
                    res.add(Long.parseLong(trimmed));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return res;
    }

    public static List<String> parseStringIds(String csv) {
        if (StringUtils.isEmpty(csv)) {
            return Collections.emptyList();
        }
        List<String> res = new ArrayList<>();
        for (String part : csv.split("[,，\\s]+")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                res.add(trimmed);
            }
        }
        return res;
    }

    private static List<String> splitLines(String text) {
        if (StringUtils.isEmpty(text)) {
            return Collections.emptyList();
        }
        List<String> res = new ArrayList<>();
        for (String line : text.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                res.add(trimmed);
            }
        }
        return res;
    }
}
