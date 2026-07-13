package com.volunteer.web.service;

import com.volunteer.web.domain.entity.SmartLightConfigEntity;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.volunteer.web.util.PageParams;

import java.util.List;

/**
 * 灯光配置参数表
 *
 * @author zhongzheng
 * @since 2026-04-02 09:48:22
 */
public interface SmartLightConfigService extends IService<SmartLightConfigEntity> {

    /**
     * 分页查询
     * @param params 参数
     * @return 分页结果
     */
    Page<SmartLightConfigEntity> findPage(PageParams<SmartLightConfigEntity> params);

    /**
     * 查询列表
     * @param params 参数
     * @return 列表结果
     */
    List<SmartLightConfigEntity> findList(SmartLightConfigEntity params);

    /**
     * 根据ID查询
     * @param id ID
     * @return 实体对象
     */
    SmartLightConfigEntity findById(Long id);

    /**
     * 新增
     * @param smartLightConfig 实体对象
     * @return 是否成功
     */
    boolean add(SmartLightConfigEntity smartLightConfig);

    /**
     * 批量新增
     * @param smartLightConfigList 实体对象集合
     * @return 是否成功
     */
    boolean insertBatch(List<SmartLightConfigEntity> smartLightConfigList);

    /**
     * 更新
     * @param smartLightConfig 实体对象
     * @return 是否成功
     */
    boolean update(SmartLightConfigEntity smartLightConfig);

    /**
     * 批量更新
     * @param smartLightConfig 实体对象集合
     * @return 是否成功
     */
    boolean updateBatch(List<SmartLightConfigEntity> smartLightConfig);

    /**
     * 逻辑删除
     * @param id
     * @return
     */
    boolean deleteById(Long id);
}