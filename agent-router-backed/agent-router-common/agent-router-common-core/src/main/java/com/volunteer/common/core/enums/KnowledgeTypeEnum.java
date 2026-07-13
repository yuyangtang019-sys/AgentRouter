package com.volunteer.common.core.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 知识类型枚举
 */
@Getter
public enum KnowledgeTypeEnum {
    
    DOCUMENT(1, "规范文档"),
    QA(2, "产品问答"),
    RULE(3, "控制规则"),
    EXAMPLE(4, "产品示例");
    
    private final Integer code;
    private final String name;
    
    private static final Map<Integer, KnowledgeTypeEnum> CODE_MAP = new ConcurrentHashMap<>();

    static {
        Arrays.stream(values()).forEach(type -> {
            CODE_MAP.put(type.code, type);
        });
    }
    
    KnowledgeTypeEnum(Integer code, String name) {
        this.code = code;
        this.name = name;
    }
    
    /**
     * JSON序列化时使用code
     */
    @JsonValue
    public Integer getCode() {
        return code;
    }
    
    /**
     * JSON反序列化时使用code创建枚举
     */
    @JsonCreator
    public static KnowledgeTypeEnum fromCode(Integer code) {
        if (code == null) {
            return null;
        }
        return CODE_MAP.get(code);
    }
    
    /**
     * 根据name获取枚举
     */
    public static KnowledgeTypeEnum fromName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return null;
        }
        for (KnowledgeTypeEnum type : values()) {
            if (type.getName().equals(name)) {
                return type;
            }
        }
        return null;
    }
    
    /**
     * 检查是否为文档类型
     */
    public boolean isDocument() {
        return this == DOCUMENT;
    }
    
    /**
     * 检查是否为问答类型
     */
    public boolean isQa() {
        return this == QA;
    }
    
    /**
     * 获取枚举选项列表（用于前端下拉框）
     */
    public static Map<Integer, String> getOptions() {
        return Arrays.stream(values())
                .collect(Collectors.toMap(
                    KnowledgeTypeEnum::getCode,
                    KnowledgeTypeEnum::getName
                ));
    }
}