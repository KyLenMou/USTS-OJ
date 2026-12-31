package top.hcode.hoj.dao.guide.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.dao.guide.LearningStageEntityService;
import top.hcode.hoj.mapper.LearningStageMapper;
import top.hcode.hoj.pojo.entity.guide.LearningStage;

@Service
public class LearningStageEntityServiceImpl extends ServiceImpl<LearningStageMapper, LearningStage>
        implements LearningStageEntityService {
}
