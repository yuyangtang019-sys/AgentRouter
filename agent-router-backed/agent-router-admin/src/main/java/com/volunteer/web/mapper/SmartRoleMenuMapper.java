package com.volunteer.web.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.volunteer.web.domain.entity.SmartRoleMenuEntity;
import org.apache.ibatis.annotations.Mapper;

/**
 * 角色菜单权限关联表 Mapper
 *
 * @author zhongzheng
 */
@Mapper
public interface SmartRoleMenuMapper extends BaseMapper<SmartRoleMenuEntity> {
}
