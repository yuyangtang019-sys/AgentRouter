package com.volunteer.web.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.volunteer.web.domain.entity.SmartMenuEntity;
import com.volunteer.web.domain.entity.SmartRoleMenuEntity;
import com.volunteer.web.domain.vo.SmartMenuTreeVo;
import com.volunteer.web.mapper.SmartMenuMapper;
import com.volunteer.web.mapper.SmartRoleMenuMapper;
import com.volunteer.web.service.SmartMenuService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 系统菜单权限服务实现
 *
 * @author zhongzheng
 */
@Service
@Slf4j
public class SmartMenuServiceImpl implements SmartMenuService {

    @Autowired
    private SmartMenuMapper smartMenuMapper;

    @Autowired
    private SmartRoleMenuMapper smartRoleMenuMapper;

    @Override
    public List<SmartMenuTreeVo> getMenuTree() {
        LambdaQueryWrapper<SmartMenuEntity> query = Wrappers.lambdaQuery(SmartMenuEntity.class)
                .eq(SmartMenuEntity::getStatus, 0)
                .orderByAsc(SmartMenuEntity::getOrderNum);
        List<SmartMenuEntity> all = smartMenuMapper.selectList(query);
        return buildTree(all, 0L);
    }

    private List<SmartMenuTreeVo> buildTree(List<SmartMenuEntity> all, Long parentId) {
        return all.stream()
                .filter(m -> parentId.equals(m.getParentId()))
                .map(m -> {
                    SmartMenuTreeVo vo = new SmartMenuTreeVo();
                    BeanUtils.copyProperties(m, vo);
                    List<SmartMenuTreeVo> children = buildTree(all, m.getId());
                    vo.setChildren(children.isEmpty() ? null : children);
                    return vo;
                })
                .collect(Collectors.toList());
    }

    @Override
    public List<Long> getRoleMenuIds(Integer roleType) {
        if (roleType == null) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<SmartRoleMenuEntity> query = Wrappers.lambdaQuery(SmartRoleMenuEntity.class)
                .eq(SmartRoleMenuEntity::getRoleType, roleType);
        return smartRoleMenuMapper.selectList(query)
                .stream()
                .map(SmartRoleMenuEntity::getMenuId)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void assignRoleMenus(Integer roleType, List<Long> menuIds) {
        // 先删除该角色的所有菜单权限
        LambdaQueryWrapper<SmartRoleMenuEntity> deleteQuery = Wrappers.lambdaQuery(SmartRoleMenuEntity.class)
                .eq(SmartRoleMenuEntity::getRoleType, roleType);
        smartRoleMenuMapper.delete(deleteQuery);

        // 重新插入新的权限
        if (menuIds != null && !menuIds.isEmpty()) {
            for (Long menuId : menuIds) {
                SmartRoleMenuEntity entity = new SmartRoleMenuEntity();
                entity.setRoleType(roleType);
                entity.setMenuId(menuId);
                smartRoleMenuMapper.insert(entity);
            }
        }
    }
}
