package com.volunteer.web.domain.entity;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 设备监控指标汇总表（按日统计）
 *
 * @author zhongzheng
 * @since 2026-04-13 10:56:48
 */
@Data
@TableName("smart_device_monitor_summary")
public class SmartDeviceMonitorSummaryEntity implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     *  主键ID
     */
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     *  统计日期（如：2025-04-10）
     */
    private LocalDate statDate;

    /**
     *  AI模组总数
     */
    private Integer totalModules;

    /**
     *  今日指令触发次数
     */
    private Integer todayCommandCount;

    /**
     *  设备响应成功率（如：99.80%）
     */
    private BigDecimal responseSuccessRate;

    /**
     *  今日数据传输量（单位：GB）
     */
    private BigDecimal todayDataTraffic;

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
