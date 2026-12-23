package com.acme.ems.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.security")
public record SecurityProperties(String jwtSecret, String hrUsername, String hrPassword) {
}
