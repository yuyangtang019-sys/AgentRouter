package com.volunteer.web.service;

import com.volunteer.web.domain.entity.SmartSysUserEntity;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.volunteer.web.util.PageParams;

import java.util.List;

/**
 * 智能系统用户表
 *
 * @author zhongzheng
 * @since 2026-04-02 17:07:44
 */
public interface SmartSysUserService extends IService<SmartSysUserEntity> {

    /**
     * 分页查询
     * @param params 参数
     * @return 分页结果
     */
    Page<SmartSysUserEntity> findPage(PageParams<SmartSysUserEntity> params);

    /**
     * 查询列表
     * @param params 参数
     * @return 列表结果
     */
    List<SmartSysUserEntity> findList(SmartSysUserEntity params);

    /**
     * 根据ID查询
     * @param id ID
     * @return 实体对象
     */
    SmartSysUserEntity findById(Long id);

    /**
     * 新增
     * @param smartSysUser 实体对象
     * @return 是否成功
     */
    boolean add(SmartSysUserEntity smartSysUser);

    /**
     * 批量新增
     * @param smartSysUserList 实体对象集合
     * @return 是否成功
     */
    boolean insertBatch(List<SmartSysUserEntity> smartSysUserList);

    /**
     * 更新
     * @param smartSysUser 实体对象
     * @return 是否成功
     */
    boolean update(SmartSysUserEntity smartSysUser);

    /**
     * 批量更新
     * @param smartSysUserList 实体对象集合
     * @return 是否成功
     */
    boolean updateBatch(List<SmartSysUserEntity> smartSysUserList);

    SmartSysUserEntity findByUsername(String username);

    /**
     * 根据userId查询
     * @param userId 用户标识
     * @return 实体对象
     */
    SmartSysUserEntity findByUserId(String userId);
}
