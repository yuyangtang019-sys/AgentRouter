package com.volunteer.web.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.volunteer.web.domain.entity.SmartCommandTriggerTrendEntity;
import com.volunteer.web.domain.entity.SmartSysUserEntity;
import com.volunteer.web.mapper.SmartCommandTriggerTrendMapper;
import com.volunteer.web.service.SmartCommandTriggerTrendService;
import com.volunteer.web.util.PageParams;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import java.util.List;

import static com.volunteer.common.core.enums.DeletedEnum.NOT_DELETE;

/**
 * 指令触发趋势表（按日统计）
 *
 * @author zhongzheng
 * @since 2026-04-13 11:02:18
 */
@Service
@Slf4j
public class SmartCommandTriggerTrendServiceImpl extends ServiceImpl<SmartCommandTriggerTrendMapper, SmartCommandTriggerTrendEntity> implements SmartCommandTriggerTrendService {

    @Autowired
    private SmartCommandTriggerTrendMapper smartCommandTriggerTrendMapper;

    @Override
    public Page<SmartCommandTriggerTrendEntity> findPage(PageParams<SmartCommandTriggerTrendEntity> params) {
        LambdaQueryWrapper<SmartCommandTriggerTrendEntity> query = Wrappers.lambdaQuery(SmartCommandTriggerTrendEntity.class);
        query.eq(SmartCommandTriggerTrendEntity::getDeleted,NOT_DELETE.getCode());
        Page<SmartCommandTriggerTrendEntity> page = params.getPage();
        return smartCommandTriggerTrendMapper.selectPage(page, query);
    }

    @Override
    public List<SmartCommandTriggerTrendEntity> findList(SmartCommandTriggerTrendEntity params){
        LambdaQueryWrapper<SmartCommandTriggerTrendEntity> query = Wrappers.lambdaQuery(SmartCommandTriggerTrendEntity.class);
        query.eq(SmartCommandTriggerTrendEntity::getDeleted,NOT_DELETE.getCode());
        return smartCommandTriggerTrendMapper.selectList(query);
    }

    @Override
    public SmartCommandTriggerTrendEntity findById(Long id) {
        return smartCommandTriggerTrendMapper.selectById(id);
    }

    @Override
    public boolean add(SmartCommandTriggerTrendEntity smartCommandTriggerTrend) {
        return save(smartCommandTriggerTrend);
    }

    @Override
    public boolean insertBatch(List<SmartCommandTriggerTrendEntity> smartCommandTriggerTrendList) {
        return saveBatch(smartCommandTriggerTrendList);
    }

    @Override
    public boolean update(SmartCommandTriggerTrendEntity smartCommandTriggerTrend) {
        return updateById(smartCommandTriggerTrend);
    }

    @Override
    public boolean updateBatch(List<SmartCommandTriggerTrendEntity> smartCommandTriggerTrendList) {
        return updateBatchById(smartCommandTriggerTrendList);
    }
}