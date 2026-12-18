package com.cleango.admin.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** The main administrator account created on the first start. */
@ConfigurationProperties("cleango.admin")
public record AdminProperties(String email, String phone, String password) {
}
