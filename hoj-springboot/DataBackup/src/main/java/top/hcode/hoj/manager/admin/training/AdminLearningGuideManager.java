package top.hcode.hoj.manager.admin.training;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.dao.guide.LearningNodeEntityService;
import top.hcode.hoj.dao.guide.LearningStageEntityService;
import top.hcode.hoj.dao.training.TrainingEntityService;
import top.hcode.hoj.pojo.entity.guide.LearningNode;
import top.hcode.hoj.pojo.entity.guide.LearningStage;
import top.hcode.hoj.pojo.entity.training.Training;
import top.hcode.hoj.pojo.vo.LearningGuideVO;

import javax.annotation.Resource;
import java.util.*;

@Component
@Slf4j(topic = "hoj")
public class AdminLearningGuideManager {

    @Resource
    private LearningStageEntityService learningStageEntityService;

    @Resource
    private LearningNodeEntityService learningNodeEntityService;

    @Resource
    private TrainingEntityService trainingEntityService;

    public List<LearningGuideVO.AdminStageVO> getAdminLearningGuideList() {
        List<LearningStage> stages = learningStageEntityService.list(
                new QueryWrapper<LearningStage>().orderByAsc("sort_order", "id")
        );
        List<LearningNode> nodes = learningNodeEntityService.list(
                new QueryWrapper<LearningNode>().orderByAsc("sort_order", "id")
        );
        Map<Long, List<LearningNode>> byStage = new LinkedHashMap<>();
        for (LearningNode node : nodes) {
            byStage.computeIfAbsent(node.getStageId(), k -> new ArrayList<>()).add(node);
        }
        List<LearningGuideVO.AdminStageVO> res = new ArrayList<>();
        for (LearningStage stage : stages) {
            res.add(new LearningGuideVO.AdminStageVO()
                    .setStage(stage)
                    .setNodes(byStage.getOrDefault(stage.getId(), Collections.emptyList())));
        }
        return res;
    }

    public LearningStage addStage(LearningStage stage) throws StatusFailException {
        validateStage(stage);
        if (stage.getSortOrder() == null) {
            stage.setSortOrder(0);
        }
        if (stage.getStatus() == null) {
            stage.setStatus(true);
        }
        if (StringUtils.isEmpty(stage.getTargetLevel())) {
            stage.setTargetLevel("starter");
        }
        if (!learningStageEntityService.save(stage)) {
            throw new StatusFailException("添加学习阶段失败");
        }
        return stage;
    }

    public void updateStage(LearningStage stage) throws StatusFailException {
        if (stage == null || stage.getId() == null) {
            throw new StatusFailException("阶段 ID 不能为空");
        }
        validateStage(stage);
        if (!learningStageEntityService.updateById(stage)) {
            throw new StatusFailException("更新学习阶段失败");
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteStage(Long id) throws StatusFailException {
        if (id == null) {
            throw new StatusFailException("阶段 ID 不能为空");
        }
        learningNodeEntityService.remove(new QueryWrapper<LearningNode>().eq("stage_id", id));
        if (!learningStageEntityService.removeById(id)) {
            throw new StatusFailException("删除学习阶段失败");
        }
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
        validateNode(node);
        normalizeNodeDefaults(node);
        if (!learningNodeEntityService.updateById(node)) {
            throw new StatusFailException("更新知识节点失败");
        }
    }

    public void deleteNode(Long id) throws StatusFailException {
        if (id == null) {
            throw new StatusFailException("节点 ID 不能为空");
        }
        if (!learningNodeEntityService.removeById(id)) {
            throw new StatusFailException("删除知识节点失败");
        }
    }

    private void validateStage(LearningStage stage) throws StatusFailException {
        if (stage == null || StringUtils.isEmpty(stage.getCode()) || StringUtils.isEmpty(stage.getTitle())) {
            throw new StatusFailException("阶段编号与阶段标题不能为空");
        }
        stage.setCode(stage.getCode().trim());
        stage.setTitle(stage.getTitle().trim());
    }

    private void validateNode(LearningNode node) throws StatusFailException {
        if (node == null || node.getStageId() == null || StringUtils.isEmpty(node.getTitle())) {
            throw new StatusFailException("所属阶段与节点标题不能为空");
        }
        if (learningStageEntityService.getById(node.getStageId()) == null) {
            throw new StatusFailException("所属学习阶段不存在");
        }
        if (node.getTrainingId() != null) {
            Training training = trainingEntityService.getById(node.getTrainingId());
            if (training == null) {
                throw new StatusFailException("绑定的训练题单不存在");
            }
        }
        if (node.getPassThreshold() != null && (node.getPassThreshold() < 1 || node.getPassThreshold() > 100)) {
            throw new StatusFailException("通关阈值需在 1~100 之间");
        }
        if (node.getTagMasteryTarget() != null && node.getTagMasteryTarget() < 0) {
            throw new StatusFailException("标签掌握题数不能为负数");
        }
        node.setTitle(node.getTitle().trim());
    }

    private void normalizeNodeDefaults(LearningNode node) {
        if (node.getPassThreshold() == null) {
            node.setPassThreshold(75);
        }
        if (node.getTagMasteryTarget() == null) {
            node.setTagMasteryTarget(5);
        }
        if (node.getSortOrder() == null) {
            node.setSortOrder(0);
        }
        if (node.getStatus() == null) {
            node.setStatus(true);
        }
        if (StringUtils.isEmpty(node.getDifficulty())) {
            node.setDifficulty("入门");
        }
    }
}
