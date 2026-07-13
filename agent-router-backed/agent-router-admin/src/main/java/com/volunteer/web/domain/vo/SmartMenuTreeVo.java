package com.volunteer.web.domain.vo;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.util.List;

/**
 * 菜单树视图对象
 *
 * @author zhongzheng
 */
@Data
@ApiModel(value = "SmartMenuTreeVo", description = "菜单树视图对象")
public class SmartMenuTreeVo {

    @ApiModelProperty("ID")
    private Long id;

    @ApiModelProperty("父ID")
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

    @ApiModelProperty("子节点")
    private List<SmartMenuTreeVo> children;
}
