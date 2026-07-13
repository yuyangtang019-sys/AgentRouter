package com.volunteer.web.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import com.alibaba.cloud.ai.dashscope.api.DashScopeApi;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatModel;
import com.alibaba.cloud.ai.dashscope.chat.DashScopeChatOptions;
import com.alibaba.cloud.ai.graph.RunnableConfig;
import com.alibaba.cloud.ai.graph.agent.ReactAgent;
import com.alibaba.cloud.ai.graph.checkpoint.savers.MemorySaver;
import com.alibaba.cloud.ai.graph.exception.GraphRunnerException;
import java.util.function.BiFunction;

import com.volunteer.web.ai.pojo.ResponseFormat;
import com.volunteer.web.ai.tool.UserLocationTool;
import com.volunteer.web.ai.tool.WeatherForLocationTool;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@SaIgnore
@RestController
@RequestMapping("/aidemo")
public class SpringAiAlibabaDemo {
    @Value("${spring.ai.dashscope.api-key:}")
    private String dashScopeApiKey;

    /**
     * 测试
     */
    @GetMapping("/test")
    public String test() throws GraphRunnerException {
        if (dashScopeApiKey == null || dashScopeApiKey.isBlank()) {
            return "API Key 未配置";
        }
        // 初始化 ChatModel
        DashScopeApi dashScopeApi = DashScopeApi.builder()
                .apiKey(dashScopeApiKey)
                .build();

        ChatModel chatModel = DashScopeChatModel.builder()
                .dashScopeApi(dashScopeApi)
                .build();

        // 定义天气查询工具（参数需为 JSON 对象）
        record WeatherRequest(String city) {}

        class WeatherTool implements BiFunction<WeatherRequest, ToolContext, String> {
            @Override
            public String apply(WeatherRequest request, ToolContext toolContext) {
                return "总是阳光明媚" + request.city() + "!";
            }
        }

        ToolCallback weatherTool = FunctionToolCallback.builder("get_weather", new WeatherTool())
                .description("获取给定城市的天气")
                .inputType(WeatherRequest.class)
                .build();

        // 创建 agent
        ReactAgent agent = ReactAgent.builder()
                .name("weather_agent")
                .model(chatModel)
                .tools(weatherTool)
                .systemPrompt("你是个乐于助人的助手")
                .saver(new MemorySaver())
                .build();

        // 运行 agent
        AssistantMessage response = agent.call("旧金山的天气如何?");
        return response.getText();
    }

    /**
     * 测试
     */
    @GetMapping("/testAgent")
    public String testAgent() throws GraphRunnerException {
        if (dashScopeApiKey == null || dashScopeApiKey.isBlank()) {
            return "API Key 未配置";
        }
        String SYSTEM_PROMPT = """
                你是一位擅长说双关语的天气预报专家。
                    您可以使用两个工具：
                    - get_weather_for_location：使用此函数获取特定位置的天气情况
                    - get_user_location：使用此函数获取用户的位置信息
                    如果用户询问天气，请确保你知道其所在位置。
                    如果你能从问题中判断出他们指的是他们所在的任何地方，那么就使用get_user_location工具来查找他们的位置。
            """;
        // 创建工具回调
        ToolCallback getWeatherTool = FunctionToolCallback
                .builder("get_weather_for_location", new WeatherForLocationTool())
                .description("获取某个城市的天气")
                .inputType(WeatherForLocationTool.Request.class)
                .build();

        ToolCallback getUserLocationTool = FunctionToolCallback
                .builder("get_user_location", new UserLocationTool())
                .description("根据用户ID获取用户位置")
                .inputType(UserLocationTool.Request.class)
                .build();

        DashScopeApi dashScopeApi = DashScopeApi.builder()
                .apiKey(dashScopeApiKey)
                .build();

        ChatModel chatModel = DashScopeChatModel.builder()
                .dashScopeApi(dashScopeApi)
                .defaultOptions(DashScopeChatOptions.builder()
                        // Note: model must be set when use options build.
                        .withModel(DashScopeChatModel.DEFAULT_MODEL_NAME)
                        .withTemperature(0.5)
                        .withMaxToken(1000)
                        .build())
                .build();

        // 创建 agent
        ReactAgent agent = ReactAgent.builder()
                .name("weather_pun_agent")
                .model(chatModel)
                .systemPrompt(SYSTEM_PROMPT)
                .tools(getUserLocationTool, getWeatherTool)
                .outputType(ResponseFormat.class)
                .saver(new MemorySaver())
                .build();

        // threadId 是给定对话的唯一标识符
        RunnableConfig runnableConfig = RunnableConfig.builder().threadId("threadId").addMetadata("user_id", "1").build();

        // 第一次调用
        AssistantMessage response = agent.call("外面的天气怎么样？", runnableConfig);
        String r1 = response.getText();

        // 注意我们可以使用相同的 threadId 继续对话
        response = agent.call("谢谢你！", runnableConfig);
        String r2 = response.getText();
        return "第一次提问：外面的天气怎么样<br/>" +
                "第一次回复：" + r1 + "<br/><br/>" +
                "第二次提问：谢谢你！<br/>" +
                "第二次回复：" + r2;
    }
}
