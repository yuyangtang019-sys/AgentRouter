package com.volunteer.web.controller;

import com.volunteer.common.core.domain.R;
import com.volunteer.web.domain.param.SmartRoleMenuAssignParam;
import com.volunteer.web.domain.vo.SmartMenuTreeVo;
import com.volunteer.web.service.SmartMenuService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 角色权限配置控制器
 *
 * @author zhongzheng
 */
@RestController
@RequestMapping("/api/smartRolePerm")
@Api(tags = "角色权限配置控制器")
public class SmartRolePermController {

    @Autowired
    private SmartMenuService smartMenuService;

    /**
     * 获取所有菜单树（含按钮权限）
     */
    @ApiOperation("获取菜单权限树")
    @GetMapping("/menus")
    public R<List<SmartMenuTreeVo>> getMenus() {
        return R.ok(smartMenuService.getMenuTree());
    }

    /**
     * 获取指定角色已分配的菜单ID列表
     *
     * @param roleType 角色类型 0=超级管理员 1=管理员 2=普通用户
     */
    @ApiOperation("获取角色已分配菜单ID")
    @GetMapping("/roleMenuIds")
    public R<List<Long>> getRoleMenuIds(@RequestParam Integer roleType) {
        return R.ok(smartMenuService.getRoleMenuIds(roleType));
    }

    /**
     * 保存角色菜单权限
     */
    @ApiOperation("保存角色菜单权限")
    @PostMapping("/assign")
    public R<Void> assign(@RequestBody SmartRoleMenuAssignParam param) {
        smartMenuService.assignRoleMenus(param.getRoleType(), param.getMenuIds());
        return R.ok();
    }
}
