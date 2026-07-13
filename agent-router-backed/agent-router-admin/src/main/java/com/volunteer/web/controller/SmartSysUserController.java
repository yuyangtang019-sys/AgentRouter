package com.volunteer.web.controller;

import cn.dev33.satoken.secure.BCrypt;
import cn.hutool.core.util.RandomUtil;
import com.volunteer.common.core.domain.R;
import com.volunteer.common.core.enums.DeletedEnum;
import com.volunteer.common.core.enums.SmartUserStatusEnum;
import com.volunteer.common.core.enums.UserRoleEnum;
import com.volunteer.common.redis.utils.RedisUtils;
import com.volunteer.common.security.handler.SmartTokenInterceptor;
import com.volunteer.web.domain.dto.SmartSysUserLoginDto;
import com.volunteer.web.domain.dto.SmartSysUserRegisterDto;
import com.volunteer.web.domain.entity.SmartSysUserEntity;
import com.volunteer.web.domain.param.SmartSysUserLoginParam;
import com.volunteer.web.domain.param.SmartSysUserRegisterParam;
import com.volunteer.web.service.SmartSysUserService;
import com.volunteer.web.util.PageParams;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiResponse;
import io.swagger.annotations.ApiResponses;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static com.volunteer.common.core.enums.DeletedEnum.NOT_DELETE;
import static com.volunteer.common.core.enums.NumPrefixesEnum.USER_PREFIX;

/**
 * 智能系统用户表
 *
 * @author zhongzheng
 * @since 2026-04-02 17:07:44
 */
@RestController
@RequestMapping("/api/smartSysUser")
@Api(tags = "智能系统用户表控制器")
public class SmartSysUserController {

    @Autowired
    private SmartSysUserService smartSysUserService;

    /**
     * 用户注册
     * @param param
     * @return
     */
    @ApiOperation(value = "用户注册")
    @PostMapping("/register")
    public R<SmartSysUserRegisterDto> register(@RequestBody SmartSysUserRegisterParam param) {
        if (param == null || param.getUsername() == null || param.getPassword() == null) {
            return R.fail("用户名和密码不能为空");
        }
        if (smartSysUserService.findByUsername(param.getUsername()) != null) {
            return R.fail("用户名已存在");
        }

        SmartSysUserEntity entity = new SmartSysUserEntity();
        // userId生成逻辑
        String userId = USER_PREFIX.getCode() + RandomUtil.randomNumbers(10);
        BeanUtils.copyProperties(param, entity);
        entity.setRole(UserRoleEnum.USER.getCode());
        entity.setUserId(userId);
        entity.setPassword(BCrypt.hashpw(param.getPassword()));
        entity.setStatus(SmartUserStatusEnum.ENABLED.getCode());
        entity.setDeleted(NOT_DELETE.getCode());
        entity.setCreateTime(LocalDateTime.now());
        entity.setUpdateTime(LocalDateTime.now());

        boolean success = smartSysUserService.add(entity);
        if (!success) {
            return R.fail("注册失败");
        }

        SmartSysUserRegisterDto dto = new SmartSysUserRegisterDto();
        dto.setUserId(entity.getUserId());
        dto.setUsername(entity.getUsername());
        return R.ok(dto);
    }

