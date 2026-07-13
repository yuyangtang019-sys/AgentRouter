package com.volunteer.web.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.volunteer.web.domain.entity.SmartDeviceMonitorSummaryEntity;
import com.volunteer.web.domain.entity.SmartKnowledgeEntryEntity;
import com.volunteer.web.mapper.SmartKnowledgeEntryMapper;
import com.volunteer.web.service.SmartKnowledgeEntryService;
import com.volunteer.web.util.PageParams;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

import static com.volunteer.common.core.enums.DeletedEnum.NOT_DELETE;
import static com.volunteer.common.core.enums.DeletedEnum.IS_DELETE;

/**
 * 知识库表
 *
 * @author zhongzheng
 * @since 2026-04-13 10:36:26
 */
@Service
@Slf4j
public class SmartKnowledgeEntryServiceImpl extends ServiceImpl<SmartKnowledgeEntryMapper, SmartKnowledgeEntryEntity> implements SmartKnowledgeEntryService {

    @Autowired
    private SmartKnowledgeEntryMapper smartKnowledgeEntryMapper;

    @Override
    public Page<SmartKnowledgeEntryEntity> findPage(PageParams<SmartKnowledgeEntryEntity> params) {
        LambdaQueryWrapper<SmartKnowledgeEntryEntity> query = Wrappers.lambdaQuery(SmartKnowledgeEntryEntity.class);
        query.eq(SmartKnowledgeEntryEntity::getDeleted, NOT_DELETE.getCode());
        SmartKnowledgeEntryEntity p = params.getParams();
        if (p != null) {
            if (p.getTitle() != null && !p.getTitle().isBlank()) {
                query.like(SmartKnowledgeEntryEntity::getTitle, p.getTitle());
            }
            if (p.getType() != null) {
                query.eq(SmartKnowledgeEntryEntity::getType, p.getType());
            }
            if (p.getCategory() != null) {
                query.eq(SmartKnowledgeEntryEntity::getCategory, p.getCategory());
            }
        }
        query.orderByDesc(SmartKnowledgeEntryEntity::getUpdateTime);
        return smartKnowledgeEntryMapper.selectPage(params.getPage(), query);
    }

    @Override
    public List<SmartKnowledgeEntryEntity> findList(SmartKnowledgeEntryEntity params){
        LambdaQueryWrapper<SmartKnowledgeEntryEntity> query = Wrappers.lambdaQuery(SmartKnowledgeEntryEntity.class);
        query.eq(SmartKnowledgeEntryEntity::getDeleted,NOT_DELETE.getCode());
        return smartKnowledgeEntryMapper.selectList(query);
    }

    @Override
    public SmartKnowledgeEntryEntity findById(Long id) {
        return smartKnowledgeEntryMapper.selectById(id);
    }

    @Override
    public boolean add(SmartKnowledgeEntryEntity smartKnowledgeEntry) {
        LocalDateTime now = LocalDateTime.now();
        smartKnowledgeEntry.setCreateTime(now);
        smartKnowledgeEntry.setUpdateTime(now);
        smartKnowledgeEntry.setDeleted(NOT_DELETE.getCode());
        if (smartKnowledgeEntry.getVectorCount() == null) {
            smartKnowledgeEntry.setVectorCount(0);
        }
        if (smartKnowledgeEntry.getCategory() == null) {
            smartKnowledgeEntry.setCategory(0);
        }
        if (smartKnowledgeEntry.getTags() == null) {
            smartKnowledgeEntry.setTags("");
        }
        if (smartKnowledgeEntry.getSource() == null) {
            smartKnowledgeEntry.setSource("");
        }
        if (smartKnowledgeEntry.getContent() == null) {
            smartKnowledgeEntry.setContent("");
        }
        return save(smartKnowledgeEntry);
    }

    @Override
    public boolean insertBatch(List<SmartKnowledgeEntryEntity> smartKnowledgeEntryList) {
        return saveBatch(smartKnowledgeEntryList);
    }

    @Override
    public boolean update(SmartKnowledgeEntryEntity smartKnowledgeEntry) {
        smartKnowledgeEntry.setUpdateTime(LocalDateTime.now());
        return updateById(smartKnowledgeEntry);
    }

    @Override
    public boolean updateBatch(List<SmartKnowledgeEntryEntity> smartKnowledgeEntryList) {
        return updateBatchById(smartKnowledgeEntryList);
    }

    @Override
    public boolean deleteById(Long id) {
        SmartKnowledgeEntryEntity entity = new SmartKnowledgeEntryEntity();
        entity.setId(id);
        entity.setDeleted(IS_DELETE.getCode());
        return updateById(entity);
    }

    @Override
    public boolean deleteBatch(List<Long> ids) {
        List<SmartKnowledgeEntryEntity> list = ids.stream().map(id -> {
            SmartKnowledgeEntryEntity entity = new SmartKnowledgeEntryEntity();
            entity.setId(id);
            entity.setDeleted(IS_DELETE.getCode());
            return entity;
        }).collect(Collectors.toList());
        return updateBatchById(list);
    }
}