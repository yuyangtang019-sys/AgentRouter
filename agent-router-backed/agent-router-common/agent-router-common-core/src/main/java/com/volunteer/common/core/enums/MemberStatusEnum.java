package com.volunteer.common.core.enums;

/**
 * 会员状态枚举类
 */
public enum MemberStatusEnum {
    /**
     * 正常状态
     */
    NORMAL(0, "正常"),

    /**
     * 已过期状态
     */
    EXPIRED(1, "已过期"),

    /**
     * 冻结状态
     */
    FROZEN(2, "冻结");

    // 成员变量
    private final Integer code; // 状态码
    private final String description; // 描述

    // 构造方法
    MemberStatusEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    // 获取状态码
    public Integer getCode() {
        return code;
    }

    // 获取描述
    public String getDescription() {
        return description;
    }

    // 根据状态码获取对应的枚举值
    public static MemberStatusEnum fromCode(Integer code) {
        if (code == null) {
            return null; // 如果传入的状态码为 null，返回 null
        }
        for (MemberStatusEnum status : values()) {
            if (status.getCode().equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知的会员状态码: " + code);
    }

    // 覆盖 toString 方法，便于打印和调试
    @Override
    public String toString() {
        return String.format("MemberStatus[code=%d, description=%s]", code, description);
    }
}
