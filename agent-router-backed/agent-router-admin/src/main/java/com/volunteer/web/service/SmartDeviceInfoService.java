package com.volunteer.web.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.volunteer.web.domain.entity.SmartDeviceInfoEntity;
import com.volunteer.web.domain.param.OpenRouterDeviceInfoParam;
import com.volunteer.web.util.PageParams;

import java.util.List;

/**
 * 设备基础信息表
 *
 * @author zhongzheng
 * @since 2026-04-13 10:52:08
 */
public interface SmartDeviceInfoService extends IService<SmartDeviceInfoEntity> {

    /**
     * 分页查询
     * @param params 参数
     * @return 分页结果
     */
    Page<SmartDeviceInfoEntity> findPage(PageParams<SmartDeviceInfoEntity> params);

    /**
     * 查询列表
     * @param params 参数
     * @return 列表结果
     */
    List<SmartDeviceInfoEntity> findList(SmartDeviceInfoEntity params);

    /**
     * 根据ID查询
     * @param id ID
     * @return 实体对象
     */
    SmartDeviceInfoEntity findById(Long id);

    /**
     * 新增
     * @param smartDeviceInfo 实体对象
     * @return 是否成功
     */
    boolean add(SmartDeviceInfoEntity smartDeviceInfo);

    /**
     * OpenRouter绑定设备
     * @param param 实体对象
     * @return 是否成功
     */
    boolean openRouterBind(OpenRouterDeviceInfoParam param);

    /**
     * 批量新增
     * @param smartDeviceInfoList 实体对象集合
     * @return 是否成功
     */
    boolean insertBatch(List<SmartDeviceInfoEntity> smartDeviceInfoList);

    /**
     * 更新
     * @param smartDeviceInfo 实体对象
     * @return 是否成功
     */
    boolean update(SmartDeviceInfoEntity smartDeviceInfo);

    /**
     * 批量更新
     * @param smartDeviceInfoList 实体对象集合
     * @return 是否成功
     */
    boolean updateBatch(List<SmartDeviceInfoEntity> smartDeviceInfoList);

    /**
     * 根据设备ID逻辑删除
     * @param deviceId 设备唯一ID
     * @return 是否成功
     */
    boolean deleteByDeviceId(String deviceId);
}
