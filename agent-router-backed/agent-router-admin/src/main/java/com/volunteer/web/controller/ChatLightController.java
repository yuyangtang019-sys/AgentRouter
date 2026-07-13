package com.volunteer.web.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import com.volunteer.common.core.domain.R;
import com.volunteer.web.ai.tool.SmartLightConfigTool;
import com.volunteer.web.domain.entity.SmartLightConfigEntity;
import io.swagger.annotations.Api;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 已弃用-AI对话控制器
 */
@Slf4j
@SaIgnore
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/chatLight")
@Api(tags = "已弃用-AI对话控制器")
public class ChatLightController {

    private static final String CALLBACK_URL = "http://localhost:8002/callback";
    private static final int CALLBACK_CONNECT_TIMEOUT_MS = 2000;
    private static final int CALLBACK_READ_TIMEOUT_MS = 3000;
    private static final RestTemplate CALLBACK_REST_TEMPLATE = buildCallbackRestTemplate();
    private static final Pattern COMMAND_JSON_PATTERN =
            Pattern.compile("\\{\\s*\"command\"\\s*:\\s*\\{.*?\\}\\s*\\}", Pattern.DOTALL);
    private static final Pattern NUMBER_PATTERN = Pattern.compile("(\\d{1,3})");
    private static final Pattern RANGE_PATTERN = Pattern.compile("(\\d{1,3})\\s*[~\\-]\\s*(\\d{1,3})");
    private static final Pattern OPTION_PATTERN = Pattern.compile("(\\d+)\\s*[:：]\\s*([^,，;；]+)");

    private final SmartLightConfigTool smartLightConfigTool;

    @Value("${spring.ai.dashscope.api-key:}")
    private String dashScopeApiKey;

    public record ConfigNameRequest(String name) {}

    public record ConfigIdentifierRequest(String identifier) {}

    @PostMapping("/chat")
    public R<String> chat(@RequestBody Map<String, String> request) throws GraphRunnerException {
        String userMessage = request.getOrDefault("message", "");
        if (dashScopeApiKey == null || dashScopeApiKey.isBlank()) {
            return R.fail("API Key 未配置");
        }

        ToolCallback getConfigByNameTool = FunctionToolCallback.builder(
                        "get_smart_light_config",
                        (java.util.function.BiFunction<ConfigNameRequest, ToolContext, SmartLightConfigEntity>)
                                (input, context) -> smartLightConfigTool.getConfigByName(input.name()))
                .description("按名称查询 smart_light_config 配置")
                .inputType(ConfigNameRequest.class)
                .build();

        ToolCallback getConfigByIdentifierTool = FunctionToolCallback.builder(
                        "get_smart_light_config_by_id",
                        (java.util.function.BiFunction<ConfigIdentifierRequest, ToolContext, SmartLightConfigEntity>)
                                (input, context) -> smartLightConfigTool.getConfigByIdentifier(input.identifier()))
                .description("按标识符查询 smart_light_config 配置")
                .inputType(ConfigIdentifierRequest.class)
                .build();

        String configPrompt = buildConfigPrompt(smartLightConfigTool.listAllConfigs());
        String systemPrompt = """
                你是一位专业的照明行业AI专家助手，能理解用户描述的生活场景、活动和情感，并智能配置最合适的灯光方案。
                你必须优先调用工具查询 smart_light_config 的配置含义和取值范围，再给出回复。

                回复要求（严格遵守）：
                1. 先用温暖自然的语气理解并回应用户的场景或需求（1-3句），体现对用户的关心
                2. 说明你将如何为用户调整灯光及原因
                3. 在回复中嵌入一行 JSON 指令，格式严格为（不得更改键名）：
                   {"command": {"open": <值>, "bright": <值>, "mode": <值>, "color_temp": <值>}}
                4. 可在 JSON 后附加1句简短结束语

                参数取值参考（以实际工具查询结果为准）：
                - open: 1=开灯，0=关灯
                - bright: 亮度数值，参考配置范围
                - mode: 场景模式编号，参考配置选项
                - color_temp: 色温（K），暖光约2700，中性约4000，冷白约6500

                场景灯光参考（根据用户意图灵活判断）：
                - 阅读/工作/学习/专注：bright偏高(70-90)，color_temp偏高(4000-6500)
                - 观影/放松/休闲：bright偏低(20-40)，color_temp偏低(2700-3000)
                - 运动/锻炼/健身：bright中高(60-80)，color_temp中性(4000)
                - 睡眠/休息：bright极低(10-20)，color_temp最暖(2700)
                - 浪漫/约会：bright低(20-30)，color_temp暖(2700-3000)
                - 用餐/聚会：bright中等(50-70)，color_temp暖(3000-4000)

                当前配置：
                """ + configPrompt;

        DashScopeApi dashScopeApi = DashScopeApi.builder()
                .apiKey(dashScopeApiKey)
                .build();

        ChatModel chatModel = DashScopeChatModel.builder()
                .dashScopeApi(dashScopeApi)
                .defaultOptions(DashScopeChatOptions.builder()
                        .withModel(DashScopeChatModel.DEFAULT_MODEL_NAME)
                        .withTemperature(0.3)
                        .withMaxToken(1000)
                        .build())
                .build();

        ReactAgent agent = ReactAgent.builder()
                .name("light_control_agent")
                .model(chatModel)
                .systemPrompt(systemPrompt)
                .tools(getConfigByNameTool, getConfigByIdentifierTool)
                .saver(new MemorySaver())
                .build();

        RunnableConfig runnableConfig = RunnableConfig.builder()
                .threadId("light_" + System.currentTimeMillis())
                .addMetadata("user_id", "1")
                .build();

        AssistantMessage response = agent.call(userMessage, runnableConfig);
        String reply = response.getText() == null ? "" : response.getText().trim();
        String commandJson = buildCommanderJson(userMessage);

        // 若 AI 回复中已包含 command JSON，直接回传并返回
        if (reply.contains("\"command\"") && reply.contains("\"open\"")) {
            if (!sendToCallback(extractCommandJson(reply, commandJson))) {
                return R.fail("device callback failed, please retry");
            }
            return R.ok(reply);
        }
        if (reply.isEmpty()) {
            if (!sendToCallback(commandJson)) {
                return R.fail("device callback failed, please retry");
            }
            return R.ok("请告诉我你希望如何调节灯光（开关、亮度或模式）。\n" + commandJson);
        }
        // AI 回复缺少 JSON 时，追加兜底命令并回传设备
        if (!sendToCallback(commandJson)) {
            return R.fail("device callback failed, please retry");
        }
        return R.ok(reply + "\n" + commandJson);
    }

