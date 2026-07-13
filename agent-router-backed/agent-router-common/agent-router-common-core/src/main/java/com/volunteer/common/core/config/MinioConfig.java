package com.volunteer.common.core.config;

import io.minio.MinioClient;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @Author: zhongzheng
 * @Version: 1.0
 * @Remark: minio配置信息
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "spring.minio")
@Slf4j
public class MinioConfig {
    private String accessKey;

    private String secretKey;

    private String url;

    private String bucketName;

    private String site;

    @Bean
    public MinioClient minioClient(){
        return MinioClient.builder()
                .endpoint(url)
                .credentials(accessKey,secretKey)
                .build();
    }

//    @Bean
//    @ConditionalOnMissingBean({ MultipartMinioClient.class })
//    public MultipartMinioClient multipartMinioClient(MinioClient minioClient)  {
//        try {
//            Field field = minioClient.getClass().getDeclaredField("asyncClient");
//            field.setAccessible(true);
//            return new MultipartMinioClient((MinioAsyncClient) field.get(minioClient));
//        } catch (Throwable ex) {
//            log.error(ex.getMessage());
//            return null;
//        }
//    }
}
