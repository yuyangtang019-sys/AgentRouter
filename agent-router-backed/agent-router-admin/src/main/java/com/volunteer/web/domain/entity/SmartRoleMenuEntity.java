package com.volunteer.web.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 角色菜单权限关联表
 *
 * @author zhongzheng
 */
@Data
@TableName("smart_role_menu")
@ApiModel(value = "SmartRoleMenuEntity", description = "角色菜单权限关联表")
public class SmartRoleMenuEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("角色类型 0=超级管理员 1=管理员 2=普通用户")
    private Integer roleType;

    @ApiModelProperty("菜单ID")
    private Long menuId;
}
