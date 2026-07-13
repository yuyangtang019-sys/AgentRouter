package com.volunteer.web.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.volunteer.common.core.domain.R;
import com.volunteer.web.domain.entity.SmartDeviceInfoEntity;
import com.volunteer.web.domain.param.ChatLightParam;
import com.volunteer.web.domain.param.OpenRouterDeviceInfoParam;
import com.volunteer.web.service.ChatLightPyService;
import com.volunteer.web.service.SmartDeviceInfoService;
import com.volunteer.web.util.PageParams;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

/**
 * OpenRouterApi接口
 *
 * @author zhongzheng
 */
@RestController
@RequestMapping("/api/openRouter")
@Api(tags = "OpenRouterApi接口")
public class SmartOpenRouterApiController {

    @Autowired
    private SmartDeviceInfoService smartDeviceInfoService;

    @Autowired
    private ChatLightPyService chatLightPyService;

    /**
     * 新增绑定设备
     *
     * @param param
     * @return
     */
    @PostMapping("/openRouterBind")
    public R<Boolean> openRouterBind(@RequestBody OpenRouterDeviceInfoParam param) {
        boolean result = smartDeviceInfoService.openRouterBind(param);
        return R.ok(result);
    }

    /**
     * AgentRouter AI对话
     *
     * @param
     * @return
     */
    @ApiOperation("AgentRouter AI对话")
    @PostMapping(value = "/chat", produces = "text/event-stream")
    public SseEmitter chat(@RequestBody ChatLightParam request) {
        request.setFilterBreaks(true);
        return chatLightPyService.chat(request);
    }

    /**
     * 根据设备ID逻辑删除设备
     */
    @GetMapping("/device/delete")
    public R<Boolean> deleteDevice(@RequestParam String deviceId) {
        return R.ok(smartDeviceInfoService.deleteByDeviceId(deviceId));
    }

}
