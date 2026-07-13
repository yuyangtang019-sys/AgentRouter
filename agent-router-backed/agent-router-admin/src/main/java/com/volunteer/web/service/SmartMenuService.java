package com.volunteer.web.service;

import com.volunteer.web.domain.vo.SmartMenuTreeVo;

import java.util.List;

/**
 * 系统菜单权限服务接口
 *
 * @author zhongzheng
 */
public interface SmartMenuService {

    /**
     * 获取菜单树（所有启用菜单）
     */
    List<SmartMenuTreeVo> getMenuTree();

    /**
     * 获取指定角色已分配的菜单ID列表
     *
     * @param roleType 角色类型 0=超级管理员 1=管理员 2=普通用户
     */
    List<Long> getRoleMenuIds(Integer roleType);

    /**
     * 保存角色菜单权限（先全部删除再重新插入）
     *
     * @param roleType 角色类型
     * @param menuIds  菜单ID列表
     */
    void assignRoleMenus(Integer roleType, List<Long> menuIds);
}
