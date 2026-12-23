package com.acme.ems.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** @param url a JDBC address, as hosting providers give it: jdbc:postgresql://host:port/database */
@ConfigurationProperties("app.database")
record DatabaseProperties(String url, String username, String password) {
}
