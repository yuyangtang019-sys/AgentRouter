package com.volunteer.web.domain.param;

import lombok.Data;

/**
 * AI 对话请求参数
 */
@Data
public class ChatLightParam {
    /** 用户消息内容 */
    private String message;
    /** 知识库条目 ID，不传则不使用知识库 */
    private Integer knowledgeId;
    /** 是否过滤换行符(目前给OpenRouter调用传true) */
    private Boolean filterBreaks = false;
    /** 设备Id(目前给OpenRouter调用必传) */
    private String deviceId;
}
