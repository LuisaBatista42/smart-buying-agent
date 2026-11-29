package com.smartbuying;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SmartBuyingAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartBuyingAgentApplication.class, args);
    }
}