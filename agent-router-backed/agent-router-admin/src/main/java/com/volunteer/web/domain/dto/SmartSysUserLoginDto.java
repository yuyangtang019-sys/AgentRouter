package com.volunteer.web.domain.dto;

import com.volunteer.common.core.enums.UserRoleEnum;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

@Data
public class SmartSysUserLoginDto {
    private String userId;
    private String username;
    private String nickname;
    private String token;
    private long expireIn;

    /**
     *  角色 0-超级管理员 1-管理员 2普通用户
     * @see UserRoleEnum
     */
    private Integer role;
}
