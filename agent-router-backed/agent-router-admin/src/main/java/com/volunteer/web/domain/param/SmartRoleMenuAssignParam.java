package com.volunteer.web.domain.param;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 角色菜单分配参数
 *
 * @author zhongzheng
 */
@Data
@ApiModel(value = "SmartRoleMenuAssignParam", description = "角色菜单分配参数")
public class SmartRoleMenuAssignParam {

    @ApiModelProperty("角色类型 0=超级管理员 1=管理员 2=普通用户")
    private Integer roleType;

    @ApiModelProperty("菜单ID列表")
    private List<Long> menuIds;
}
