package com.volunteer.common.core.enums;

import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 设备类型枚举
 */
@Getter
public enum DeviceTypeEnum {
    
    LIGHT("LIGHT", "灯光设备"),
    SENSOR("SENSOR", "传感器"),
    CONTROLLER("CONTROLLER", "控制器"),
    ACTUATOR("ACTUATOR", "执行元件");
    
    private final String code;
    private final String description;
    
    private static final Map<String, DeviceTypeEnum> CODE_MAP = new ConcurrentHashMap<>();
    private static final Map<String, DeviceTypeEnum> DESCRIPTION_MAP = new ConcurrentHashMap<>();
    
    static {
        Arrays.stream(DeviceTypeEnum.values()).forEach(e -> {
            CODE_MAP.put(e.code, e);
            DESCRIPTION_MAP.put(e.description, e);
        });
    }
    
    DeviceTypeEnum(String code, String description) {
        this.code = code;
        this.description = description;
    }
    
    /**
     * 根据code获取枚举
     */
    public static DeviceTypeEnum getByCode(String code) {
        if (StringUtils.isBlank(code)) {
            return null;
        }
        return CODE_MAP.get(code.toUpperCase());
    }
    
    /**
     * 根据code获取枚举，如果不存在抛出异常
     */
    public static DeviceTypeEnum getByCodeOrThrow(String code) {
        DeviceTypeEnum type = getByCode(code);
        if (type == null) {
            throw new IllegalArgumentException("无效的设备类型编码：" + code);
        }
        return type;
    }
    
    /**
     * 根据code获取描述
     */
    public static String getDescriptionByCode(String code) {
        DeviceTypeEnum typeEnum = getByCode(code);
        return typeEnum == null ? "" : typeEnum.getDescription();
    }
    
    /**
     * 根据描述获取枚举
     */
    public static DeviceTypeEnum getByDescription(String description) {
        if (StringUtils.isBlank(description)) {
            return null;
        }
        return DESCRIPTION_MAP.get(description);
    }
    
    /**
     * 根据描述获取code
     */
    public static String getCodeByDescription(String description) {
        DeviceTypeEnum typeEnum = getByDescription(description);
        return typeEnum == null ? null : typeEnum.getCode();
    }
    
    /**
     * 检查code是否有效
     */
    public static boolean isValid(String code) {
        if (StringUtils.isBlank(code)) {
            return false;
        }
        return CODE_MAP.containsKey(code.toUpperCase());
    }
    
    /**
     * 是否为灯光设备
     */
    public boolean isLight() {
        return this == LIGHT;
    }
    
    /**
     * 是否为传感器
     */
    public boolean isSensor() {
        return this == SENSOR;
    }
    
    /**
     * 是否为控制器
     */
    public boolean isController() {
        return this == CONTROLLER;
    }
    
    /**
     * 是否为执行元件
     */
    public boolean isActuator() {
        return this == ACTUATOR;
    }
    
    /**
     * 是否为控制类设备（控制器和执行元件）
     */
    public boolean isControlDevice() {
        return isController() || isActuator();
    }
    
    /**
     * 是否为感知类设备（传感器）
     */
    public boolean isSensingDevice() {
        return isSensor();
    }
    
    /**
     * 是否为执行类设备（执行元件）
     */
    public boolean isExecutionDevice() {
        return isActuator();
    }
    
    /**
     * 是否为输出类设备（灯光设备和执行元件）
     */
    public boolean isOutputDevice() {
        return isLight() || isActuator();
    }
    
    /**
     * 获取枚举选项列表（用于前端下拉框）
     */
    public static Map<String, String> getOptions() {
        return Arrays.stream(values())
                .collect(Collectors.toMap(
                        DeviceTypeEnum::getCode,
                        DeviceTypeEnum::getDescription
                ));
    }
    
    /**
     * 获取枚举选项列表（按描述排序，用于前端下拉框）
     */
    public static Map<String, String> getOrderedOptions() {
        return Arrays.stream(values())
                .sorted((a, b) -> a.getDescription().compareTo(b.getDescription()))
                .collect(Collectors.toMap(
                        DeviceTypeEnum::getCode,
                        DeviceTypeEnum::getDescription
                ));
    }
    
    /**
     * 获取所有类型的描述列表
     */
    public static String[] getAllDescriptions() {
        return Arrays.stream(values())
                .map(DeviceTypeEnum::getDescription)
                .toArray(String[]::new);
    }
    
    /**
     * 获取所有类型的编码列表
     */
    public static String[] getAllCodes() {
        return Arrays.stream(values())
                .map(DeviceTypeEnum::getCode)
                .toArray(String[]::new);
    }
    
    /**
     * 获取控制类设备类型列表
     */
    public static DeviceTypeEnum[] getControlDevices() {
        return Arrays.stream(values())
                .filter(DeviceTypeEnum::isControlDevice)
                .toArray(DeviceTypeEnum[]::new);
    }
    
    /**
     * 获取输出类设备类型列表
     */
    public static DeviceTypeEnum[] getOutputDevices() {
        return Arrays.stream(values())
                .filter(DeviceTypeEnum::isOutputDevice)
                .toArray(DeviceTypeEnum[]::new);
    }
    
    /**
     * 将设备类型转换为小写（用于某些特定场景）
     */
    public String getCodeLowerCase() {
        return code.toLowerCase();
    }
    
    /**
     * 获取设备类型图标（可根据实际需求实现）
     */
    public String getIcon() {
        switch (this) {
            case LIGHT:
                return "light-bulb";
            case SENSOR:
                return "sensor";
            case CONTROLLER:
                return "controller";
            case ACTUATOR:
                return "actuator";
            default:
                return "device";
        }
    }
    
    @Override
    public String toString() {
        return String.format("%s(%s)", description, code);
    }
}