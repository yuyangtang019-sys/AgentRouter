package com.volunteer.web.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 系统菜单权限定义表
 *
 * @author zhongzheng
 */
@Data
@TableName("smart_menu")
@ApiModel(value = "SmartMenuEntity", description = "系统菜单权限定义表")
public class SmartMenuEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    @ApiModelProperty("父菜单ID，0为顶级")
    private Long parentId;

    @ApiModelProperty("菜单/按钮名称")
    private String menuName;

    @ApiModelProperty("类型 C=菜单 F=按钮")
    private String menuType;

    @ApiModelProperty("排序")
    private Integer orderNum;

    @ApiModelProperty("路由路径")
    private String path;

    @ApiModelProperty("权限标识")
    private String perms;

    @ApiModelProperty("图标")
    private String icon;

    @ApiModelProperty("状态 0=正常 1=禁用")
    private Integer status;

    @ApiModelProperty("备注")
    private String remark;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
