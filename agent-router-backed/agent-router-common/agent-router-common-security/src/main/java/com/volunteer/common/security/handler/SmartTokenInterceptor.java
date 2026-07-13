package com.volunteer.common.security.handler;

import com.volunteer.common.core.constant.HttpStatus;
import com.volunteer.common.core.utils.ServletUtils;
import com.volunteer.common.core.utils.StringUtils;
import com.volunteer.common.json.utils.JsonUtils;
import com.volunteer.common.redis.utils.RedisUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.servlet.HandlerInterceptor;

import java.time.Duration;

@Slf4j
public class SmartTokenInterceptor implements HandlerInterceptor {

    public static final String TOKEN_HEADER = "Authorization";
    public static final String TOKEN_PREFIX = "Bearer ";
    public static final String TOKEN_CACHE_PREFIX = "smart:sys:user:token:";
    public static final Duration TOKEN_TTL = Duration.ofHours(24);

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String token = request.getHeader(TOKEN_HEADER);
        if (StringUtils.isBlank(token) || !StringUtils.startsWithIgnoreCase(token, TOKEN_PREFIX)) {
            writeUnauthorized(response, "token不能为空");
            return false;
        }
        token = token.substring(TOKEN_PREFIX.length());
        String cacheKey = TOKEN_CACHE_PREFIX + token;
        String userId = RedisUtils.getCacheObject(cacheKey);
        if (userId == null) {
            writeUnauthorized(response, "token已失效");
            return false;
        }
        RedisUtils.expire(cacheKey, TOKEN_TTL);
        request.setAttribute("smartUserId", userId);
        return true;
    }

    private void writeUnauthorized(HttpServletResponse response, String message) {
        response.setStatus(HttpStatus.UNAUTHORIZED);
        ServletUtils.renderString(response, JsonUtils.toJsonString(com.volunteer.common.core.domain.R.fail(HttpStatus.UNAUTHORIZED, message)));
    }
}