    /**
     * 用户登录
     * @param param
     * @return
     */
    @ApiOperation(value = "用户登录")
    @PostMapping("/login")
    public R<SmartSysUserLoginDto> login(@RequestBody SmartSysUserLoginParam param) {
        if (param == null || param.getUsername() == null || param.getPassword() == null) {
            return R.fail("用户名和密码不能为空");
        }

        SmartSysUserEntity user = smartSysUserService.findByUsername(param.getUsername());
        if (user == null || user.getPassword() == null || !BCrypt.checkpw(param.getPassword(), user.getPassword())) {
            return R.fail("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus().equals(SmartUserStatusEnum.DISABLED.getCode())) {
            return R.fail("用户已被禁用");
        }

        String token = UUID.randomUUID().toString().replace("-", "");
        RedisUtils.setCacheObject(
                SmartTokenInterceptor.TOKEN_CACHE_PREFIX + token,
                user.getUserId(),
                Duration.ofHours(24)
        );

        user.setLastLoginTime(LocalDateTime.now());
        smartSysUserService.update(user);

        SmartSysUserLoginDto dto = new SmartSysUserLoginDto();
        dto.setUserId(user.getUserId());
        dto.setRole(user.getRole());
        dto.setUsername(user.getUsername());
        dto.setNickname(user.getNickname());
        dto.setToken(token);
        dto.setExpireIn(24 * 60 * 60L);
        return R.ok(dto);
    }

    /**
     * 分页查询
     */
    @ApiOperation(value = "分页查询",notes = "分页查询",produces = "application/json")
    @ApiResponses({@ApiResponse(code = 200, message = "查询成功")})
    @PostMapping("/findPage")
    public R<Page<SmartSysUserEntity>> findPage(@RequestBody PageParams<SmartSysUserEntity> params) {
        Page<SmartSysUserEntity> result = smartSysUserService.findPage(params);
        return R.ok(result);
    }

    /**
     * 列表查询
     */
    @ApiOperation(value = "列表查询",notes = "列表查询",produces = "application/json")
    @ApiResponses({@ApiResponse(code = 200, message = "查询成功")})
    @PostMapping("/findList")
    public R<List<SmartSysUserEntity>> findList(@RequestBody SmartSysUserEntity params) {
        List<SmartSysUserEntity> result = smartSysUserService.findList(params);
        return R.ok(result);
    }

    /**
     * 查询
     */
    @ApiOperation(value = "查询", notes = "查询详情")
    @ApiResponses({@ApiResponse(code = 200, message = "查询成功")})
    @GetMapping("/findById")
    public R<SmartSysUserEntity> findById(@RequestParam("id") Long id) {
        SmartSysUserEntity smartSysUser = smartSysUserService.findById(id);
        return R.ok(smartSysUser);
    }

    /**
     * 新增
     */
    @ApiOperation(value = "新增", notes = "新增数据")
    @ApiResponses({@ApiResponse(code = 200, message = "操作成功")})
    @PostMapping("/add")
    public R<Boolean> add(@RequestBody SmartSysUserEntity smartSysUser) {
        if (smartSysUser == null || smartSysUser.getUsername() == null || smartSysUser.getPassword() == null) {
            return R.fail("用户名和密码不能为空");
        }
        if (smartSysUserService.findByUsername(smartSysUser.getUsername()) != null) {
            return R.fail("用户名已存在");
        }

        // userId生成逻辑
        String userId = USER_PREFIX.getCode() + RandomUtil.randomNumbers(10);
        smartSysUser.setUserId(userId);
        smartSysUser.setPassword(BCrypt.hashpw(smartSysUser.getPassword()));
        boolean result = smartSysUserService.add(smartSysUser);
        return R.ok(result);
    }

    /**
     * 批量新增
     */
    @ApiOperation(value = "批量新增", notes = "批量新增数据")
    @ApiResponses({@ApiResponse(code = 200, message = "操作成功")})
    @PostMapping("/insertBatch")
    public R<Boolean> insertBatch(@RequestBody List<SmartSysUserEntity> smartSysUserList) {
        smartSysUserService.insertBatch(smartSysUserList);
        return R.ok(true);
    }

    /**
     * 修改
     */
    @ApiOperation(value = "修改", notes = "修改数据")
    @ApiResponses({@ApiResponse(code = 200, message = "操作成功")})
    @PutMapping("/update")
    public R<Boolean> update(@RequestBody SmartSysUserEntity smartSysUser) {
        boolean result = smartSysUserService.update(smartSysUser);
        return R.ok(result);
    }

    /**
     * 批量修改
     */
    @ApiOperation(value = "批量修改", notes = "批量修改数据")
    @ApiResponses({@ApiResponse(code = 200, message = "操作成功")})
    @PutMapping("/updateBatch")
    public R<Boolean> updateBatch(@RequestBody List<SmartSysUserEntity> smartSysUserList) {
        smartSysUserService.updateBatch(smartSysUserList);
        return R.ok(true);
    }

}
