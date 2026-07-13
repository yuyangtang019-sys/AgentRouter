package com.volunteer.web.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.StringUtils;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.volunteer.common.core.exception.ServiceException;
import com.volunteer.web.domain.entity.SmartDeviceInfoEntity;
import com.volunteer.web.domain.param.OpenRouterDeviceInfoParam;
import com.volunteer.web.mapper.SmartDeviceInfoMapper;
import com.volunteer.web.service.SmartDeviceInfoService;
import com.volunteer.web.service.SmartSysUserService;
import com.volunteer.web.util.PageParams;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.volunteer.common.core.enums.DeletedEnum.NOT_DELETE;

/**
 * 设备基础信息表
 *
 * @author zhongzheng
 * @since 2026-04-13 10:52:08
 */
@Service
@Slf4j
public class SmartDeviceInfoServiceImpl extends ServiceImpl<SmartDeviceInfoMapper, SmartDeviceInfoEntity> implements SmartDeviceInfoService {

    @Autowired
    private SmartDeviceInfoMapper smartDeviceInfoMapper;

    @Autowired
    private SmartSysUserService smartSysUserService;

    @Override
    public Page<SmartDeviceInfoEntity> findPage(PageParams<SmartDeviceInfoEntity> params) {
        LambdaQueryWrapper<SmartDeviceInfoEntity> query = Wrappers.lambdaQuery(SmartDeviceInfoEntity.class);
        query.eq(SmartDeviceInfoEntity::getDeleted, NOT_DELETE.getCode());
        SmartDeviceInfoEntity p = params.getParams();
        if (p != null) {
            query.like(StringUtils.isNotBlank(p.getCustomer()), SmartDeviceInfoEntity::getCustomer, p.getCustomer());
            query.eq(StringUtils.isNotBlank(p.getDeviceType()), SmartDeviceInfoEntity::getDeviceType, p.getDeviceType());
            query.eq(p.getStatus() != null, SmartDeviceInfoEntity::getStatus, p.getStatus());
        }
        query.orderByDesc(SmartDeviceInfoEntity::getCreateTime);
        Page<SmartDeviceInfoEntity> page = params.getPage();
        return smartDeviceInfoMapper.selectPage(page, query);
    }

    @Override
    public List<SmartDeviceInfoEntity> findList(SmartDeviceInfoEntity params) {
        LambdaQueryWrapper<SmartDeviceInfoEntity> query = Wrappers.lambdaQuery(SmartDeviceInfoEntity.class);
        query.eq(SmartDeviceInfoEntity::getDeleted, NOT_DELETE.getCode());
        return smartDeviceInfoMapper.selectList(query);
    }

    @Override
    public SmartDeviceInfoEntity findById(Long id) {
        return smartDeviceInfoMapper.selectById(id);
    }

    @Override
    public boolean add(SmartDeviceInfoEntity smartDeviceInfo) {
        return save(smartDeviceInfo);
    }

    @Override
    public boolean openRouterBind(OpenRouterDeviceInfoParam param) {
        if (StringUtils.isBlank(param.getUserId())) {
            throw new ServiceException("参数错误");
        }
        if (smartSysUserService.findByUserId(param.getUserId()) == null) {
            throw new ServiceException("用户ID不存在");
        }

        boolean exists = lambdaQuery()
                .eq(SmartDeviceInfoEntity::getDeviceId, param.getDeviceId())
                .eq(SmartDeviceInfoEntity::getDeleted, NOT_DELETE.getCode())
                .exists();
        if (exists) {
            throw new ServiceException("当前设备已经绑定");
        }

        SmartDeviceInfoEntity entity = new SmartDeviceInfoEntity();
        BeanUtils.copyProperties(param, entity);
        return save(entity);
    }

    @Override
    public boolean insertBatch(List<SmartDeviceInfoEntity> smartDeviceInfoList) {
        return saveBatch(smartDeviceInfoList);
    }

    @Override
    public boolean update(SmartDeviceInfoEntity smartDeviceInfo) {
        return updateById(smartDeviceInfo);
    }

    @Override
    public boolean updateBatch(List<SmartDeviceInfoEntity> smartDeviceInfoList) {
        return updateBatchById(smartDeviceInfoList);
    }

    @Override
    public boolean deleteByDeviceId(String deviceId) {
        return lambdaUpdate()
                .eq(SmartDeviceInfoEntity::getDeviceId, deviceId)
                .eq(SmartDeviceInfoEntity::getDeleted, NOT_DELETE.getCode())
                .set(SmartDeviceInfoEntity::getDeleted, 1)
                .update();
    }
}
