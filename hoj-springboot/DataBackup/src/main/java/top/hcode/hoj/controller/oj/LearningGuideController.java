package top.hcode.hoj.controller.oj;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import top.hcode.hoj.annotation.AnonApi;
import top.hcode.hoj.common.result.CommonResult;
import top.hcode.hoj.manager.oj.LearningGuideManager;
import top.hcode.hoj.pojo.vo.LearningGuideVO;

import javax.annotation.Resource;

@RestController
@RequestMapping("/api")
public class LearningGuideController {

    @Resource
    private LearningGuideManager learningGuideManager;

    @GetMapping("/get-learning-guide")
    @AnonApi
    public CommonResult<LearningGuideVO> getLearningGuide() {
        return CommonResult.successResponse(learningGuideManager.getLearningGuide());
    }
}
