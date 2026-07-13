package com.volunteer.web.domain.entity;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.volunteer.common.core.enums.SmartUserStatusEnum;
import com.volunteer.common.core.enums.UserRoleEnum;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

/**
 * 智能系统用户表
 *
 * @author zhongzheng
 * @since 2026-04-02 17:07:44
 */
@Data
@TableName("smart_sys_user")
@ApiModel(value = "SmartSysUser", description = "智能系统用户表")
public class SmartSysUserEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     *  主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     *  userId
     */
    @ApiModelProperty("userId")
    private String userId;

    /**
     *  用户名/账号
     */
    @ApiModelProperty("用户名/账号")
    private String username;

    /**
     *  密码（加密存储）
     */
    @ApiModelProperty("密码（加密存储）")
    private String password;

    /**
     *  用户昵称
     */
    @ApiModelProperty("用户昵称")
    private String nickname;

    /**
     *  邮箱
     */
    @ApiModelProperty("邮箱")
    private String email;

    /**
     *  手机号
     */
    @ApiModelProperty("手机号")
    private String phone;

    /**
     *  头像地址
     */
    @ApiModelProperty("头像地址")
    private String avatar;

    /**
     *  状态 0-禁用 1-正常
     * @see SmartUserStatusEnum
     */
    @ApiModelProperty("状态 0-禁用 1-正常")
    private Integer status;

    /**
     *  角色 0-超级管理员 1-管理员 2普通用户
     * @see UserRoleEnum
     */
    @ApiModelProperty("角色 0-超级管理员 1-管理员 2普通用户")
    private Integer role;

    /**
     *  最后登录时间
     */
    @ApiModelProperty("最后登录时间")
    private LocalDateTime lastLoginTime;

    /**
     *  最后登录IP
     */
    @ApiModelProperty("最后登录IP")
    private String lastLoginIp;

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