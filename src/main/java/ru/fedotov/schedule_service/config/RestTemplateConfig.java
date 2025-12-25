package ru.fedotov.schedule_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Configuration
public class RestTemplateConfig {

    @Value("${services.data.timeout}")
    private int dataServiceTimeout;

    @Value("${services.report.timeout}")
    private int reportServiceTimeout;

    @Bean("dataServiceRestTemplate")
    public RestTemplate dataServiceRestTemplate(RestTemplateBuilder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(dataServiceTimeout);
        factory.setReadTimeout(dataServiceTimeout);

        return builder
                .requestFactory(() -> factory)
                .build();
    }

    @Bean("reportServiceRestTemplate")
    public RestTemplate reportServiceRestTemplate(RestTemplateBuilder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(reportServiceTimeout);
        factory.setReadTimeout(reportServiceTimeout);

        return builder
                .requestFactory(() -> factory)
                .build();
    }
}