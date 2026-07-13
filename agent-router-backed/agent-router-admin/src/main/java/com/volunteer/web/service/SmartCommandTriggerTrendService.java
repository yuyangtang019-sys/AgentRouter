package com.volunteer.web.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.volunteer.web.domain.entity.SmartCommandTriggerTrendEntity;
import com.volunteer.web.util.PageParams;

import java.util.List;

/**
 * 指令触发趋势表（按日统计）
 *
 * @author zhongzheng
 * @since 2026-04-13 11:02:18
 */
public interface SmartCommandTriggerTrendService extends IService<SmartCommandTriggerTrendEntity> {

    /**
     * 分页查询
     * @param params 参数
     * @return 分页结果
     */
    Page<SmartCommandTriggerTrendEntity> findPage(PageParams<SmartCommandTriggerTrendEntity> params);

    /**
     * 查询列表
     * @param params 参数
     * @return 列表结果
     */
    List<SmartCommandTriggerTrendEntity> findList(SmartCommandTriggerTrendEntity params);

    /**
     * 根据ID查询
     * @param id ID
     * @return 实体对象
     */
    SmartCommandTriggerTrendEntity findById(Long id);

    /**
     * 新增
     * @param smartCommandTriggerTrend 实体对象
     * @return 是否成功
     */
    boolean add(SmartCommandTriggerTrendEntity smartCommandTriggerTrend);

    /**
     * 批量新增
     * @param smartCommandTriggerTrendList 实体对象集合
     * @return 是否成功
     */
    boolean insertBatch(List<SmartCommandTriggerTrendEntity> smartCommandTriggerTrendList);

    /**
     * 更新
     * @param smartCommandTriggerTrend 实体对象
     * @return 是否成功
     */
    boolean update(SmartCommandTriggerTrendEntity smartCommandTriggerTrend);

    /**
     * 批量更新
     * @param smartCommandTriggerTrendList 实体对象集合
     * @return 是否成功
     */
    boolean updateBatch(List<SmartCommandTriggerTrendEntity> smartCommandTriggerTrendList);
}
