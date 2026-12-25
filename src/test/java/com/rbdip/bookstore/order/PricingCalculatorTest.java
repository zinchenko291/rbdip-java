package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.order.PricingCalculator.LineItem;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PricingCalculatorTest {

    private final PricingCalculator calculator = new PricingCalculator();

    @ParameterizedTest(name = "{0} × {1}, customer={2}, coupon={3} → {4}")
    @CsvSource({
            "10.00,   10, regular,   ,              100.00",
            "10.00,   11, regular,   ,              104.50",
            "100.00,   1, vip,       ,               90.00",
            "100.00,   1, wholesale, ,               85.00",
            "100.00,   1, VIP,       save10,        100.00",
            "100.00,   1, ,          SAVE10,         90.00",
            "100.00,   1, ,          SAVE20PERCENT,  80.00",
            "9.99,     1, ,          SAVE10,          0.00",
            "10.00,    1, ,          SAVE10,          0.00",
            "10.00,    0, ,          ,                0.00",
            "10.00,   -1, ,          ,                0.00",
            "-5.00,    1, ,          ,                0.00",
            "1000.00,  1, ,          ,             1000.00",
            "1000.01,  1, ,          ,              980.01",
            "1010.00,  1, ,          SAVE10,       1000.00",
            "100.00,   1, vip,       SAVE10,         80.00",
            "100.00,  11, wholesale, SAVE20PERCENT, 710.60",
            "0.05,     1, vip,       ,                0.05"
    })
    void calculatesSingleLineTotal(BigDecimal price, int quantity, String customerType,
                                   String couponCode, BigDecimal expected) {
        BigDecimal total = calculator.calculateOrderTotal(
                List.of(new LineItem(price, quantity)), customerType, couponCode);

        assertThat(total).isEqualTo(expected);
    }

    @Test
    void appliesBulkDiscountPerLineAndFixedCouponOncePerOrder() {
        List<LineItem> items = List.of(
                new LineItem(new BigDecimal("10.00"), 11),
                new LineItem(new BigDecimal("5.00"), 10));

        assertThat(calculator.calculateOrderTotal(items, "vip", "SAVE10")).isEqualTo(new BigDecimal("129.05"));
    }

    @Test
    void roundsOnlyAfterAddingAllLines() {
        LineItem item = new LineItem(new BigDecimal("0.10"), 11);

        assertThat(calculator.calculateOrderTotal(List.of(item, item), null, null)).isEqualTo(new BigDecimal("2.09"));
    }

    @Test
    void emptyOrderCostsZero() {
        assertThat(calculator.calculateOrderTotal(List.of(), null, null)).isEqualTo(new BigDecimal("0.00"));
    }
}
