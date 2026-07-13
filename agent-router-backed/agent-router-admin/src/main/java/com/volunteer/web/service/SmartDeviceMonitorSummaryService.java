package com.volunteer.web.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.volunteer.web.domain.entity.SmartDeviceMonitorSummaryEntity;
import com.volunteer.web.util.PageParams;

import java.util.List;

/**
 * 设备监控指标汇总表（按日统计）
 *
 * @author zhongzheng
 * @since 2026-04-13 10:56:48
 */
public interface SmartDeviceMonitorSummaryService extends IService<SmartDeviceMonitorSummaryEntity> {

    /**
     * 分页查询
     * @param params 参数
     * @return 分页结果
     */
    Page<SmartDeviceMonitorSummaryEntity> findPage(PageParams<SmartDeviceMonitorSummaryEntity> params);

    /**
     * 查询列表
     * @param params 参数
     * @return 列表结果
     */
    List<SmartDeviceMonitorSummaryEntity> findList(SmartDeviceMonitorSummaryEntity params);

    /**
     * 根据ID查询
     * @param id ID
     * @return 实体对象
     */
    SmartDeviceMonitorSummaryEntity findById(Long id);

    /**
     * 新增
     * @param smartDeviceMonitorSummary 实体对象
     * @return 是否成功
     */
    boolean add(SmartDeviceMonitorSummaryEntity smartDeviceMonitorSummary);

    /**
     * 批量新增
     * @param smartDeviceMonitorSummaryList 实体对象集合
     * @return 是否成功
     */
    boolean insertBatch(List<SmartDeviceMonitorSummaryEntity> smartDeviceMonitorSummaryList);

    /**
     * 更新
     * @param smartDeviceMonitorSummary 实体对象
     * @return 是否成功
     */
    boolean update(SmartDeviceMonitorSummaryEntity smartDeviceMonitorSummary);

    /**
     * 批量更新
     * @param smartDeviceMonitorSummaryList 实体对象集合
     * @return 是否成功
     */
    boolean updateBatch(List<SmartDeviceMonitorSummaryEntity> smartDeviceMonitorSummaryList);
}
