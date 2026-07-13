package com.volunteer.web.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.volunteer.common.core.enums.DataTypeEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 灯光配置参数表
 *
 * @author zhongzheng
 * @since 2026-04-02 09:48:22
 */
@Data
@TableName("smart_light_config")
@ApiModel(value = "SmartLightConfig", description = "灯光配置参数表")
public class SmartLightConfigEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     *  主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     *  名称
     */
    @ApiModelProperty("名称")
    private String name;

    /**
     *  标识符
     */
    @ApiModelProperty("标识符")
    private String identifier;

    /**
     *  数据类型
     * @see DataTypeEnum
     */
    @ApiModelProperty("数据类型")
    private String dataType;

    /**
     *  描述
     */
    @ApiModelProperty("描述")
    private String description;

    /**
     *  创建时间
     */
    @ApiModelProperty("创建时间")
    private LocalDateTime createTime;

    /**
     *  更新时间
     */
    @ApiModelProperty("更新时间")
    private LocalDateTime updateTime;

    /**
     *  逻辑删除 0-未删除 1-已删除
     */
    @ApiModelProperty("逻辑删除 0-未删除 1-已删除")
    private Integer deleted;

}