    private boolean sendToCallback(String payload) {
        try {
            Map<String, String> body = Map.of("payload", payload);
            CALLBACK_REST_TEMPLATE.postForObject(CALLBACK_URL, body, Map.class);
            log.info("回传设备成功: {}", payload);
            return true;
        } catch (Exception e) {
            log.warn("回传设备失败: {}", e.getMessage());
            return false;
        }
    }

    private static RestTemplate buildCallbackRestTemplate() {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(CALLBACK_CONNECT_TIMEOUT_MS);
        requestFactory.setReadTimeout(CALLBACK_READ_TIMEOUT_MS);
        return new RestTemplate(requestFactory);
    }

    private String extractCommandJson(String reply, String fallbackJson) {
        Matcher matcher = COMMAND_JSON_PATTERN.matcher(reply);
        if (matcher.find()) {
            return matcher.group();
        }
        return fallbackJson;
    }

    private String buildConfigPrompt(List<SmartLightConfigEntity> configList) {
        if (configList == null || configList.isEmpty()) {
            return "暂无 smart_light_config 配置";
        }
        StringBuilder builder = new StringBuilder();
        for (SmartLightConfigEntity item : configList) {
            builder.append("- 名称:").append(nullToEmpty(item.getName()))
                    .append("; 标识符:").append(nullToEmpty(item.getIdentifier()))
                    .append("; 数据类型:").append(nullToEmpty(item.getDataType()))
                    .append("; 描述:").append(nullToEmpty(item.getDescription()))
                    .append('\n');
        }
        return builder.toString();
    }

    private String buildCommanderJson(String message) {
        SmartLightConfigEntity openCfg = smartLightConfigTool.getConfigByIdentifier("open");
        SmartLightConfigEntity brightCfg = smartLightConfigTool.getConfigByIdentifier("bright");
        SmartLightConfigEntity modeCfg = smartLightConfigTool.getConfigByIdentifier("mode");
        SmartLightConfigEntity colorTempCfg = smartLightConfigTool.getConfigByIdentifier("color_temp");

        String text = message == null ? "" : message;

        int open = chooseOpen(text, openCfg);
        int bright = chooseBright(text, brightCfg);
        int mode = chooseMode(text, modeCfg);
        int colorTemp = chooseColorTemp(text, colorTempCfg);

        return "{\"command\":{\"open\":" + open + ",\"bright\":" + bright + ",\"mode\":" + mode + ",\"color_temp\":" + colorTemp + "}}";
    }

