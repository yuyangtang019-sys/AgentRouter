package com.volunteer.common.core.enums;

import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 用户角色枚举
 */
@Getter
public enum UserRoleEnum {
    
    SUPER_ADMIN(0, "小阳"),
    ADMIN(1, "管理员"),
    USER(2, "普通用户");
    
    private final Integer code;
    private final String description;
    
    private static final Map<Integer, UserRoleEnum> CODE_MAP = new ConcurrentHashMap<>();
    
    static {
        Arrays.stream(UserRoleEnum.values()).forEach(e -> CODE_MAP.put(e.code, e));
    }
    
    UserRoleEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }
    
    /**
     * 根据code获取枚举
     */
    public static UserRoleEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        return CODE_MAP.get(code);
    }
    
    /**
     * 根据code获取描述
     */
    public static String getDescriptionByCode(Integer code) {
        UserRoleEnum roleEnum = getByCode(code);
        return roleEnum == null ? "" : roleEnum.getDescription();
    }
    
    /**
     * 检查code是否有效
     */
    public static boolean isValid(Integer code) {
        return CODE_MAP.containsKey(code);
    }
    
    /**
     * 是否为超级管理员
     */
    public boolean isSuperAdmin() {
        return this == SUPER_ADMIN;
    }
    
    /**
     * 是否为管理员
     */
    public boolean isAdmin() {
        return this == ADMIN;
    }
    
    /**
     * 是否为普通用户
     */
    public boolean isUser() {
        return this == USER;
    }
    
    /**
     * 是否为管理员或超级管理员
     */
    public boolean isAdminOrSuperAdmin() {
        return isAdmin() || isSuperAdmin();
    }
    
    /**
     * 获取枚举选项列表（用于前端下拉框）
     */
    public static Map<Integer, String> getOptions() {
        return Arrays.stream(values())
                .collect(Collectors.toMap(
                        UserRoleEnum::getCode,
                        UserRoleEnum::getDescription
                ));
    }
}
