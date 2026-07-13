package com.volunteer.common.core.enums;

import cn.hutool.core.map.MapUtil;

import java.util.Map;

/**
 * 商品的用途
 *
 * @author 代故
 * @date 2020/5/8 5:04 PM
 */
public enum RiskTypeEnum {

    SPRINT(1, "冲刺"),
    STABLE(2, "稳定"),
    PROTECT(3, "保护"),
    ;

    private int code;

    private String name;

    private static final Map<Integer, RiskTypeEnum> valueMAP;

    private static final Map<String, RiskTypeEnum> nameMAP;

    static {
        RiskTypeEnum[] values = values();
        valueMAP = MapUtil.newConcurrentHashMap(values.length);
        nameMAP = MapUtil.newConcurrentHashMap(values.length);
        for (RiskTypeEnum value : values) {
            valueMAP.put(value.code, value);
            nameMAP.put(value.name, value);
        }
    }

    RiskTypeEnum(int code, String name) {

        this.code = code;
        this.name = name;
    }

    /**
     * 获取值对应的枚举对象
     *
     * @param code
     * @return
     */
    public static RiskTypeEnum getInstance(int code) {

        return valueMAP.get(code);
    }

    /**
     * 获取值对应的枚举对象
     *
     * @param name
     * @return
     */
    public static RiskTypeEnum getInstance(String name) {
        return nameMAP.get(name);
    }

    public int getCode() {

        return code;
    }

    public void setCode(int code) {

        this.code = code;
    }

    public String getName() {

        return name;
    }

    public void setName(String name) {

        this.name = name;
    }

    public int code() {

        return getCode();
    }

    public static RiskTypeEnum codeOf(int code) {

        return getInstance(code);
    }

}
