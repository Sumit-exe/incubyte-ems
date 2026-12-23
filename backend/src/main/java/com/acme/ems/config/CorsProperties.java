package com.acme.ems.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.cors")
record CorsProperties(List<String> allowedOrigins) {
}
