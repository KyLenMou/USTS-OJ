package top.hcode.hoj.manager.admin.training;

import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.dao.guide.LearningNodeEntityService;
import top.hcode.hoj.dao.guide.LearningStageEntityService;
import top.hcode.hoj.dao.problem.ProblemEntityService;
import top.hcode.hoj.dao.problem.TagEntityService;
import top.hcode.hoj.dao.training.TrainingEntityService;
import top.hcode.hoj.manager.oj.LearningGuideManager;
import top.hcode.hoj.pojo.entity.guide.LearningNode;
import top.hcode.hoj.pojo.entity.guide.LearningStage;
import top.hcode.hoj.pojo.entity.problem.Problem;
import top.hcode.hoj.pojo.entity.problem.Tag;
import top.hcode.hoj.pojo.entity.training.Training;
import top.hcode.hoj.pojo.vo.LearningGuideVO;
import top.hcode.hoj.utils.Constants;

import javax.annotation.Resource;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

@Component
@Slf4j(topic = "hoj")
public class AdminLearningGuideManager {

    private static final int MAX_TEXT_BYTES = 65535;

    @Resource
    private LearningStageEntityService learningStageEntityService;

    @Resource
    private LearningNodeEntityService learningNodeEntityService;

    @Resource
    private TrainingEntityService trainingEntityService;

    @Resource
    private ProblemEntityService problemEntityService;

    @Resource
    private TagEntityService tagEntityService;

    public List<LearningGuideVO.AdminStageVO> getAdminLearningGuideList() {
        List<LearningStage> stages = learningStageEntityService.list(
                new QueryWrapper<LearningStage>().orderByAsc("sort_order", "id")
        );
        List<LearningNode> nodes = learningNodeEntityService.list(
                new QueryWrapper<LearningNode>().orderByAsc("sort_order", "id")
        );
        Map<Long, List<LearningNode>> byStage = new LinkedHashMap<>();
        Set<String> allDisplayIds = new LinkedHashSet<>();
        if (!CollectionUtils.isEmpty(nodes)) {
            for (LearningNode node : nodes) {
                byStage.computeIfAbsent(node.getStageId(), k -> new ArrayList<>()).add(node);
                allDisplayIds.addAll(LearningGuideManager.parseStringIds(node.getProblemIds()));
            }
        }
        Map<String, LearningGuideVO.ProblemItemVO> globalProblemMap = new HashMap<>();
        if (!allDisplayIds.isEmpty()) {
            List<Problem> problems = LearningGuideManager.queryInBatches(
                    allDisplayIds,
                    LearningGuideManager.MAX_IN_CLAUSE_SIZE,
                    batch -> problemEntityService.list(
                            new QueryWrapper<Problem>()
                                    .select("id", "problem_id", "title", "difficulty")
                                    .in("problem_id", batch)
                    )
            );
            if (!CollectionUtils.isEmpty(problems)) {
                for (Problem p : problems) {
                    if (p != null && !StringUtils.isEmpty(p.getProblemId())) {
                        globalProblemMap.put(p.getProblemId(), new LearningGuideVO.ProblemItemVO()
                                .setId(p.getId())
                                .setProblemId(p.getProblemId())
                                .setTitle(p.getTitle())
                                .setDifficulty(p.getDifficulty()));
                    }
                }
            }
        }
        List<LearningGuideVO.AdminStageVO> res = new ArrayList<>();
        if (!CollectionUtils.isEmpty(stages)) {
            for (LearningStage stage : stages) {
                List<LearningNode> stageNodes = byStage.getOrDefault(stage.getId(), Collections.emptyList());
                Map<String, LearningGuideVO.ProblemItemVO> stageProblemMap = new LinkedHashMap<>();
                for (LearningNode node : stageNodes) {
                    for (String pid : LearningGuideManager.parseStringIds(node.getProblemIds())) {
                        LearningGuideVO.ProblemItemVO meta = globalProblemMap.get(pid);
                        if (meta != null) {
                            stageProblemMap.put(pid, meta);
                        }
                    }
                }
                res.add(new LearningGuideVO.AdminStageVO()
                        .setStage(stage)
                        .setNodes(stageNodes)
                        .setProblemMap(stageProblemMap));
            }
        }
        return res;
    }

