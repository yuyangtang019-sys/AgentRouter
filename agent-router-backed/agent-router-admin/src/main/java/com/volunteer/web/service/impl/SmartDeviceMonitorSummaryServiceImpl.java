package com.volunteer.web.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.volunteer.web.domain.entity.SmartDeviceInfoEntity;
import com.volunteer.web.domain.entity.SmartDeviceMonitorSummaryEntity;
import com.volunteer.web.mapper.SmartDeviceMonitorSummaryMapper;
import com.volunteer.web.service.SmartDeviceMonitorSummaryService;
import com.volunteer.web.util.PageParams;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import java.util.List;

import static com.volunteer.common.core.enums.DeletedEnum.NOT_DELETE;

/**
 * 设备监控指标汇总表（按日统计）
 *
 * @author zhongzheng
 * @since 2026-04-13 10:56:48
 */
@Service
@Slf4j
public class SmartDeviceMonitorSummaryServiceImpl extends ServiceImpl<SmartDeviceMonitorSummaryMapper, SmartDeviceMonitorSummaryEntity> implements SmartDeviceMonitorSummaryService {

    @Autowired
    private SmartDeviceMonitorSummaryMapper smartDeviceMonitorSummaryMapper;

    @Override
    public Page<SmartDeviceMonitorSummaryEntity> findPage(PageParams<SmartDeviceMonitorSummaryEntity> params) {
        LambdaQueryWrapper<SmartDeviceMonitorSummaryEntity> query = Wrappers.lambdaQuery(SmartDeviceMonitorSummaryEntity.class);
        query.eq(SmartDeviceMonitorSummaryEntity::getDeleted,NOT_DELETE.getCode());
        Page<SmartDeviceMonitorSummaryEntity> page = params.getPage();
        return smartDeviceMonitorSummaryMapper.selectPage(page, query);
    }

    @Override
    public List<SmartDeviceMonitorSummaryEntity> findList(SmartDeviceMonitorSummaryEntity params){
        LambdaQueryWrapper<SmartDeviceMonitorSummaryEntity> query = Wrappers.lambdaQuery(SmartDeviceMonitorSummaryEntity.class);
        query.eq(SmartDeviceMonitorSummaryEntity::getDeleted,NOT_DELETE.getCode());
        return smartDeviceMonitorSummaryMapper.selectList(query);
    }

    @Override
    public SmartDeviceMonitorSummaryEntity findById(Long id) {
        return smartDeviceMonitorSummaryMapper.selectById(id);
    }

    @Override
    public boolean add(SmartDeviceMonitorSummaryEntity smartDeviceMonitorSummary) {
        return save(smartDeviceMonitorSummary);
    }

    @Override
    public boolean insertBatch(List<SmartDeviceMonitorSummaryEntity> smartDeviceMonitorSummaryList) {
        return saveBatch(smartDeviceMonitorSummaryList);
    }

    @Override
    public boolean update(SmartDeviceMonitorSummaryEntity smartDeviceMonitorSummary) {
        return updateById(smartDeviceMonitorSummary);
    }

    @Override
    public boolean updateBatch(List<SmartDeviceMonitorSummaryEntity> smartDeviceMonitorSummaryList) {
        return updateBatchById(smartDeviceMonitorSummaryList);
    }
}
