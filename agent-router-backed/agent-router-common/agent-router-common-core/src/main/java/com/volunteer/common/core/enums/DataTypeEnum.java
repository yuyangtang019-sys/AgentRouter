package com.volunteer.common.core.enums;

import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 数据类型枚举
 */
@Getter
public enum DataTypeEnum {

    BOOLEAN("BOOLEAN", "布尔值"),
    INTEGER("INTEGER", "int(整数型)"),
    FLOAT("FLOAT", "浮点数"),
    STRING("STRING", "字符串"),
    ENUM("ENUM", "枚举"),
    JSON("JSON", "JSON对象");

    private final String code;
    private final String description;

    private static final Map<String, DataTypeEnum> CODE_MAP = new ConcurrentHashMap<>();

    static {
        Arrays.stream(DataTypeEnum.values()).forEach(e -> CODE_MAP.put(e.code, e));
    }

    DataTypeEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }

    /**
     * 根据code获取枚举
     */
    public static DataTypeEnum getByCode(String code) {
        if (StringUtils.isBlank(code)) {
            return null;
        }
        return CODE_MAP.get(code.toUpperCase());
    }

    /**
     * 根据code获取描述
     */
    public static String getDescriptionByCode(String code) {
        DataTypeEnum dataTypeEnum = getByCode(code);
        return dataTypeEnum == null ? "" : dataTypeEnum.getDescription();
    }

    /**
     * 检查code是否有效
     */
    public static boolean isValid(String code) {
        return CODE_MAP.containsKey(code != null ? code.toUpperCase() : null);
    }

    /**
     * 获取枚举选项列表（用于前端下拉框）
     */
    public static Map<String, String> getOptions() {
        return Arrays.stream(values())
                .collect(Collectors.toMap(
                        DataTypeEnum::getCode,
                        DataTypeEnum::getDescription
                ));
    }
}