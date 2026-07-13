package com.volunteer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.metrics.buffering.BufferingApplicationStartup;

/**
 * 启动程序
 *
 * @author zhongzheng
 */

@SpringBootApplication
public class SmartAssistantBackedApplication {

    public static void main(String[] args) {
        SpringApplication application = new SpringApplication(SmartAssistantBackedApplication.class);
        application.setApplicationStartup(new BufferingApplicationStartup(2048));
        application.run(args);
        System.out.println("(♥◠‿◠)ﾉﾞ  Smart-Assistant-Backed启动成功   ლ(´ڡ`ლ)ﾞ");
    }

}
