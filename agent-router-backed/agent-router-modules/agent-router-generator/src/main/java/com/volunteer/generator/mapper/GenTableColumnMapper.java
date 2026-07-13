package com.volunteer.generator.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.volunteer.common.mybatis.core.mapper.BaseMapperPlus;
import com.volunteer.generator.domain.GenTableColumn;

/**
 * 业务字段 数据层
 *
 * @author zhongzheng
 */
@InterceptorIgnore(dataPermission = "true", tenantLine = "true")
public interface GenTableColumnMapper extends BaseMapperPlus<GenTableColumn, GenTableColumn> {

}
