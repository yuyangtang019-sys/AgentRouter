package com.volunteer.web.ai.tool;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.volunteer.web.domain.entity.SmartLightConfigEntity;
import com.volunteer.web.mapper.SmartLightConfigMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.volunteer.common.core.enums.DeletedEnum.NOT_DELETE;

/**
 * 智能灯配置查询工具
 */
@Component
@RequiredArgsConstructor
public class SmartLightConfigTool {

    private final SmartLightConfigMapper configMapper;

    public SmartLightConfigEntity getConfigByName(String name) {
        LambdaQueryWrapper<SmartLightConfigEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SmartLightConfigEntity::getName, name)
                .eq(SmartLightConfigEntity::getDeleted, NOT_DELETE.getCode())
                .last("limit 1");
        return configMapper.selectOne(wrapper);
    }

    public SmartLightConfigEntity getConfigByIdentifier(String identifier) {
        LambdaQueryWrapper<SmartLightConfigEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SmartLightConfigEntity::getIdentifier, identifier)
                .eq(SmartLightConfigEntity::getDeleted, NOT_DELETE.getCode())
                .last("limit 1");
        return configMapper.selectOne(wrapper);
    }

    public List<SmartLightConfigEntity> listAllConfigs() {
        LambdaQueryWrapper<SmartLightConfigEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(SmartLightConfigEntity::getDeleted, NOT_DELETE.getCode());
        return configMapper.selectList(wrapper);
    }
}
