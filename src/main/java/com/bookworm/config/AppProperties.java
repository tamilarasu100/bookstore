package com.bookworm.config;

import java.math.BigDecimal;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "bookworm")
public record AppProperties(
        BigDecimal taxRate,
        BigDecimal deliveryCharge,
        BigDecimal freeDeliveryThreshold,
        int deliveryDays) {
}
