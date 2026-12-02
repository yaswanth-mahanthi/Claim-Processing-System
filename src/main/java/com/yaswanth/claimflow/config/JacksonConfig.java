package com.yaswanth.claimflow.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

@Configuration
public class JacksonConfig {

    @Bean
    JavaTimeModule javaTimeModule() {
        return new JavaTimeModule();
    }
}
