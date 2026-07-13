package com.volunteer.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.volunteer.web.domain.entity.SmartMenuEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 系统菜单权限定义表 Mapper
 *
 * @author zhongzheng
 */
@Mapper
public interface SmartMenuMapper extends BaseMapper<SmartMenuEntity> {
}
