package com.volunteer.common.core.enums;

import lombok.Getter;
import org.apache.commons.lang3.StringUtils;

import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 设备状态枚举
 */
@Getter
public enum DeviceStatusEnum {
    
    OFFLINE(0, "离线"),
    ONLINE(1, "在线"),
    FAULT(2, "故障");
    
    private final Integer code;
    private final String description;
    
    private static final Map<Integer, DeviceStatusEnum> CODE_MAP = new ConcurrentHashMap<>();
    
    static {
        Arrays.stream(DeviceStatusEnum.values()).forEach(e -> CODE_MAP.put(e.code, e));
    }
    
    DeviceStatusEnum(Integer code, String description) {
        this.code = code;
        this.description = description;
    }
    
    /**
     * 根据code获取枚举
     */
    public static DeviceStatusEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        return CODE_MAP.get(code);
    }
    
    /**
     * 根据code获取描述
     */
    public static String getDescriptionByCode(Integer code) {
        DeviceStatusEnum statusEnum = getByCode(code);
        return statusEnum == null ? "" : statusEnum.getDescription();
    }
    
    /**
     * 检查code是否有效
     */
    public static boolean isValid(Integer code) {
        return CODE_MAP.containsKey(code);
    }
    
    /**
     * 是否为在线状态
     */
    public boolean isOnline() {
        return this == ONLINE;
    }
    
    /**
     * 是否为离线状态
     */
    public boolean isOffline() {
        return this == OFFLINE;
    }
    
    /**
     * 是否为故障状态
     */
    public boolean isFault() {
        return this == FAULT;
    }
    
    /**
     * 获取枚举选项列表（用于前端下拉框）
     */
    public static Map<Integer, String> getOptions() {
        return Arrays.stream(values())
                .collect(Collectors.toMap(
                        DeviceStatusEnum::getCode,
                        DeviceStatusEnum::getDescription
                ));
    }
}