package com.volunteer.web.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import com.volunteer.web.service.ChatLightPyService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.volunteer.web.domain.param.ChatLightParam;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * AI对话控制器 — 转发至 Python AI 服务 (port 8022)
 */
@Slf4j
@SaIgnore
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/chatLight/py")
@Api(tags = "AI对话控制器")
public class ChatLightPyController {

    @Resource
    private ChatLightPyService chatLightPyService;

    @ApiOperation("智能灯光对话（SSE 流式）")
    @PostMapping(value = "/chat", produces = "text/event-stream")
    public SseEmitter chat(@RequestBody ChatLightParam request) {
        return chatLightPyService.chat(request);
    }
}
