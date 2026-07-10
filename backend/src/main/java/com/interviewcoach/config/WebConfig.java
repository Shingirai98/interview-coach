package com.interviewcoach.config;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.filter.ShallowEtagHeaderFilter;

@Configuration
public class WebConfig {

    /**
     * ETag support for lesson content (§3 performance requirements): the
     * filter hashes the response body, sets the ETag header, and answers
     * 304 Not Modified when the client sends a matching If-None-Match.
     */
    @Bean
    public FilterRegistrationBean<ShallowEtagHeaderFilter> etagFilter() {
        var registration = new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
        registration.addUrlPatterns("/api/lessons/*", "/api/lessons", "/api/modules");
        return registration;
    }
}