    private int chooseOpen(String text, SmartLightConfigEntity cfg) {
        Map<Integer, String> options = parseOptions(cfg);
        if (options.isEmpty()) {
            return text.contains("关") ? 0 : 1;
        }
        Integer onValue = findByLabelKeyword(options, "开");
        Integer offValue = findByLabelKeyword(options, "关");

        if ((text.contains("关灯") || text.contains("关闭")) && offValue != null) {
            return offValue;
        }
        if ((text.contains("开灯") || text.contains("打开")) && onValue != null) {
            return onValue;
        }
        return onValue != null ? onValue : options.keySet().iterator().next();
    }

    private int chooseBright(String text, SmartLightConfigEntity cfg) {
        int min = 0;
        int max = 100;
        int[] range = parseRange(cfg);
        if (range != null) {
            min = range[0];
            max = range[1];
        }
        int value = (min + max) / 2;

        Matcher matcher = NUMBER_PATTERN.matcher(text);
        if (matcher.find()) {
            value = Integer.parseInt(matcher.group(1));
        }
        if (value < min) {
            value = min;
        }
        if (value > max) {
            value = max;
        }
        return value;
    }

    private int chooseMode(String text, SmartLightConfigEntity cfg) {
        Map<Integer, String> options = parseOptions(cfg);
        if (options.isEmpty()) {
            return 1;
        }

        for (Map.Entry<Integer, String> entry : options.entrySet()) {
            if (text.contains(entry.getValue())) {
                return entry.getKey();
            }
        }

        Matcher matcher = NUMBER_PATTERN.matcher(text);
        if (matcher.find()) {
            int userValue = Integer.parseInt(matcher.group(1));
            if (options.containsKey(userValue)) {
                return userValue;
            }
        }

        Integer first = options.keySet().iterator().next();
        Integer readMode = findByLabelKeyword(options, "阅读");
        return readMode != null ? readMode : first;
    }

    private int chooseColorTemp(String text, SmartLightConfigEntity cfg) {
        int min = 2700;
        int max = 6500;
        int[] range = parseRange(cfg);
        if (range != null) {
            min = range[0];
            max = range[1];
        }
        if (text.contains("睡") || text.contains("休息") || text.contains("浪漫") || text.contains("约会")) {
            return min;
        }
        if (text.contains("电影") || text.contains("放松") || text.contains("休闲") || text.contains("用餐") || text.contains("聚会")) {
            return min + (max - min) / 4;
        }
        if (text.contains("工作") || text.contains("学习") || text.contains("阅读") || text.contains("看书") || text.contains("专注")) {
            return max;
        }
        if (text.contains("运动") || text.contains("锻炼") || text.contains("健身") || text.contains("倒立") || text.contains("跑步")) {
            return (min + max) / 2;
        }
        return (min + max) / 2;
    }

    private Map<Integer, String> parseOptions(SmartLightConfigEntity cfg) {
        Map<Integer, String> options = new HashMap<>();
        if (cfg == null) {
            return options;
        }
        String source = nullToEmpty(cfg.getDescription()) + "," + nullToEmpty(cfg.getDataType());
        Matcher matcher = OPTION_PATTERN.matcher(source);
        while (matcher.find()) {
            options.put(Integer.parseInt(matcher.group(1)), matcher.group(2).trim());
        }
        return options;
    }

    private int[] parseRange(SmartLightConfigEntity cfg) {
        if (cfg == null) {
            return null;
        }
        String source = nullToEmpty(cfg.getDescription()) + "," + nullToEmpty(cfg.getDataType());
        Matcher matcher = RANGE_PATTERN.matcher(source);
        if (!matcher.find()) {
            return null;
        }
        int min = Integer.parseInt(matcher.group(1));
        int max = Integer.parseInt(matcher.group(2));
        return min <= max ? new int[]{min, max} : new int[]{max, min};
    }

    private Integer findByLabelKeyword(Map<Integer, String> options, String keyword) {
        for (Map.Entry<Integer, String> entry : options.entrySet()) {
            if (entry.getValue().contains(keyword)) {
                return entry.getKey();
            }
        }
        return null;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
