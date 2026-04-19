package com.yj105785.aiqa;

import com.yj105785.aiqa.config.AiqaProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AiqaProperties.class)
public class AiqaApplication {

    public static void main(String[] args) {
        SpringApplication.run(AiqaApplication.class, args);
    }
}
