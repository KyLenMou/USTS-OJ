package top.hcode.hoj.dao.guide.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.dao.guide.LearningNodeEntityService;
import top.hcode.hoj.mapper.LearningNodeMapper;
import top.hcode.hoj.pojo.entity.guide.LearningNode;

@Service
public class LearningNodeEntityServiceImpl extends ServiceImpl<LearningNodeMapper, LearningNode>
        implements LearningNodeEntityService {
}
