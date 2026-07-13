package com.volunteer.common.core.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户状态
 *
 * @author zhongzheng
 */
@Getter
@AllArgsConstructor
public enum DeletedEnum {

    NOT_DELETE(0,"未删除"),
    IS_DELETE(1,"已删除"),
    ;

    private final int code;
    private final String name;

}
