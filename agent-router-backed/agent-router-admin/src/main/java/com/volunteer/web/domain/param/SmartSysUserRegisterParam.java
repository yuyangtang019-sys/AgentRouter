package com.volunteer.web.domain.param;

import lombok.Data;

@Data
public class SmartSysUserRegisterParam {
    private String username;
    private String password;
    private String nickname;
    private String email;
    private String phone;
}
