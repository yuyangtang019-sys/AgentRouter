package com.volunteer.common.translation.core.impl;

import com.volunteer.common.core.service.UserService;
import com.volunteer.common.translation.annotation.TranslationType;
import com.volunteer.common.translation.constant.TransConstant;
import com.volunteer.common.translation.core.TranslationInterface;
import lombok.AllArgsConstructor;

/**
 * 用户名翻译实现
 *
 * @author zhongzheng
 */
@AllArgsConstructor
@TranslationType(type = TransConstant.USER_ID_TO_NAME)
public class UserNameTranslationImpl implements TranslationInterface<String> {

    private final UserService userService;

    @Override
    public String translation(Object key, String other) {
        if (key instanceof Long id) {
            return userService.selectUserNameById(id);
        }
        return null;
    }
}
