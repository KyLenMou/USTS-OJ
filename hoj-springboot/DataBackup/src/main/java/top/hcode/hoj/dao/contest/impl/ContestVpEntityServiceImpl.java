package top.hcode.hoj.dao.contest.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;
import top.hcode.hoj.dao.contest.ContestVpEntityService;
import top.hcode.hoj.mapper.ContestVpMapper;
import top.hcode.hoj.pojo.entity.contest.ContestVp;

@Service
public class ContestVpEntityServiceImpl extends ServiceImpl<ContestVpMapper, ContestVp> implements ContestVpEntityService {
}
