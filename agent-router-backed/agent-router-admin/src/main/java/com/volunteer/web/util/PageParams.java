package com.volunteer.web.util;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;

import java.io.Serializable;

/**
 * 分页参数
 *
 * @author zhongzheng
 * @since 2026-04-02 09:48:22
 */
@Data
@ApiModel(value = "PageResult", description = "分页参数")
public class PageParams<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("查询参数")
    private T params;

    @ApiModelProperty("当前页")
    private int current;

    @ApiModelProperty("每页条数")
    private int pageSize;


    public Page getPage() {
        return new Page<>(this.current, this.pageSize);
    }
}