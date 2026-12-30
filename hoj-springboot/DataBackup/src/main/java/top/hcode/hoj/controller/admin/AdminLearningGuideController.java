package top.hcode.hoj.controller.admin;

import org.apache.shiro.authz.annotation.Logical;
import org.apache.shiro.authz.annotation.RequiresAuthentication;
import org.apache.shiro.authz.annotation.RequiresRoles;
import org.springframework.web.bind.annotation.*;
import top.hcode.hoj.common.exception.StatusFailException;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.manager.admin.training.AdminLearningGuideManager;
import top.hcode.hoj.pojo.entity.guide.LearningNode;
import top.hcode.hoj.pojo.entity.guide.LearningStage;
import top.hcode.hoj.pojo.vo.LearningGuideVO;

import javax.annotation.Resource;
import java.util.List;

@RestController
@RequestMapping("/api/admin/learning-guide")
public class AdminLearningGuideController {

    @Resource
    private AdminLearningGuideManager adminLearningGuideManager;

    @GetMapping("/list")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "problem_admin"}, logical = Logical.OR)
    public CommonResult<List<LearningGuideVO.AdminStageVO>> getAdminLearningGuideList() {
        return CommonResult.successResponse(adminLearningGuideManager.getAdminLearningGuideList());
    }

    @PostMapping("/stage")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "problem_admin"}, logical = Logical.OR)
    public CommonResult<LearningStage> addStage(@RequestBody LearningStage stage) {
        try {
            return CommonResult.successResponse(adminLearningGuideManager.addStage(stage));
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

    @PutMapping("/stage")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> updateStage(@RequestBody LearningStage stage) {
        try {
            adminLearningGuideManager.updateStage(stage);
            return CommonResult.successResponse();
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

    @DeleteMapping("/stage")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> deleteStage(@RequestParam("id") Long id) {
        try {
            adminLearningGuideManager.deleteStage(id);
            return CommonResult.successResponse();
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

    @PostMapping("/node")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "problem_admin"}, logical = Logical.OR)
    public CommonResult<LearningNode> addNode(@RequestBody LearningNode node) {
        try {
            return CommonResult.successResponse(adminLearningGuideManager.addNode(node));
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

    @PutMapping("/node")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> updateNode(@RequestBody LearningNode node) {
        try {
            adminLearningGuideManager.updateNode(node);
            return CommonResult.successResponse();
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }

    @DeleteMapping("/node")
    @RequiresAuthentication
    @RequiresRoles(value = {"root", "problem_admin"}, logical = Logical.OR)
    public CommonResult<Void> deleteNode(@RequestParam("id") Long id) {
        try {
            adminLearningGuideManager.deleteNode(id);
            return CommonResult.successResponse();
        } catch (StatusFailException e) {
            return CommonResult.errorResponse(e.getMessage());
        }
    }
}
