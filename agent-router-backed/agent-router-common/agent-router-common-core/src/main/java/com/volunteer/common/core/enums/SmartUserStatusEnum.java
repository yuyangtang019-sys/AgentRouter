package com.volunteer.common.core.enums;

import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 状态枚举
 */
@Getter
public enum SmartUserStatusEnum {
    
    DISABLED(0, "禁用"),
    ENABLED(1, "正常");
    
    private final Integer code;
    private final String description;

    private static final Map<Integer, SmartUserStatusEnum> CODE_MAP = new ConcurrentHashMap<>();
    
    static {
        Arrays.stream(SmartUserStatusEnum.values()).forEach(e -> CODE_MAP.put(e.code, e));
    }

    SmartUserStatusEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }
    
    /**
     * 根据code获取枚举
     */
    public static SmartUserStatusEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        return CODE_MAP.get(code);
    }
    
    /**
     * 根据code获取描述
     */
    public static String getDescriptionByCode(Integer code) {
        SmartUserStatusEnum statusEnum = getByCode(code);
        return statusEnum == null ? "" : statusEnum.getDescription();
    }
    
    /**
     * 检查code是否有效
     */
    public static boolean isValid(Integer code) {
        return CODE_MAP.containsKey(code);
    }
    
    /**
     * 是否为启用状态
     */
    public boolean isEnabled() {
        return this == ENABLED;
    }
    
    /**
     * 是否为禁用状态
     */
    public boolean isDisabled() {
        return this == DISABLED;
    }

    /**
     * 获取枚举选项列表（用于前端下拉框）
     */
    public static Map<Integer, String> getOptions() {
        return Arrays.stream(values())
                .collect(Collectors.toMap(
                        SmartUserStatusEnum::getCode,
                        SmartUserStatusEnum::getDescription
                ));
    }
}