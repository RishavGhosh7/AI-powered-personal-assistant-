package com.productivity.agent;

import com.productivity.agent.config.DotEnvLoader;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ProductivityAgentApplication {

    public static void main(String[] args) {
        DotEnvLoader.load();
        SpringApplication.run(ProductivityAgentApplication.class, args);
    }
}
