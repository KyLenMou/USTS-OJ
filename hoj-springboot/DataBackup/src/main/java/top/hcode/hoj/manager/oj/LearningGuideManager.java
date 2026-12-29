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
    private static final long WEAK_TAG_WINDOW_MS = 30L * 24 * 3600 * 1000;
    private static final int WEAK_TAG_FAIL_THRESHOLD = 2;
    private static final int MAX_IN_CLAUSE_SIZE = 500;

    private static final List<Integer> NON_ATTEMPT_JUDGE_STATUSES = Arrays.asList(
            Constants.Judge.STATUS_ACCEPTED.getStatus(),
            Constants.Judge.STATUS_CANCELLED.getStatus(),
            Constants.Judge.STATUS_SUBMITTED_FAILED.getStatus(),
            Constants.Judge.STATUS_NULL.getStatus()
    );

    private static final List<Integer> FAIL_JUDGE_STATUSES = Arrays.asList(
            Constants.Judge.STATUS_WRONG_ANSWER.getStatus(),
            Constants.Judge.STATUS_TIME_LIMIT_EXCEEDED.getStatus(),
            Constants.Judge.STATUS_MEMORY_LIMIT_EXCEEDED.getStatus(),
            Constants.Judge.STATUS_RUNTIME_ERROR.getStatus()
    );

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
        if (stages == null) {
            stages = Collections.emptyList();
        }

        Set<Long> activeStageIds = stages.stream()
                .map(LearningStage::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, List<Long>> rawPrereqsById = new HashMap<>();
        List<LearningNode> nodes = Collections.emptyList();
        if (!activeStageIds.isEmpty()) {
            List<LearningNode> queriedNodes = learningNodeEntityService.list(
                    new QueryWrapper<LearningNode>()
                            .orderByAsc("sort_order", "id")
            );
            if (!CollectionUtils.isEmpty(queriedNodes)) {
                List<LearningNode> activeNodes = new ArrayList<>();
                for (LearningNode n : queriedNodes) {
                    if (n == null) {
                        continue;
                    }
                    if (n.getId() != null) {
                        rawPrereqsById.put(n.getId(), parseLongIds(n.getPrerequisiteIds()));
                    }
                    if (Boolean.TRUE.equals(n.getStatus()) && activeStageIds.contains(n.getStageId())) {
                        activeNodes.add(n);
                    }
                }
                nodes = activeNodes;
            }
        }

        Set<Long> activeNodeIds = nodes.stream()
                .map(LearningNode::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        ResolvedNodeData resolvedData = resolveNodeProblems(nodes);
        Map<Long, List<ResolvedProblem>> nodeProblemsMap = resolvedData.nodeProblemsMap;

        Set<Long> allNodePids = new LinkedHashSet<>();
        for (List<ResolvedProblem> list : nodeProblemsMap.values()) {
            for (ResolvedProblem rp : list) {
                allNodePids.add(rp.problem.getId());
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
        Map<Long, Map<Long, Integer>> recentFailsByTag = Collections.emptyMap();

        if (authenticated) {
            solvedPids = loadSolvedPids(uid);
            if (!allNodePids.isEmpty()) {
                attemptedNodePids = loadAttemptedPids(uid, allNodePids, solvedPids);
            }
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
        Set<Long> doneNodeIds = new HashSet<>();
        int doneNodeCount = 0;
        int totalNodeCount = 0;

        for (LearningStage stage : stages) {
            List<LearningNode> stageNodes = nodesByStage.getOrDefault(stage.getId(), Collections.emptyList());
            List<LearningGuideVO.NodeVO> nodeVOs = new ArrayList<>();

            for (LearningNode node : stageNodes) {
                totalNodeCount++;
                List<ResolvedProblem> nodeProblems = nodeProblemsMap.getOrDefault(node.getId(), Collections.emptyList());

                List<LearningGuideVO.ProblemItemVO> problemItems = new ArrayList<>();
                int nodeAc = 0;
                boolean nodeAttempted = false;
                for (ResolvedProblem rp : nodeProblems) {
                    Problem p = rp.problem;
                    String pStatus;
                    if (solvedPids.contains(p.getId())) {
                        pStatus = "ac";
                        nodeAc++;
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
                            .setTrainingId(rp.trainingId)
                            .setUserStatus(pStatus));
                }

                // 按题目 ID 去重统计节点关联标签的已通过题数与近期失败提交次数，避免多标签同题重复累加
                List<Long> nodeTagIds = nodeTagIdMap.getOrDefault(node.getId(), Collections.emptyList());
                Set<Long> tagMatchedSolvedPids = new HashSet<>();
                Map<Long, Integer> nodeFailedPidCounts = new HashMap<>();
                for (Long tid : nodeTagIds) {
                    tagMatchedSolvedPids.addAll(solvedPidsByTag.getOrDefault(tid, Collections.emptySet()));
                    Map<Long, Integer> pidFails = recentFailsByTag.getOrDefault(tid, Collections.emptyMap());
                    for (Map.Entry<Long, Integer> entry : pidFails.entrySet()) {
                        nodeFailedPidCounts.putIfAbsent(entry.getKey(), entry.getValue());
                    }
                }
                int tagAcCount = tagMatchedSolvedPids.size();
                int recentTagFails = 0;
                for (int cnt : nodeFailedPidCounts.values()) {
                    recentTagFails += cnt;
                }

                int passThreshold = (node.getPassThreshold() != null && node.getPassThreshold() >= 1 && node.getPassThreshold() <= 100)
                        ? node.getPassThreshold() : DEFAULT_PASS_THRESHOLD;
                int tagTarget = (node.getTagMasteryTarget() != null && node.getTagMasteryTarget() > 0)
                        ? node.getTagMasteryTarget() : 0;
                int effectiveTagTarget = !nodeTagIds.isEmpty() ? tagTarget : 0;

                int nodeTotal = problemItems.size();
                int progress;
                if (nodeTotal > 0) {
                    progress = Math.min(100, (int) Math.round(nodeAc * 100.0 / nodeTotal));
                } else if (effectiveTagTarget > 0) {
                    progress = Math.min(100, (int) Math.round(tagAcCount * 100.0 / effectiveTagTarget));
                } else {
                    progress = 0;
                }

                int requiredCount = computeRequiredCount(nodeTotal, passThreshold, effectiveTagTarget);

                boolean clearedByProblems = nodeTotal > 0 && progress >= passThreshold;
                boolean clearedByTags = effectiveTagTarget > 0 && tagAcCount >= effectiveTagTarget;
                boolean masteredByTags = clearedByTags && !clearedByProblems;

                String nodeStatus;
                if (clearedByProblems || clearedByTags) {
                    nodeStatus = "done";
                    doneNodeCount++;
                    if (node.getId() != null) {
                        doneNodeIds.add(node.getId());
                    }
                } else if (nodeAc > 0 || nodeAttempted) {
                    nodeStatus = "doing";
                } else {
                    nodeStatus = "todo";
                }

                boolean weakHint = !"done".equals(nodeStatus) && recentTagFails >= WEAK_TAG_FAIL_THRESHOLD;

                Long validNodeTrainingId = (node.getTrainingId() != null && resolvedData.validTrainingIds.contains(node.getTrainingId()))
                        ? node.getTrainingId() : null;
                List<Long> visiblePrereqIds = resolveVisiblePrerequisites(
                        node.getId(), node.getPrerequisiteIds(), activeNodeIds, rawPrereqsById
                );

                int minDoneNodes = (node.getMinDoneNodes() != null && node.getMinDoneNodes() > 0)
                        ? node.getMinDoneNodes() : 0;

                nodeVOs.add(new LearningGuideVO.NodeVO()
                        .setId(node.getId())
                        .setStageId(node.getStageId())
                        .setTitle(node.getTitle())
                        .setBrief(node.getBrief())
                        .setDifficulty(node.getDifficulty())
                        .setEstHours(node.getEstHours())
                        .setTrainingId(validNodeTrainingId)
                        .setProblemIds(node.getProblemIds())
                        .setTagIds(node.getTagIds())
                        .setPrerequisiteIds(visiblePrereqIds)
                        .setMinDoneNodes(minDoneNodes)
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
                        .setRequiredCount(requiredCount)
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
                    .setSortOrder(stage.getSortOrder())
                    .setStatus(stage.getStatus())
                    .setNodes(nodeVOs));
        }

        // 基于全图已完成节点集合与已完成节点总数门槛计算每个节点的解锁状态（支持跨分支依赖 + 完成节点数解锁）
        for (LearningGuideVO.StageVO stageVO : stageVOs) {
            for (LearningGuideVO.NodeVO nodeVO : stageVO.getNodes()) {
                boolean prereqsMet = true;
                for (Long preId : nodeVO.getPrerequisiteIds()) {
                    if (!doneNodeIds.contains(preId)) {
                        prereqsMet = false;
                        break;
                    }
                }
                int minDone = nodeVO.getMinDoneNodes() != null ? nodeVO.getMinDoneNodes() : 0;
                int otherDoneCount = "done".equals(nodeVO.getUserStatus())
                        ? Math.max(0, doneNodeCount - 1)
                        : doneNodeCount;
                boolean unlocked = prereqsMet && otherDoneCount >= minDone;
                nodeVO.setUnlocked(unlocked);
                // 纯标签折算节点仅在开启了有效标签阈值、前置与完成节点数均已解锁且已有同标签 AC 时进入学习中，
                // 避免标签折算关闭 (target=0) 或全站偶然过题让未解锁高阶节点越级进入学习中
                if ("todo".equals(nodeVO.getUserStatus())
                        && unlocked
                        && nodeVO.getTotalCount() == 0
                        && nodeVO.getRequiredCount() > 0
                        && nodeVO.getTagAcCount() != null
                        && nodeVO.getTagAcCount() > 0) {
                    nodeVO.setUserStatus("doing");
                }
            }
        }

        // 计算技能树 DAG 推荐节点与下一步行动（已解锁节点优先，已绑定任务节点优先于待绑题空节点）
        LearningGuideVO.NextActionVO nextAction = null;
        LearningGuideVO.StageVO lastNonEmptyStage = null;
        LearningGuideVO.StageVO recStage = null;
        LearningGuideVO.NodeVO recNode = null;
        int bestPriority = Integer.MAX_VALUE;

        for (LearningGuideVO.StageVO stageVO : stageVOs) {
            if (!stageVO.getNodes().isEmpty()) {
                lastNonEmptyStage = stageVO;
                for (LearningGuideVO.NodeVO nodeVO : stageVO.getNodes()) {
                    if ("done".equals(nodeVO.getUserStatus())) {
                        continue;
                    }
                    int priority = recommendPriority(nodeVO);
                    if (priority < bestPriority) {
                        bestPriority = priority;
                        recStage = stageVO;
                        recNode = nodeVO;
                    }
                }
            }
        }

        if (recStage != null && recNode != null) {
            nextAction = buildNextAction(recStage, recNode);
        } else if (lastNonEmptyStage != null) {
            nextAction = new LearningGuideVO.NextActionVO()
                    .setStageId(lastNonEmptyStage.getId())
                    .setStageCode(lastNonEmptyStage.getCode())
                    .setStageTitle(lastNonEmptyStage.getTitle())
                    .setReason("all_done");
        } else if (!stageVOs.isEmpty()) {
            LearningGuideVO.StageVO fallbackStage = stageVOs.get(0);
            nextAction = new LearningGuideVO.NextActionVO()
                    .setStageId(fallbackStage.getId())
                    .setStageCode(fallbackStage.getCode())
                    .setStageTitle(fallbackStage.getTitle())
                    .setReason("open_node");
        }

        return new LearningGuideVO()
                .setAuthenticated(authenticated)
                .setUsername(username)
                .setTotalAcCount(solvedPids.size())
                .setDoneNodeCount(doneNodeCount)
                .setTotalNodeCount(totalNodeCount)
                .setNextAction(nextAction)
                .setStages(stageVOs);
    }

    private static int recommendPriority(LearningGuideVO.NodeVO nodeVO) {
        boolean unlocked = Boolean.TRUE.equals(nodeVO.getUnlocked());
        boolean doing = "doing".equals(nodeVO.getUserStatus());
        boolean attempted = hasAttemptedProblem(nodeVO);
        boolean actionable = nodeVO.getRequiredCount() != null && nodeVO.getRequiredCount() > 0;
        if (unlocked && doing && attempted) {
            return 1;
        }
        if (unlocked && doing) {
            return 2;
        }
        if (unlocked && actionable) {
            return 3;
        }
        if (doing && attempted) {
            return 4;
        }
        if (doing) {
            return 5;
        }
        if (unlocked) {
            return 6;
        }
        if (actionable) {
            return 7;
        }
        return 8;
    }

    private static List<Long> resolveVisiblePrerequisites(Long selfId,
                                                          String prerequisiteCsv,
                                                          Set<Long> activeNodeIds,
                                                          Map<Long, List<Long>> rawPrereqsById) {
        List<Long> directIds = parseLongIds(prerequisiteCsv);
        if (directIds.isEmpty()) {
            return Collections.emptyList();
        }
        Set<Long> visible = new LinkedHashSet<>();
        Set<Long> visitedHidden = new HashSet<>();
        if (selfId != null) {
            visitedHidden.add(selfId);
        }
        collectVisiblePrerequisites(directIds, selfId, activeNodeIds, rawPrereqsById, visitedHidden, visible);
        return new ArrayList<>(visible);
    }

    private static void collectVisiblePrerequisites(List<Long> candidates,
                                                    Long selfId,
                                                    Set<Long> activeNodeIds,
                                                    Map<Long, List<Long>> rawPrereqsById,
                                                    Set<Long> visitedHidden,
                                                    Set<Long> visible) {
        for (Long pid : candidates) {
            if (pid == null || Objects.equals(pid, selfId)) {
                continue;
            }
            if (activeNodeIds.contains(pid)) {
                visible.add(pid);
            } else if (rawPrereqsById.containsKey(pid) && visitedHidden.add(pid)) {
                collectVisiblePrerequisites(
                        rawPrereqsById.getOrDefault(pid, Collections.emptyList()),
                        selfId,
                        activeNodeIds,
                        rawPrereqsById,
                        visitedHidden,
                        visible
                );
            }
        }
    }

    private static int computeRequiredCount(int nodeTotal, int passThreshold, int tagTarget) {
        if (nodeTotal > 0) {
            for (int k = 1; k <= nodeTotal; k++) {
                if (Math.min(100, (int) Math.round(k * 100.0 / nodeTotal)) >= passThreshold) {
                    return k;
                }
            }
            return nodeTotal;
        }
        return Math.max(0, tagTarget);
    }

    private static boolean hasAttemptedProblem(LearningGuideVO.NodeVO nodeVO) {
        if (nodeVO == null || CollectionUtils.isEmpty(nodeVO.getProblems())) {
            return false;
        }
        for (LearningGuideVO.ProblemItemVO p : nodeVO.getProblems()) {
            if ("attempted".equals(p.getUserStatus())) {
                return true;
            }
        }
        return false;
    }

    private LearningGuideVO.NextActionVO buildNextAction(LearningGuideVO.StageVO stageVO, LearningGuideVO.NodeVO targetNode) {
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
        Long actionTrainingId = picked != null ? picked.getTrainingId() : targetNode.getTrainingId();

        return new LearningGuideVO.NextActionVO()
                .setStageId(stageVO.getId())
                .setStageCode(stageVO.getCode())
                .setStageTitle(stageVO.getTitle())
                .setNodeId(targetNode.getId())
                .setNodeTitle(targetNode.getTitle())
                .setProblemId(picked != null ? picked.getProblemId() : null)
                .setProblemTitle(picked != null ? picked.getTitle() : null)
                .setTrainingId(actionTrainingId)
                .setReason(reason);
    }

    private ResolvedNodeData resolveNodeProblems(List<LearningNode> nodes) {
        if (CollectionUtils.isEmpty(nodes)) {
            return new ResolvedNodeData(Collections.emptySet(), Collections.emptyMap());
        }

        Set<Long> trainingIds = nodes.stream()
                .map(LearningNode::getTrainingId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Set<Long> validTrainingIds = new HashSet<>();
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
            if (!CollectionUtils.isEmpty(publicTrainings)) {
                for (Training tr : publicTrainings) {
                    if (tr != null
                            && Boolean.TRUE.equals(tr.getStatus())
                            && Constants.Training.AUTH_PUBLIC.getValue().equals(tr.getAuth())
                            && !Boolean.TRUE.equals(tr.getIsGroup())) {
                        validTrainingIds.add(tr.getId());
                    }
                }
            }

            if (!validTrainingIds.isEmpty()) {
                List<TrainingProblem> tps = trainingProblemEntityService.list(
                        new QueryWrapper<TrainingProblem>()
                                .in("tid", validTrainingIds)
                                .orderByAsc("`rank`", "id")
                );
                if (!CollectionUtils.isEmpty(tps)) {
                    for (TrainingProblem tp : tps) {
                        if (tp != null && validTrainingIds.contains(tp.getTid())) {
                            trainingProblemsByTid.computeIfAbsent(tp.getTid(), k -> new ArrayList<>()).add(tp);
                            trainingPids.add(tp.getPid());
                        }
                    }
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
            List<Problem> list = queryInBatches(trainingPids, MAX_IN_CLAUSE_SIZE, batch ->
                    problemEntityService.list(
                            new QueryWrapper<Problem>()
                                    .select("id", "problem_id", "title", "difficulty", "auth", "is_group")
                                    .in("id", batch)
                                    .eq("auth", 1)
                                    .and(w -> w.eq("is_group", false).or().isNull("is_group"))
                    )
            );
            for (Problem p : list) {
                if (p != null && Objects.equals(p.getAuth(), 1) && !Boolean.TRUE.equals(p.getIsGroup())) {
                    problemById.put(p.getId(), p);
                }
            }
        }

        Map<String, Problem> problemByDisplayId = new HashMap<>();
        if (!manualDisplayIds.isEmpty()) {
            List<Problem> list = queryInBatches(manualDisplayIds, MAX_IN_CLAUSE_SIZE, batch ->
                    problemEntityService.list(
                            new QueryWrapper<Problem>()
                                    .select("id", "problem_id", "title", "difficulty", "auth", "is_group")
                                    .in("problem_id", batch)
                                    .eq("auth", 1)
                                    .and(w -> w.eq("is_group", false).or().isNull("is_group"))
                    )
            );
            for (Problem p : list) {
                if (p != null && Objects.equals(p.getAuth(), 1) && !Boolean.TRUE.equals(p.getIsGroup())) {
                    problemByDisplayId.put(p.getProblemId(), p);
                }
            }
        }

        Map<Long, List<ResolvedProblem>> result = new HashMap<>();
        for (LearningNode node : nodes) {
            Map<Long, ResolvedProblem> dedup = new LinkedHashMap<>();
            Long tid = node.getTrainingId();
            if (tid != null && validTrainingIds.contains(tid)) {
                for (TrainingProblem tp : trainingProblemsByTid.getOrDefault(tid, Collections.emptyList())) {
                    Problem p = problemById.get(tp.getPid());
                    if (p != null) {
                        dedup.putIfAbsent(p.getId(), new ResolvedProblem(p, tid));
                    }
                }
            }
            for (String displayId : nodeManualIds.getOrDefault(node.getId(), Collections.emptyList())) {
                Problem p = problemByDisplayId.get(displayId);
                if (p != null) {
                    // 手工补充题若不属于该题单，则 trainingId 置空，避免跳入题单提交时报空指针
                    dedup.putIfAbsent(p.getId(), new ResolvedProblem(p, null));
                }
            }
            result.put(node.getId(), new ArrayList<>(dedup.values()));
        }
        return new ResolvedNodeData(validTrainingIds, result);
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
        // 严格限定非比赛 (cid = 0) 且非团队 (gid IS NULL) 的公开题库提交，防止封榜 OI 比赛判题结果侧信道泄露
        List<Judge> judges = queryInBatches(unsolvedCandidates, MAX_IN_CLAUSE_SIZE, batch ->
                judgeEntityService.list(
                        new QueryWrapper<Judge>()
                                .select("DISTINCT pid")
                                .eq("uid", uid)
                                .eq("cid", 0)
                                .isNull("gid")
                                .in("pid", batch)
                                .notIn("status", NON_ATTEMPT_JUDGE_STATUSES)
                )
        );
        if (CollectionUtils.isEmpty(judges)) {
            return Collections.emptySet();
        }
        return judges.stream()
                .filter(j -> j != null
                        && j.getPid() != null
                        && (j.getCid() == null || j.getCid() == 0L)
                        && j.getGid() == null
                        && (j.getStatus() == null || !NON_ATTEMPT_JUDGE_STATUSES.contains(j.getStatus())))
                .map(Judge::getPid)
                .collect(Collectors.toSet());
    }

    private Map<Long, Set<Long>> loadSolvedPidsByTag(Set<Long> tagIds, Set<Long> solvedPids) {
        if (CollectionUtils.isEmpty(tagIds) || CollectionUtils.isEmpty(solvedPids)) {
            return Collections.emptyMap();
        }
        List<ProblemTag> rows = queryInBatches(solvedPids, MAX_IN_CLAUSE_SIZE, batch ->
                problemTagEntityService.list(
                        new QueryWrapper<ProblemTag>()
                                .select("pid", "tid")
                                .in("tid", tagIds)
                                .in("pid", batch)
                )
        );
        if (CollectionUtils.isEmpty(rows)) {
            return Collections.emptyMap();
        }
        Map<Long, Set<Long>> map = new HashMap<>();
        for (ProblemTag pt : rows) {
            if (pt != null && pt.getPid() != null && pt.getTid() != null && solvedPids.contains(pt.getPid())) {
                map.computeIfAbsent(pt.getTid(), k -> new HashSet<>()).add(pt.getPid());
            }
        }
        return map;
    }

    private Map<Long, Map<Long, Integer>> loadRecentFailsByTag(String uid, Set<Long> tagIds, Set<Long> solvedPids) {
        Date since = new Date(System.currentTimeMillis() - WEAK_TAG_WINDOW_MS);
        // 严格限定非比赛 (cid = 0) 且非团队 (gid IS NULL) 的公开提交，防止比赛期间判题结果泄露
        List<Judge> failedJudges = judgeEntityService.list(
                new QueryWrapper<Judge>()
                        .select("pid")
                        .eq("uid", uid)
                        .eq("cid", 0)
                        .isNull("gid")
                        .in("status", FAIL_JUDGE_STATUSES)
                        .ge("submit_time", since)
        );
        if (CollectionUtils.isEmpty(failedJudges)) {
            return Collections.emptyMap();
        }
        Map<Long, Integer> failCountByPid = new HashMap<>();
        for (Judge j : failedJudges) {
            if (j != null
                    && j.getPid() != null
                    && (j.getCid() == null || j.getCid() == 0L)
                    && j.getGid() == null
                    && (j.getStatus() == null || FAIL_JUDGE_STATUSES.contains(j.getStatus()))
                    && !solvedPids.contains(j.getPid())) {
                failCountByPid.merge(j.getPid(), 1, Integer::sum);
            }
        }
        if (failCountByPid.isEmpty()) {
            return Collections.emptyMap();
        }
        List<ProblemTag> pts = queryInBatches(failCountByPid.keySet(), MAX_IN_CLAUSE_SIZE, batch ->
                problemTagEntityService.list(
                        new QueryWrapper<ProblemTag>()
                                .select("pid", "tid")
                                .in("tid", tagIds)
                                .in("pid", batch)
                )
        );
        if (CollectionUtils.isEmpty(pts)) {
            return Collections.emptyMap();
        }
        Map<Long, Map<Long, Integer>> failsByTag = new HashMap<>();
        for (ProblemTag pt : pts) {
            if (pt != null && pt.getPid() != null && pt.getTid() != null) {
                Integer count = failCountByPid.get(pt.getPid());
                if (count != null && count > 0) {
                    failsByTag.computeIfAbsent(pt.getTid(), k -> new HashMap<>()).put(pt.getPid(), count);
                }
            }
        }
        return failsByTag;
    }

    private static <T, R> List<R> queryInBatches(Collection<T> items,
                                                 int batchSize,
                                                 Function<List<T>, List<R>> fetcher) {
        if (CollectionUtils.isEmpty(items)) {
            return Collections.emptyList();
        }
        List<T> all = items instanceof List ? (List<T>) items : new ArrayList<>(items);
        if (all.size() <= batchSize) {
            List<R> rows = fetcher.apply(all);
            return rows != null ? rows : Collections.emptyList();
        }
        List<R> merged = new ArrayList<>();
        for (int i = 0; i < all.size(); i += batchSize) {
            List<R> part = fetcher.apply(all.subList(i, Math.min(i + batchSize, all.size())));
            if (!CollectionUtils.isEmpty(part)) {
                merged.addAll(part);
            }
        }
        return merged;
    }

    public static List<Long> parseLongIds(String csv) {
        if (StringUtils.isEmpty(csv)) {
            return Collections.emptyList();
        }
        Set<Long> dedup = new LinkedHashSet<>();
        for (String part : csv.split("[,，\\s]+")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                try {
                    long val = Long.parseLong(trimmed);
                    if (val > 0) {
                        dedup.add(val);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return new ArrayList<>(dedup);
    }

    public static List<String> parseStringIds(String csv) {
        if (StringUtils.isEmpty(csv)) {
            return Collections.emptyList();
        }
        Set<String> dedup = new LinkedHashSet<>();
        for (String part : csv.split("[,，\\s]+")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                dedup.add(trimmed);
            }
        }
        return new ArrayList<>(dedup);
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

    private static class ResolvedProblem {
        private final Problem problem;
        private final Long trainingId;

        private ResolvedProblem(Problem problem, Long trainingId) {
            this.problem = problem;
            this.trainingId = trainingId;
        }
    }

    private static class ResolvedNodeData {
        private final Set<Long> validTrainingIds;
        private final Map<Long, List<ResolvedProblem>> nodeProblemsMap;

        private ResolvedNodeData(Set<Long> validTrainingIds, Map<Long, List<ResolvedProblem>> nodeProblemsMap) {
            this.validTrainingIds = validTrainingIds;
            this.nodeProblemsMap = nodeProblemsMap;
        }
    }
}
