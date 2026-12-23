package com.bookworm.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Flat-amount discount coupon. */
@Entity
@Getter
@Setter
@NoArgsConstructor
public class Coupon {

    @Id
    private String code;

    private BigDecimal discountAmount;
    private BigDecimal minOrderAmount;
    private boolean active = true;

    public Coupon(String code, BigDecimal discountAmount, BigDecimal minOrderAmount) {
        this.code = code;
        this.discountAmount = discountAmount;
        this.minOrderAmount = minOrderAmount;
    }
}
