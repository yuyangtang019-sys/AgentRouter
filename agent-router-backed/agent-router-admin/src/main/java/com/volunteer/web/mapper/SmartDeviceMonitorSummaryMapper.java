package com.volunteer.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.volunteer.web.domain.entity.SmartDeviceMonitorSummaryEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 设备监控指标汇总表（按日统计）
 *
 * @author zhongzheng
 * @since 2026-04-13 10:56:48
 *
 */
@Mapper
public interface SmartDeviceMonitorSummaryMapper extends BaseMapper<SmartDeviceMonitorSummaryEntity> {

}
