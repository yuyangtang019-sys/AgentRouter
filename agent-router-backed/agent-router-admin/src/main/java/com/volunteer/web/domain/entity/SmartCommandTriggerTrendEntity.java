package com.volunteer.web.domain.entity;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 指令触发趋势表（按日统计）
 *
 * @author zhongzheng
 * @since 2026-04-13 11:02:18
 */
@Data
@TableName("smart_command_trigger_trend")
public class SmartCommandTriggerTrendEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     *  主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     *  统计日期（如：2025-04-04）
     */
    private LocalDate statDate;

    /**
     *  当日指令触发次数
     */
    private Integer commandCount;

    /**
     *  创建时间
     */
    private LocalDateTime createTime;

    /**
     *  更新时间
     */
    private LocalDateTime updateTime;

    /**
     *  逻辑删除：0-未删除，1-已删除
     */
    private Integer deleted;

}
