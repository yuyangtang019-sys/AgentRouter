package com.volunteer.web.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.volunteer.web.domain.entity.SmartLightConfigEntity;
import com.volunteer.web.domain.entity.SmartSysUserEntity;
import com.volunteer.web.mapper.SmartSysUserMapper;
import com.volunteer.web.service.SmartSysUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import com.volunteer.web.util.PageParams;
import java.util.List;

import static com.volunteer.common.core.enums.DeletedEnum.NOT_DELETE;

/**
 * 智能系统用户表
 *
 * @author zhongzheng
 * @since 2026-04-02 17:07:44
 */
@Service
@Slf4j
public class SmartSysUserServiceImpl extends ServiceImpl<SmartSysUserMapper, SmartSysUserEntity> implements SmartSysUserService {

    @Autowired
    private SmartSysUserMapper smartSysUserMapper;

    @Override
    public Page<SmartSysUserEntity> findPage(PageParams<SmartSysUserEntity> params) {
        LambdaQueryWrapper<SmartSysUserEntity> query = Wrappers.lambdaQuery(SmartSysUserEntity.class);
        query.eq(SmartSysUserEntity::getDeleted,NOT_DELETE.getCode());
        Page<SmartSysUserEntity> page = params.getPage();
        return smartSysUserMapper.selectPage(page, query);
    }

    @Override
    public List<SmartSysUserEntity> findList(SmartSysUserEntity params){
        LambdaQueryWrapper<SmartSysUserEntity> query = Wrappers.lambdaQuery(SmartSysUserEntity.class);
        query.eq(SmartSysUserEntity::getDeleted,NOT_DELETE.getCode());
        return smartSysUserMapper.selectList(query);
    }

    @Override
    public SmartSysUserEntity findById(Long id) {
        return smartSysUserMapper.selectById(id);
    }

    @Override
    public boolean add(SmartSysUserEntity smartSysUser) {

        return save(smartSysUser);
    }

    @Override
    public boolean insertBatch(List<SmartSysUserEntity> smartSysUserList) {
        return saveBatch(smartSysUserList);
    }

    @Override
    public boolean update(SmartSysUserEntity smartSysUser) {
        return updateById(smartSysUser);
    }

    @Override
    public boolean updateBatch(List<SmartSysUserEntity> smartSysUserList) {
        return updateBatchById(smartSysUserList);
    }

    @Override
    public SmartSysUserEntity findByUsername(String username) {
        LambdaQueryWrapper<SmartSysUserEntity> query = Wrappers.lambdaQuery(SmartSysUserEntity.class)
                .eq(SmartSysUserEntity::getUsername, username)
                .eq(SmartSysUserEntity::getDeleted, NOT_DELETE.getCode())
                .last("limit 1");
        return smartSysUserMapper.selectOne(query);
    }

    @Override
    public SmartSysUserEntity findByUserId(String userId) {
        LambdaQueryWrapper<SmartSysUserEntity> query = Wrappers.lambdaQuery(SmartSysUserEntity.class)
                .eq(SmartSysUserEntity::getUserId, userId)
                .eq(SmartSysUserEntity::getDeleted, NOT_DELETE.getCode())
                .last("limit 1");
        return smartSysUserMapper.selectOne(query);
    }
}
