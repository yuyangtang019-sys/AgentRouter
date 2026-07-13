package com.volunteer.web.service.impl;

import cn.dev33.satoken.annotation.SaIgnore;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.volunteer.common.core.exception.ServiceException;
import com.volunteer.common.core.utils.StringUtils;
import com.volunteer.web.domain.entity.SmartDeviceInfoEntity;
import com.volunteer.web.domain.param.ChatLightParam;
import com.volunteer.web.service.ChatLightPyService;
import com.volunteer.web.service.SmartDeviceInfoService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static com.volunteer.common.core.enums.DeletedEnum.NOT_DELETE;

@SaIgnore
@Service
@Slf4j
public class ChatLightPyServiceImpl implements ChatLightPyService {

    private static final String PYTHON_AI_URL = "http://localhost:8022/api/chatLight/chat";

    @Resource
    private RestTemplate restTemplate;

    @Resource
    private SmartDeviceInfoService smartDeviceInfoService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public SseEmitter chat(ChatLightParam request) {
        // OpenRouter调用方逻辑验证，必传设备id验证
        if (StringUtils.isNotBlank(request.getDeviceId())) {
            boolean exists = smartDeviceInfoService.lambdaQuery()
                    .eq(SmartDeviceInfoEntity::getDeviceId, request.getDeviceId())
                    .eq(SmartDeviceInfoEntity::getDeleted, NOT_DELETE.getCode())
                    .exists();
            if (!exists) {
                SseEmitter emitter = new SseEmitter(0L);
                try {
                    emitter.send(SseEmitter.event().data("当前设备未绑定"));
                    emitter.complete();
                } catch (Exception e) {
                    emitter.completeWithError(e);
                }
                return emitter;
            }
        }
        SseEmitter emitter = new SseEmitter(180_000L);

        new Thread(() -> {
            try {
                byte[] body = objectMapper.writeValueAsBytes(request);
                restTemplate.execute(PYTHON_AI_URL, HttpMethod.POST,
                    req -> {
                        req.getHeaders().setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
                        req.getBody().write(body);
                    },
                    (ClientHttpResponse resp) -> {
                        try (BufferedReader reader = new BufferedReader(
                                new InputStreamReader(resp.getBody(), StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = reader.readLine()) != null) {
                                if (line.startsWith("data:")) {
                                    String data;
                                    String raw = line.substring(5);
                                    if (raw.startsWith(" ")) {
                                        // 仅去掉 SSE "data: " 的分隔空格，保留真实 token 空格
                                        raw = raw.substring(1);
                                    }
                                    if (Boolean.TRUE.equals(request.getFilterBreaks())) {
                                        data = raw.replace("\\n", "").replace("\n", "");
                                    } else {
                                        data = raw;
                                    }
                                    if (data.isEmpty()) {
                                        continue;
                                    }
                                    log.debug("[SSE] received chunk, length={}", data.length());
                                    emitter.send(SseEmitter.event().data(data));
                                }
                            }
                        }
                        emitter.complete();
                        return null;
                    });
            } catch (Exception e) {
                log.error("调用 Python AI 服务失败", e);
                emitter.completeWithError(e);
            }
        }).start();

        return emitter;
    }
}
