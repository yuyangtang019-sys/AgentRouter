package com.volunteer.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.volunteer.web.domain.entity.SmartCommandTriggerTrendEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 指令触发趋势表（按日统计）
 *
 * @author zhongzheng
 * @since 2026-04-13 11:02:18
 *
 */
@Mapper
public interface SmartCommandTriggerTrendMapper extends BaseMapper<SmartCommandTriggerTrendEntity> {

}