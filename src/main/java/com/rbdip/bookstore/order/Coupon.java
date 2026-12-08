package com.rbdip.bookstore.order;

import java.math.BigDecimal;

enum Coupon {
    NONE {
        @Override
        BigDecimal apply(BigDecimal amount) {
            return amount;
        }
    },
    SAVE10 {
        @Override
        BigDecimal apply(BigDecimal amount) {
            return amount.subtract(BigDecimal.TEN);
        }
    },
    SAVE20PERCENT {
        @Override
        BigDecimal apply(BigDecimal amount) {
            return amount.multiply(new BigDecimal("0.8"));
        }
    };

    static Coupon fromCode(String code) {
        for (Coupon coupon : values()) {
            if (coupon.name().equals(code)) {
                return coupon;
            }
        }
        return NONE;
    }

    abstract BigDecimal apply(BigDecimal amount);
}
