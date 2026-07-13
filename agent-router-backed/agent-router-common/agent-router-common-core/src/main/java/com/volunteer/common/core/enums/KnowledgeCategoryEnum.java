package com.volunteer.common.core.enums;

import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 知识库分类枚举
 */
@Getter
public enum KnowledgeCategoryEnum {
    
    DOCUMENT(1, "照明行业知识"),
    QA(2, "照明行业规范"),
    RULE(3, "照明产品自建知识库");
    
    private final Integer code;
    private final String description;
    
    private static final Map<Integer, KnowledgeCategoryEnum> CODE_MAP = new ConcurrentHashMap<>();
    
    static {
        Arrays.stream(KnowledgeCategoryEnum.values()).forEach(e -> CODE_MAP.put(e.code, e));
    }
    
    KnowledgeCategoryEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }
    
    /**
     * 根据code获取枚举
     */
    public static KnowledgeCategoryEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        return CODE_MAP.get(code);
    }
    
    /**
     * 根据code获取枚举，如果不存在抛出异常
     */
    public static KnowledgeCategoryEnum getByCodeOrThrow(Integer code) {
        KnowledgeCategoryEnum category = getByCode(code);
        if (category == null) {
            throw new IllegalArgumentException("无效的知识库分类编码：" + code);
        }
        return category;
    }
    
    /**
     * 根据code获取描述
     */
    public static String getDescriptionByCode(Integer code) {
        KnowledgeCategoryEnum categoryEnum = getByCode(code);
        return categoryEnum == null ? "" : categoryEnum.getDescription();
    }
    
    /**
     * 根据描述获取枚举
     */
    public static KnowledgeCategoryEnum getByDescription(String description) {
        if (StringUtils.isBlank(description)) {
            return null;
        }
        for (KnowledgeCategoryEnum category : values()) {
            if (category.getDescription().equals(description)) {
                return category;
            }
        }
        return null;
    }
    
    /**
     * 根据描述获取code
     */
    public static Integer getCodeByDescription(String description) {
        KnowledgeCategoryEnum categoryEnum = getByDescription(description);
        return categoryEnum == null ? null : categoryEnum.getCode();
    }
    
    /**
     * 检查code是否有效
     */
    public static boolean isValid(Integer code) {
        return CODE_MAP.containsKey(code);
    }
    
    /**
     * 是否为文档分类
     */
    public boolean isDocument() {
        return this == DOCUMENT;
    }
    
    /**
     * 是否为问答分类
     */
    public boolean isQa() {
        return this == QA;
    }
    
    /**
     * 是否为规则分类
     */
    public boolean isRule() {
        return this == RULE;
    }
    
    /**
     * 获取枚举选项列表（用于前端下拉框）
     */
    public static Map<Integer, String> getOptions() {
        return Arrays.stream(values())
                .collect(Collectors.toMap(
                        KnowledgeCategoryEnum::getCode,
                        KnowledgeCategoryEnum::getDescription
                ));
    }
    
    /**
     * 获取所有分类的描述列表
     */
    public static String[] getAllDescriptions() {
        return Arrays.stream(values())
                .map(KnowledgeCategoryEnum::getDescription)
                .toArray(String[]::new);
    }
    
    /**
     * 获取所有分类的编码列表
     */
    public static Integer[] getAllCodes() {
        return Arrays.stream(values())
                .map(KnowledgeCategoryEnum::getCode)
                .toArray(Integer[]::new);
    }
    
    @Override
    public String toString() {
        return String.format("%s(%d)", description, code);
    }
}