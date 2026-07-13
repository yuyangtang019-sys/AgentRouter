package com.volunteer.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.volunteer.web.domain.entity.SmartDeviceInfoEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 设备基础信息表
 *
 * @author zhongzheng
 * @since 2026-04-13 10:52:08
 *
 */
@Mapper
public interface SmartDeviceInfoMapper extends BaseMapper<SmartDeviceInfoEntity> {

}