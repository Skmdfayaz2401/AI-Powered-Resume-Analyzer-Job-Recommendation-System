package com.careerfit.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient llmRestClient(LlmProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int timeoutMs = Math.max(5, properties.getTimeoutSeconds()) * 1000;
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(timeoutMs);

        return RestClient.builder()
            .requestFactory(factory)
            .build();
    }
}
