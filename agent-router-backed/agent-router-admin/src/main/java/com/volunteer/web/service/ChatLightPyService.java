package com.volunteer.web.service;

import com.volunteer.web.domain.param.ChatLightParam;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface ChatLightPyService {

    SseEmitter chat(ChatLightParam request);

}
