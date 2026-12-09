package com.cwa.freshdocs.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

@Configuration(proxyBeanMethods = false)
public class DecodoConfig {

    @Bean
    RestClient decodoRestClient(RestClient.Builder builder, DecodoProperties properties) {
        return builder
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeaders(headers -> {
                    if (properties.hasApiKey()) {
                        headers.setBearerAuth(properties.apiKey());
                    }
                })
                .build();
    }
}
