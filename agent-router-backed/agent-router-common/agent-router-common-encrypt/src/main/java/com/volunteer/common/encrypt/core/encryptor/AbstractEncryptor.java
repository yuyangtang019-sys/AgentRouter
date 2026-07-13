package com.volunteer.common.encrypt.core.encryptor;

import com.volunteer.common.encrypt.core.EncryptContext;
import com.volunteer.common.encrypt.core.IEncryptor;

/**
 * 所有加密执行者的基类
 *
 * @author zhongzheng
 * @version 4.6.0
 */
public abstract class AbstractEncryptor implements IEncryptor {

    public AbstractEncryptor(EncryptContext context) {
        // 用户配置校验与配置注入
    }

}