    public LearningStage addStage(LearningStage stage) throws StatusFailException {
        validateAndNormalizeStage(stage);
        final boolean saved;
        try {
            saved = learningStageEntityService.save(stage);
        } catch (DuplicateKeyException e) {
            throw new StatusFailException("阶段编号 \"" + stage.getCode() + "\" 已存在，请勿重复创建");
        }
        if (!saved) {
            throw new StatusFailException("添加学习阶段失败");
        }
        return stage;
    }

    public void updateStage(LearningStage stage) throws StatusFailException {
        if (stage == null || stage.getId() == null) {
            throw new StatusFailException("阶段 ID 不能为空");
        }
        validateAndNormalizeStage(stage);
        UpdateWrapper<LearningStage> wrapper = new UpdateWrapper<LearningStage>()
                .eq("id", stage.getId())
                .set("code", stage.getCode())
                .set("title", stage.getTitle())
                .set("subtitle", stage.getSubtitle())
                .set("sort_order", stage.getSortOrder())
                .set("status", stage.getStatus());
        final boolean updated;
        try {
            updated = learningStageEntityService.update(wrapper);
        } catch (DuplicateKeyException e) {
            throw new StatusFailException("阶段编号 \"" + stage.getCode() + "\" 已存在，请勿重复创建");
        }
        if (!updated) {
            throw new StatusFailException("更新学习阶段失败");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteStage(Long id) throws StatusFailException {
        if (id == null) {
            throw new StatusFailException("阶段 ID 不能为空");
        }
        List<LearningNode> existingNodes = learningNodeEntityService.list(
                new QueryWrapper<LearningNode>().eq("stage_id", id)
        );
        Set<Long> deletedNodeIds = new HashSet<>();
        if (!CollectionUtils.isEmpty(existingNodes)) {
            for (LearningNode node : existingNodes) {
                if (node != null && Objects.equals(node.getStageId(), id) && node.getId() != null) {
                    deletedNodeIds.add(node.getId());
                }
            }
        }
        learningNodeEntityService.remove(new QueryWrapper<LearningNode>().eq("stage_id", id));
        if (!learningStageEntityService.removeById(id)) {
            throw new StatusFailException("删除学习阶段失败");
        }
        cleanupDanglingPrerequisites(deletedNodeIds);
    }

    public LearningNode addNode(LearningNode node) throws StatusFailException {
        validateNode(node);
        normalizeNodeDefaults(node);
        if (!learningNodeEntityService.save(node)) {
            throw new StatusFailException("添加知识节点失败");
        }
        return node;
    }

    public void updateNode(LearningNode node) throws StatusFailException {
        if (node == null || node.getId() == null) {
            throw new StatusFailException("节点 ID 不能为空");
        }
        if (learningNodeEntityService.getById(node.getId()) == null) {
            throw new StatusFailException("知识节点不存在");
        }
        validateNode(node);
        normalizeNodeDefaults(node);
        UpdateWrapper<LearningNode> wrapper = new UpdateWrapper<LearningNode>()
                .eq("id", node.getId())
                .set("stage_id", node.getStageId())
                .set("title", node.getTitle())
                .set("brief", node.getBrief())
                .set("difficulty", node.getDifficulty())
                .set("est_hours", node.getEstHours())
                .set("training_id", node.getTrainingId())
                .set("problem_ids", node.getProblemIds())
                .set("tag_ids", node.getTagIds())
                .set("prerequisite_ids", node.getPrerequisiteIds())
                .set("min_done_nodes", node.getMinDoneNodes())
                .set("objectives", node.getObjectives())
                .set("template_cpp", node.getTemplateCpp())
                .set("template_python", node.getTemplatePython())
                .set("template_java", node.getTemplateJava())
                .set("doc_links", node.getDocLinks())
                .set("pass_threshold", node.getPassThreshold())
                .set("tag_mastery_target", node.getTagMasteryTarget())
                .set("sort_order", node.getSortOrder())
                .set("status", node.getStatus());
        if (!learningNodeEntityService.update(wrapper)) {
            throw new StatusFailException("更新知识节点失败");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteNode(Long id) throws StatusFailException {
        if (id == null) {
            throw new StatusFailException("节点 ID 不能为空");
        }
        if (!learningNodeEntityService.removeById(id)) {
            throw new StatusFailException("删除知识节点失败");
        }
        cleanupDanglingPrerequisites(Collections.singleton(id));
    }

    private void validateAndNormalizeStage(LearningStage stage) throws StatusFailException {
        if (stage == null || StringUtils.isEmpty(stage.getCode()) || StringUtils.isEmpty(stage.getTitle())) {
            throw new StatusFailException("阶段编号与阶段标题不能为空");
        }
        String code = stage.getCode().trim();
        String title = stage.getTitle().trim();
        if (code.isEmpty() || title.isEmpty()) {
            throw new StatusFailException("阶段编号与阶段标题不能为空");
        }
        if (code.length() > 32) {
            throw new StatusFailException("阶段编号长度不能超过 32 个字符");
        }
        if (title.length() > 100) {
            throw new StatusFailException("阶段标题长度不能超过 100 个字符");
        }
        String subtitle = stage.getSubtitle() != null ? stage.getSubtitle().trim() : null;
        if (subtitle != null && subtitle.length() > 255) {
            throw new StatusFailException("阶段简介长度不能超过 255 个字符");
        }
        stage.setCode(code);
        stage.setTitle(title);
        stage.setSubtitle(subtitle);
        List<LearningStage> existingStages = learningStageEntityService.list(
                new QueryWrapper<LearningStage>().select("id", "code")
        );
        if (!CollectionUtils.isEmpty(existingStages)) {
            for (LearningStage existing : existingStages) {
                if (existing != null
                        && !StringUtils.isEmpty(existing.getCode())
                        && existing.getCode().trim().equalsIgnoreCase(code)
                        && (stage.getId() == null || !Objects.equals(existing.getId(), stage.getId()))) {
                    throw new StatusFailException("阶段编号 \"" + code + "\" 已存在，请勿重复创建");
                }
            }
        }
        if (stage.getSortOrder() == null) {
            stage.setSortOrder(0);
        }
        if (stage.getStatus() == null) {
            stage.setStatus(true);
        }
    }

    private void validateNode(LearningNode node) throws StatusFailException {
        if (node == null || node.getStageId() == null || StringUtils.isEmpty(node.getTitle())) {
            throw new StatusFailException("所属阶段与节点标题不能为空");
        }
        String title = node.getTitle().trim();
        if (title.isEmpty()) {
            throw new StatusFailException("所属阶段与节点标题不能为空");
        }
        if (title.length() > 100) {
            throw new StatusFailException("节点标题长度不能超过 100 个字符");
        }
        if (node.getBrief() != null && node.getBrief().trim().length() > 255) {
            throw new StatusFailException("一句话简介长度不能超过 255 个字符");
        }
        if (node.getDifficulty() != null && node.getDifficulty().trim().length() > 32) {
            throw new StatusFailException("难度标签长度不能超过 32 个字符");
        }
        if (node.getEstHours() != null && node.getEstHours().trim().length() > 32) {
            throw new StatusFailException("建议耗时长度不能超过 32 个字符");
        }
        if (learningStageEntityService.getById(node.getStageId()) == null) {
            throw new StatusFailException("所属学习阶段不存在");
        }
        if (node.getTrainingId() != null) {
            Training training = trainingEntityService.getById(node.getTrainingId());
            if (training == null) {
                throw new StatusFailException("绑定的训练题单不存在");
            }
            if (Boolean.TRUE.equals(training.getIsGroup())) {
                throw new StatusFailException("不支持绑定团队内部训练题单，请选择公开训练题单");
            }
            if (!Constants.Training.AUTH_PUBLIC.getValue().equals(training.getAuth())) {
                throw new StatusFailException("仅支持绑定权限为 Public（公开）的训练题单");
            }
            if (Boolean.FALSE.equals(training.getStatus())) {
                throw new StatusFailException("绑定的训练题单当前处于禁用状态，请先启用该题单");
            }
        }
        if (node.getPassThreshold() != null && (node.getPassThreshold() < 1 || node.getPassThreshold() > 100)) {
            throw new StatusFailException("通关阈值需在 1~100 之间");
        }
        if (node.getTagMasteryTarget() != null && node.getTagMasteryTarget() < 0) {
            throw new StatusFailException("标签掌握题数不能为负数");
        }
        if (node.getMinDoneNodes() != null && node.getMinDoneNodes() < 0) {
            throw new StatusFailException("解锁所需已完成节点数不能为负数");
        }

        // 规范化题号与标签列表并校验长度与公开存在性
        List<String> normalizedProblems = LearningGuideManager.parseStringIds(node.getProblemIds());
        String normalizedProblemCsv = String.join(",", normalizedProblems);
        if (normalizedProblemCsv.length() > 1000) {
            throw new StatusFailException("直接绑定题号列表总长度不能超过 1000 个字符");
        }
        validateBoundProblems(normalizedProblems);
        node.setProblemIds(normalizedProblemCsv);

        List<Long> normalizedTags = parseStrictLongIds(node.getTagIds(), "关联算法标签 ID");
        String normalizedTagCsv = joinLongIds(normalizedTags);
        if (normalizedTagCsv.length() > 255) {
            throw new StatusFailException("关联算法标签数量过多（超过字段长度上限）");
        }
        validateBoundTags(normalizedTags);
        node.setTagIds(normalizedTagCsv);

        // 校验并规范化前置节点（存在性、自依赖与环依赖检测）
        List<Long> prereqIds = parseStrictLongIds(node.getPrerequisiteIds(), "前置知识节点 ID");
        String normalizedPrereqCsv = joinLongIds(prereqIds);
        if (normalizedPrereqCsv.length() > 255) {
            throw new StatusFailException("前置知识节点数量过多（超过字段长度上限）");
        }
        validatePrerequisites(node.getId(), prereqIds);
        node.setPrerequisiteIds(normalizedPrereqCsv);

        // 校验并规范化参考资料 JSON 数组与 URL 安全协议白名单（拦截 javascript: / data: 等 XSS 链接）
        String normalizedDocLinks = validateAndNormalizeDocLinks(node.getDocLinks());
        validateTextFieldLength(normalizedDocLinks, "配套参考资料");
        node.setDocLinks(normalizedDocLinks);

        validateTextFieldLength(node.getObjectives(), "学习要点");
        validateTextFieldLength(node.getTemplateCpp(), "C++ 参考模板");
        validateTextFieldLength(node.getTemplatePython(), "Python 参考模板");
        validateTextFieldLength(node.getTemplateJava(), "Java 参考模板");

        node.setTitle(title);
        if (node.getBrief() != null) {
            node.setBrief(node.getBrief().trim());
        }
        if (node.getEstHours() != null) {
            node.setEstHours(node.getEstHours().trim());
        }
    }

    private void validateBoundProblems(List<String> displayIds) throws StatusFailException {
        if (CollectionUtils.isEmpty(displayIds)) {
            return;
        }
        List<Problem> found = problemEntityService.list(
                new QueryWrapper<Problem>()
                        .select("id", "problem_id", "auth", "is_group")
                        .in("problem_id", displayIds)
        );
        Map<String, Problem> byDisplayId = new HashMap<>();
        if (!CollectionUtils.isEmpty(found)) {
            for (Problem p : found) {
                if (p != null && !StringUtils.isEmpty(p.getProblemId())) {
                    byDisplayId.put(p.getProblemId(), p);
                }
            }
        }
        List<String> missing = new ArrayList<>();
        List<String> nonPublic = new ArrayList<>();
        for (String pid : displayIds) {
            Problem p = byDisplayId.get(pid);
            if (p == null) {
                missing.add(pid);
            } else if (!Objects.equals(p.getAuth(), 1) || Boolean.TRUE.equals(p.getIsGroup())) {
                nonPublic.add(pid);
            }
        }
        if (!missing.isEmpty()) {
            throw new StatusFailException("以下绑定题号不存在：" + String.join(", ", missing));
        }
        if (!nonPublic.isEmpty()) {
            throw new StatusFailException("仅支持绑定公开题库题目（非私有/非比赛专用/非团队题目）：" + String.join(", ", nonPublic));
        }
    }

    private void validateBoundTags(List<Long> tagIds) throws StatusFailException {
        if (CollectionUtils.isEmpty(tagIds)) {
            return;
        }
        List<Tag> found = tagEntityService.list(
                new QueryWrapper<Tag>()
                        .select("id", "gid")
                        .in("id", tagIds)
        );
        Map<Long, Tag> byId = new HashMap<>();
        if (!CollectionUtils.isEmpty(found)) {
            for (Tag t : found) {
                if (t != null && t.getId() != null) {
                    byId.put(t.getId(), t);
                }
            }
        }
        List<String> missing = new ArrayList<>();
        List<String> groupTags = new ArrayList<>();
        for (Long tid : tagIds) {
            Tag t = byId.get(tid);
            if (t == null) {
                missing.add("#" + tid);
            } else if (t.getGid() != null) {
                groupTags.add("#" + tid);
            }
        }
        if (!missing.isEmpty()) {
            throw new StatusFailException("以下关联算法标签不存在：" + String.join(", ", missing));
        }
        if (!groupTags.isEmpty()) {
            throw new StatusFailException("不支持绑定团队内部私有标签：" + String.join(", ", groupTags));
        }
    }

    private void validatePrerequisites(Long currentNodeId, List<Long> prereqIds) throws StatusFailException {
        if (CollectionUtils.isEmpty(prereqIds)) {
            return;
        }
        if (currentNodeId != null && prereqIds.contains(currentNodeId)) {
            throw new StatusFailException("前置知识节点不能包含当前节点自身");
        }
        List<LearningNode> allNodes = learningNodeEntityService.list(
                new QueryWrapper<LearningNode>().select("id", "prerequisite_ids")
        );
        Map<Long, List<Long>> graph = new HashMap<>();
        if (!CollectionUtils.isEmpty(allNodes)) {
            for (LearningNode n : allNodes) {
                if (n != null && n.getId() != null) {
                    graph.put(n.getId(), LearningGuideManager.parseLongIds(n.getPrerequisiteIds()));
                }
            }
        }
        for (Long pid : prereqIds) {
            if (!graph.containsKey(pid)) {
                throw new StatusFailException("前置知识节点 #" + pid + " 不存在");
            }
        }
        if (currentNodeId != null) {
            graph.put(currentNodeId, prereqIds);
            Set<Long> visited = new HashSet<>();
            Deque<Long> stack = new ArrayDeque<>(prereqIds);
            while (!stack.isEmpty()) {
                Long cur = stack.pop();
                if (Objects.equals(cur, currentNodeId)) {
                    throw new StatusFailException("前置知识节点存在循环依赖，请检查");
                }
                if (visited.add(cur)) {
                    for (Long next : graph.getOrDefault(cur, Collections.emptyList())) {
                        stack.push(next);
                    }
                }
            }
        }
    }

    public static String validateAndNormalizeDocLinks(String rawDocLinks) throws StatusFailException {
        if (StringUtils.isEmpty(rawDocLinks) || rawDocLinks.trim().isEmpty()) {
            return "";
        }
        String trimmed = rawDocLinks.trim();
        if (!trimmed.startsWith("[")) {
            throw new StatusFailException("参考资料 JSON 格式有误：需为 JSON 数组");
        }
        JSONArray array;
        try {
            array = JSONUtil.parseArray(trimmed);
        } catch (Exception e) {
            throw new StatusFailException("参考资料 JSON 格式有误，请检查语法");
        }
        JSONArray sanitized = new JSONArray();
        for (int i = 0; i < array.size(); i++) {
            Object elem = array.get(i);
            if (!(elem instanceof JSONObject)) {
                throw new StatusFailException("参考资料第 " + (i + 1) + " 项格式有误：需为 JSON 对象");
            }
            JSONObject obj = (JSONObject) elem;
            String title = obj.getStr("title");
            String url = obj.getStr("url");
            String tag = obj.getStr("tag");
            if (StringUtils.isEmpty(title) || title.trim().isEmpty()) {
                throw new StatusFailException("参考资料第 " + (i + 1) + " 项缺少标题 (title)");
            }
            if (!isSafeDocUrl(url)) {
                throw new StatusFailException("参考资料第 " + (i + 1) + " 项链接不合法：仅支持 http://、https:// 或站内 / 相对路径");
            }
            JSONObject cleanItem = new JSONObject();
            cleanItem.set("title", title.trim());
            if (!StringUtils.isEmpty(tag) && !tag.trim().isEmpty()) {
                cleanItem.set("tag", tag.trim());
            }
            cleanItem.set("url", url.trim());
            sanitized.add(cleanItem);
        }
        return sanitized.toString();
    }

    public static boolean isSafeDocUrl(String url) {
        if (StringUtils.isEmpty(url)) {
            return false;
        }
        String u = url.trim();
        if (u.isEmpty()) {
            return false;
        }
        for (int i = 0; i < u.length(); i++) {
            char c = u.charAt(i);
            if (c <= 0x20 || c == 0x7F) {
                return false;
            }
        }
        String lower = u.toLowerCase(Locale.ROOT);
        if (lower.startsWith("https://") || lower.startsWith("http://")) {
            int prefixLen = lower.startsWith("https://") ? 8 : 7;
            return u.length() > prefixLen && u.charAt(prefixLen) != '/';
        }
        // 允许站内单斜杠相对路径，拒绝 // 协议相对外部跳转
        return u.startsWith("/") && !u.startsWith("//");
    }

    private void cleanupDanglingPrerequisites(Set<Long> deletedIds) {
        if (CollectionUtils.isEmpty(deletedIds)) {
            return;
        }
        List<LearningNode> nodesWithPrereqs = learningNodeEntityService.list(
                new QueryWrapper<LearningNode>()
                        .isNotNull("prerequisite_ids")
                        .ne("prerequisite_ids", "")
        );
        if (CollectionUtils.isEmpty(nodesWithPrereqs)) {
            return;
        }
        for (LearningNode node : nodesWithPrereqs) {
            if (node == null || node.getId() == null || deletedIds.contains(node.getId())) {
                continue;
            }
            List<Long> original = LearningGuideManager.parseLongIds(node.getPrerequisiteIds());
            if (original.isEmpty()) {
                continue;
            }
            List<Long> filtered = original.stream()
                    .filter(pid -> !deletedIds.contains(pid))
                    .collect(Collectors.toList());
            if (filtered.size() != original.size()) {
                learningNodeEntityService.update(
                        new UpdateWrapper<LearningNode>()
                                .eq("id", node.getId())
                                .set("prerequisite_ids", joinLongIds(filtered))
                );
            }
        }
    }

    private static List<Long> parseStrictLongIds(String csv, String fieldName) throws StatusFailException {
        if (StringUtils.isEmpty(csv)) {
            return Collections.emptyList();
        }
        Set<Long> dedup = new LinkedHashSet<>();
        for (String part : csv.split("[,，\\s]+")) {
            String trimmed = part.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            final long val;
            try {
                val = Long.parseLong(trimmed);
            } catch (NumberFormatException e) {
                throw new StatusFailException(fieldName + "格式无效（仅支持正整数）：" + trimmed);
            }
            if (val <= 0) {
                throw new StatusFailException(fieldName + "必须为正整数：" + trimmed);
            }
            dedup.add(val);
        }
        return new ArrayList<>(dedup);
    }

    private static void validateTextFieldLength(String text, String fieldName) throws StatusFailException {
        if (text != null && text.getBytes(StandardCharsets.UTF_8).length > MAX_TEXT_BYTES) {
            throw new StatusFailException(fieldName + "内容过长（不能超过 65535 字节）");
        }
    }

    private static String joinLongIds(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return "";
        }
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    private void normalizeNodeDefaults(LearningNode node) {
        if (node.getPassThreshold() == null) {
            node.setPassThreshold(75);
        }
        if (node.getTagMasteryTarget() == null) {
            node.setTagMasteryTarget(5);
        }
        if (node.getMinDoneNodes() == null) {
            node.setMinDoneNodes(0);
        }
        if (node.getSortOrder() == null) {
            node.setSortOrder(0);
        }
        if (node.getStatus() == null) {
            node.setStatus(true);
        }
        if (StringUtils.isEmpty(node.getDifficulty()) || node.getDifficulty().trim().isEmpty()) {
            node.setDifficulty("入门");
        } else {
            node.setDifficulty(node.getDifficulty().trim());
        }
    }
}
