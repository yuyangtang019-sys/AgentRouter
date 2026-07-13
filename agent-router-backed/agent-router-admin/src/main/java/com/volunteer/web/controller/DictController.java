package com.volunteer.web.controller;

import com.volunteer.common.core.domain.R;
import com.volunteer.common.core.enums.DataTypeEnum;
import com.volunteer.common.core.enums.DeviceStatusEnum;
import com.volunteer.common.core.enums.DeviceTypeEnum;
import com.volunteer.common.core.enums.KnowledgeCategoryEnum;
import com.volunteer.common.core.enums.KnowledgeTypeEnum;
import com.volunteer.common.core.enums.SmartUserStatusEnum;
import com.volunteer.common.core.enums.UserRoleEnum;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 枚举字典接口
 *
 * @author zhongzheng
 */
@RestController
@RequestMapping("/api/dict")
@Api(tags = "枚举字典接口")
public class DictController {

    /**
     * 数据类型枚举：布尔值/整数值/浮点数/字符串/枚举/JSON
     * @return
     */
    @ApiOperation("数据类型枚举列表")
    @GetMapping("/dataType")
    public R<Map<String, String>> dataType() {
        return R.ok(DataTypeEnum.getOptions());
    }

    /**
     * 设备状态枚举：0-离线 / 1-在线 / 2-故障
     * @return
     */
    @ApiOperation("设备状态枚举列表")
    @GetMapping("/deviceStatus")
    public R<Map<Integer, String>> deviceStatus() {
        return R.ok(DeviceStatusEnum.getOptions());
    }

    /**
     * 设备类型枚举：灯光设备/传感器/控制器/执行元件
     * @return
     */
    @ApiOperation("设备类型枚举列表")
    @GetMapping("/deviceType")
    public R<Map<String, String>> deviceType() {
        return R.ok(DeviceTypeEnum.getOptions());
    }

    /**
     * 知识库分类枚举：1-照明行业知识 / 2-照明行业规范 / 3-照明产品自建知识库
     * @return
     */
    @ApiOperation("知识库分类枚举列表")
    @GetMapping("/knowledgeCategory")
    public R<Map<Integer, String>> knowledgeCategory() {
        return R.ok(KnowledgeCategoryEnum.getOptions());
    }

    /**
     * 知识库类型枚举：1-规范文档 / 2-产品问答 / 3-控制规则 / 4-产品示例
     * @return
     */
    @ApiOperation("知识类型枚举列表")
    @GetMapping("/knowledgeType")
    public R<Map<Integer, String>> knowledgeType() {
        return R.ok(KnowledgeTypeEnum.getOptions());
    }

    /**
     * 用户状态枚举：0-禁用 / 1-正常
     * @return
     */
    @ApiOperation("用户状态枚举列表")
    @GetMapping("/userStatus")
    public R<Map<Integer, String>> userStatus() {
        return R.ok(SmartUserStatusEnum.getOptions());
    }

    /**
     * 用户角色枚举：0-超级管理员 / 1-管理员 / 2-普通用户
     * @return
     */
    @ApiOperation("用户角色枚举列表")
    @GetMapping("/userRole")
    public R<Map<Integer, String>> userRole() {
        return R.ok(UserRoleEnum.getOptions());
    }
}
