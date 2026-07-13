package com.volunteer.web.ai.tool;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.stereotype.Component;

import java.util.function.BiFunction;

/**
 * 天气查询工具
 */
@Component
public class WeatherForLocationTool implements BiFunction<WeatherForLocationTool.Request, ToolContext, String> {

    public record Request(String city) {}

    @Override
    public String apply(Request request, ToolContext toolContext) {
        return "总是阳光明媚" + request.city() + "!";
    }
}
