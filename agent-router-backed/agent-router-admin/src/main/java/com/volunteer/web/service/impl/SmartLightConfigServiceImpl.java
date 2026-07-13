package com.volunteer.web.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.volunteer.web.mapper.SmartLightConfigMapper;
import com.volunteer.web.domain.entity.SmartLightConfigEntity;
import com.volunteer.web.service.SmartLightConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import com.volunteer.web.util.PageParams;
import java.util.List;

import static com.volunteer.common.core.enums.DeletedEnum.NOT_DELETE;

/**
 * 灯光配置参数表
 *
 * @author zhongzheng
 * @since 2026-04-02 09:48:22
 */
@Service
@Slf4j
public class SmartLightConfigServiceImpl extends ServiceImpl<SmartLightConfigMapper, SmartLightConfigEntity> implements SmartLightConfigService {

    @Autowired
    private SmartLightConfigMapper smartLightConfigMapper;

    @Override
    public Page<SmartLightConfigEntity> findPage(PageParams<SmartLightConfigEntity> params) {
        LambdaQueryWrapper<SmartLightConfigEntity> query = Wrappers.lambdaQuery(SmartLightConfigEntity.class);
        query.eq(SmartLightConfigEntity::getDeleted,NOT_DELETE.getCode());
        Page<SmartLightConfigEntity> page = params.getPage();
        return smartLightConfigMapper.selectPage(page, query);
    }

    @Override
    public List<SmartLightConfigEntity> findList(SmartLightConfigEntity params){
        LambdaQueryWrapper<SmartLightConfigEntity> query = Wrappers.lambdaQuery(SmartLightConfigEntity.class);
        query.eq(SmartLightConfigEntity::getDeleted,NOT_DELETE.getCode());
        return smartLightConfigMapper.selectList(query);
    }

    @Override
    public SmartLightConfigEntity findById(Long id) {
        return smartLightConfigMapper.selectById(id);
    }

    @Override
    public boolean add(SmartLightConfigEntity smartLightConfig) {
        return save(smartLightConfig);
    }

    @Override
    public boolean insertBatch(List<SmartLightConfigEntity> smartLightConfigList) {
        return saveBatch(smartLightConfigList);
    }

    @Override
    public boolean update(SmartLightConfigEntity smartLightConfig) {
        return updateById(smartLightConfig);
    }

    @Override
    public boolean updateBatch(List<SmartLightConfigEntity> smartLightConfigList) {
        return updateBatchById(smartLightConfigList);
    }

    @Override
    public boolean deleteById(Long id) {
        SmartLightConfigEntity entity = new SmartLightConfigEntity();
        entity.setId(id);
        entity.setDeleted(NOT_DELETE.getCode()); // 恢复为删除状态
        return updateById(entity);
    }

}