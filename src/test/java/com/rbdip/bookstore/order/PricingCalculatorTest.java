package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.order.PricingCalculator.LineItem;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

/** ЛР2: характеризационные тесты PricingCalculator. */
class PricingCalculatorTest {

    private final PricingCalculator calculator = new PricingCalculator();

    private BigDecimal total(String customerType, String coupon, LineItem... items) {
        return calculator.calculateOrderTotal(List.of(items), customerType, coupon);
    }

    private static LineItem item(String price, int quantity) {
        return new LineItem(new BigDecimal(price), quantity);
    }

    @Test
    void emptyOrderCostsZero() {
        assertThat(total("regular", null)).isEqualByComparingTo("0.00");
    }

    @Test
    void sumsAllLines() {
        assertThat(total("regular", null, item("10.00", 2), item("7.50", 3))).isEqualByComparingTo("42.50");
    }

    @Test
    void resultIsRoundedHalfUpToCents() {
        assertThat(total("regular", null, item("10.005", 1))).isEqualByComparingTo("10.01");
        assertThat(total("regular", null, item("10.004", 1))).isEqualByComparingTo("10.00");
        assertThat(total("regular", null, item("10.004", 1)).scale()).isEqualTo(2);
    }

    @Nested
    class BulkLineDiscount {

        @Test
        void quantityOfTenHasNoDiscount() {
            assertThat(total("regular", null, item("10.00", 10))).isEqualByComparingTo("100.00");
        }

        @Test
        void quantityAboveTenGetsFivePercentOff() {
            assertThat(total("regular", null, item("10.00", 11))).isEqualByComparingTo("104.50");
        }

        @Test
        void discountAppliesPerLineNotPerOrder() {
            assertThat(total("regular", null, item("10.00", 6), item("10.00", 6))).isEqualByComparingTo("120.00");
            assertThat(total("regular", null, item("10.00", 2), item("5.00", 11))).isEqualByComparingTo("72.25");
        }
    }

    @Nested
    class CustomerTypeDiscount {

        @ParameterizedTest
        @CsvSource({"regular, 100.00", "vip, 90.00", "wholesale, 85.00"})
        void appliesDiscountByCustomerType(String customerType, String expected) {
            assertThat(total(customerType, null, item("100.00", 1))).isEqualByComparingTo(expected);
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "gold", "VIP", "Wholesale"})
        void unknownOrMissingTypeIsTreatedAsRegular(String customerType) {
            assertThat(total(customerType, null, item("100.00", 1))).isEqualByComparingTo("100.00");
        }
    }

    @Nested
    class Coupons {

        @Test
        void save10SubtractsTenFromTotal() {
            assertThat(total("regular", "SAVE10", item("100.00", 1))).isEqualByComparingTo("90.00");
        }

        @Test
        void save20PercentTakesTwentyPercentOff() {
            assertThat(total("regular", "SAVE20PERCENT", item("100.00", 1))).isEqualByComparingTo("80.00");
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "save10", "SAVE5", "NONE"})
        void unknownCouponGivesNoDiscount(String coupon) {
            assertThat(total("regular", coupon, item("100.00", 1))).isEqualByComparingTo("100.00");
        }

        @Test
        void couponIsAppliedAfterCustomerDiscount() {
            assertThat(total("vip", "SAVE10", item("100.00", 1))).isEqualByComparingTo("80.00");
            assertThat(total("wholesale", "SAVE20PERCENT", item("100.00", 1))).isEqualByComparingTo("68.00");
        }
    }

    @Nested
    class NegativeTotal {

        @Test
        void totalNeverGoesBelowZero() {
            assertThat(total("regular", "SAVE10", item("5.00", 1))).isEqualByComparingTo("0.00");
            assertThat(total("vip", "SAVE10", item("5.00", 1))).isEqualByComparingTo("0.00");
        }

        @Test
        void totalOfExactlyCouponAmountBecomesZero() {
            assertThat(total("regular", "SAVE10", item("10.00", 1))).isEqualByComparingTo("0.00");
        }

        @Test
        void totalJustAboveCouponAmountStaysPositive() {
            assertThat(total("regular", "SAVE10", item("10.01", 1))).isEqualByComparingTo("0.01");
        }
    }

    @Nested
    class LargeOrderDiscount {

        @Test
        void totalOfExactlyThousandHasNoDiscount() {
            assertThat(total("regular", null, item("1000.00", 1))).isEqualByComparingTo("1000.00");
        }

        @Test
        void totalAboveThousandGetsTwoPercentOff() {
            assertThat(total("regular", null, item("1000.01", 1))).isEqualByComparingTo("980.01");
            assertThat(total("regular", null, item("1000.00", 2))).isEqualByComparingTo("1960.00");
        }

        @Test
        void thresholdIsCheckedAfterCoupon() {
            assertThat(total("regular", "SAVE10", item("1005.00", 1))).isEqualByComparingTo("995.00");
        }

        @Test
        void thresholdIsCheckedAfterCustomerDiscount() {
            assertThat(total("vip", null, item("1100.00", 1))).isEqualByComparingTo("990.00");
        }
    }

    @Test
    void appliesAllRulesInOrder() {
        assertThat(total("vip", "SAVE10", item("100.00", 12))).isEqualByComparingTo("995.68");
    }
}
