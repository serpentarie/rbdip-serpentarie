package com.rbdip.bookstore.order;

import java.math.BigDecimal;

enum CustomerType {
    REGULAR("regular", BigDecimal.ONE),
    VIP("vip", new BigDecimal("0.9")),
    WHOLESALE("wholesale", new BigDecimal("0.85"));

    private final String code;
    private final BigDecimal discountFactor;

    CustomerType(String code, BigDecimal discountFactor) {
        this.code = code;
        this.discountFactor = discountFactor;
    }

    static CustomerType fromCode(String code) {
        for (CustomerType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return REGULAR;
    }

    BigDecimal applyDiscount(BigDecimal amount) {
        return amount.multiply(discountFactor);
    }
}
