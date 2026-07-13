package com.volunteer.common.core.enums;

/**
 * 次数留痕记录类型枚举类
 */
public enum UsageRecordLogTypeEnum {

    /**
     * 新会员
     */
    NEW_MEMBER(0, "新会员"),

    /**
     * 使用
     */
    USAGE(1, "使用"),

    /**
     * 充值
     */
    RECHARGE(2, "充值");

    // 成员变量
    private final Integer code; // 类型码
    private final String description; // 描述

    // 构造方法
    UsageRecordLogTypeEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }

    // 获取类型码
    public Integer getCode() {
        return code;
    }

    // 获取描述
    public String getDescription() {
        return description;
    }

    // 根据类型码获取对应的枚举值
    public static UsageRecordLogTypeEnum fromCode(Integer code) {
        if (code == null) {
            return null; // 如果传入的类型码为 null，返回 null
        }
        for (UsageRecordLogTypeEnum type : values()) {
            if (type.getCode().equals(code)) {
                return type;
            }
        }
        throw new IllegalArgumentException("未知的记录类型码: " + code);
    }

    // 覆盖 toString 方法，便于打印和调试
    @Override
    public String toString() {
        return String.format("UsageRecordLogTypeEnum[code=%d, description=%s]", code, description);
    }
}