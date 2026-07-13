package com.volunteer.web.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.volunteer.web.domain.entity.SmartKnowledgeEntryEntity;
import com.volunteer.web.util.PageParams;

import java.util.List;

/**
 * 知识库表
 *
 * @author zhongzheng
 * @since 2026-04-13 10:36:26
 */
public interface SmartKnowledgeEntryService extends IService<SmartKnowledgeEntryEntity> {

    /**
     * 分页查询
     * @param params 参数
     * @return 分页结果
     */
    Page<SmartKnowledgeEntryEntity> findPage(PageParams<SmartKnowledgeEntryEntity> params);

    /**
     * 查询列表
     * @param params 参数
     * @return 列表结果
     */
    List<SmartKnowledgeEntryEntity> findList(SmartKnowledgeEntryEntity params);

    /**
     * 根据ID查询
     * @param id ID
     * @return 实体对象
     */
    SmartKnowledgeEntryEntity findById(Long id);

    /**
     * 新增
     * @param smartKnowledgeEntry 实体对象
     * @return 是否成功
     */
    boolean add(SmartKnowledgeEntryEntity smartKnowledgeEntry);

    /**
     * 批量新增
     * @param smartKnowledgeEntryList 实体对象集合
     * @return 是否成功
     */
    boolean insertBatch(List<SmartKnowledgeEntryEntity> smartKnowledgeEntryList);

    /**
     * 更新
     * @param smartKnowledgeEntry 实体对象
     * @return 是否成功
     */
    boolean update(SmartKnowledgeEntryEntity smartKnowledgeEntry);

    /**
     * 批量更新
     * @param smartKnowledgeEntryList 实体对象集合
     * @return 是否成功
     */
    boolean updateBatch(List<SmartKnowledgeEntryEntity> smartKnowledgeEntryList);

    /**
     * 逻辑删除（单条）
     * @param id ID
     * @return 是否成功
     */
    boolean deleteById(Long id);

    /**
     * 逻辑删除（批量）
     * @param ids ID列表
     * @return 是否成功
     */
    boolean deleteBatch(List<Long> ids);
}