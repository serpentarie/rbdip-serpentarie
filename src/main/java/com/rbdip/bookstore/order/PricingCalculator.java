package com.rbdip.bookstore.order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class PricingCalculator {

    private static final int BULK_QUANTITY_THRESHOLD = 10;
    private static final BigDecimal BULK_DISCOUNT_FACTOR = new BigDecimal("0.95");

    private static final BigDecimal LARGE_ORDER_THRESHOLD = new BigDecimal("1000");
    private static final BigDecimal LARGE_ORDER_DISCOUNT_FACTOR = new BigDecimal("0.98");

    private static final int MONEY_SCALE = 2;

    public record LineItem(BigDecimal price, int quantity) {
    }

    public BigDecimal calculateOrderTotal(List<LineItem> items, String customerType, String couponCode) {
        BigDecimal subtotal = items.stream()
                .map(PricingCalculator::lineTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal afterCustomerDiscount = CustomerType.fromCode(customerType).applyDiscount(subtotal);
        BigDecimal afterCoupon = Coupon.fromCode(couponCode).apply(afterCustomerDiscount).max(BigDecimal.ZERO);
        return applyLargeOrderDiscount(afterCoupon).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal lineTotal(LineItem item) {
        BigDecimal total = item.price().multiply(BigDecimal.valueOf(item.quantity()));
        return item.quantity() > BULK_QUANTITY_THRESHOLD ? total.multiply(BULK_DISCOUNT_FACTOR) : total;
    }

    private static BigDecimal applyLargeOrderDiscount(BigDecimal total) {
        return total.compareTo(LARGE_ORDER_THRESHOLD) > 0 ? total.multiply(LARGE_ORDER_DISCOUNT_FACTOR) : total;
    }
}
