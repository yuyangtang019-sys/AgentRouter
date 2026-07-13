package com.volunteer.common.security.config;

import cn.dev33.satoken.exception.NotLoginException;
import cn.dev33.satoken.filter.SaServletFilter;
import cn.dev33.satoken.httpauth.basic.SaHttpBasicUtil;
import cn.dev33.satoken.interceptor.SaInterceptor;
import cn.dev33.satoken.router.SaRouter;
import cn.dev33.satoken.util.SaResult;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.volunteer.common.core.constant.HttpStatus;
import com.volunteer.common.core.exception.SseException;
import com.volunteer.common.core.utils.ServletUtils;
import com.volunteer.common.core.utils.SpringUtils;
import com.volunteer.common.security.config.properties.SecurityProperties;
import com.volunteer.common.security.handler.AllUrlHandler;
import com.volunteer.common.security.handler.SmartTokenInterceptor;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 权限安全配置
 *
 * @author zhongzheng
 */

@Slf4j
@AutoConfiguration
@EnableConfigurationProperties(SecurityProperties.class)
@RequiredArgsConstructor
public class SecurityConfig implements WebMvcConfigurer {

    private final SecurityProperties securityProperties;

    /**
     * 注册sa-token的拦截器
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {

        registry.addInterceptor(new SmartTokenInterceptor())
            .addPathPatterns("/**")
            .excludePathPatterns("/api/smartSysUser/login",
                    "/docs/api",
                    "/api/openRouter/**",
                    "/demo/**",
                    "/api/smartSysUser/register");
    }

//    /**
//     * 注册sa-token的拦截器
//     */
//    @Override
//    public void addInterceptorsClose(InterceptorRegistry registry) {
//        // 注册路由拦截器，自定义验证规则
//        registry.addInterceptor(new SaInterceptor(handler -> {
//                AllUrlHandler allUrlHandler = SpringUtils.getBean(AllUrlHandler.class);
//                // 登录验证 -- 排除多个路径
//                SaRouter
//                    // 获取所有的
//                    .match(allUrlHandler.getUrls())
//                    // 对未排除的路径进行检查
//                    .check(() -> {
//                        HttpServletRequest request = ServletUtils.getRequest();
//                        // 检查是否登录 是否有token
//                        try {
//                            StpUtil.checkLogin();
//                        } catch (NotLoginException e) {
//                            if (request.getRequestURI().contains("sse")) {
//                                throw new SseException(e.getMessage(), e.getCode());
//                            } else {
//                                throw e;
//                            }
//                        }
//
//                    });
//            })).addPathPatterns("/**")
//            // 排除不需要拦截的路径
//            .excludePathPatterns(securityProperties.getExcludes())
//            // 放行相关接口(白名单)
//            .excludePathPatterns("/wechat/api/**")
//            .excludePathPatterns("/wechat/pay/**")
//            .excludePathPatterns("/dify/ai/**")
//            .excludePathPatterns("/api/**");
//    }

    /**
     * 对 actuator 健康检查接口 做账号密码鉴权
     */
    @Bean
    public SaServletFilter getSaServletFilter() {
        String username = SpringUtils.getProperty("spring.boot.admin.client.username");
        String password = SpringUtils.getProperty("spring.boot.admin.client.password");
        return new SaServletFilter()
            .addInclude("/actuator", "/actuator/**")
            .setAuth(obj -> {
                SaHttpBasicUtil.check(username + ":" + password);
            })
            .setError(e -> SaResult.error(e.getMessage()).setCode(HttpStatus.UNAUTHORIZED));
    }

}
