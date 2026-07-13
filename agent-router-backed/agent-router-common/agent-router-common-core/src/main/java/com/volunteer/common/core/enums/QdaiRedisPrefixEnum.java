package com.volunteer.common.core.enums;

import java.time.Duration;
import java.util.Random;

/**
 * @author 华烬
 * @date 2022/06/28
 * redis前缀枚举
 */
public enum QdaiRedisPrefixEnum {

    TEST("TEST:",Duration.ofMinutes(10)),

    ;

    QdaiRedisPrefixEnum(String key, Duration duration) {
        this.key = key;
        this.duration = duration;
    }

    private final String key;
    private final Duration duration;

    public String getKey() {
        return key;
    }

    public Duration getDuration() {
        return duration;
    }

}
