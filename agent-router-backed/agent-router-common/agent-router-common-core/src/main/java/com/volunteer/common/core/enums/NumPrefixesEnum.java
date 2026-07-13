package com.volunteer.common.core.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 标识编号枚举
 *
 * @author zhongzheng
 */
@Getter
@AllArgsConstructor
public enum NumPrefixesEnum {

    USER_PREFIX("普通用户注册", "100")

    ;

    private final String info;
    private final String code;

}
