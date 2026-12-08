package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class OrderRequestValidatorTest {

    private static final List<CreateOrderRequest.Item> ONE_ITEM = List.of(new CreateOrderRequest.Item(1L, 1));

    private final OrderRequestValidator validator = new OrderRequestValidator();

    private static CreateOrderRequest request(String name, String address, List<CreateOrderRequest.Item> items) {
        return new CreateOrderRequest(name, address, null, "regular", null, items);
    }

    @Test
    void acceptsCompleteRequest() {
        assertThatCode(() -> validator.validate(request("Ivan Petrov", "Moscow", ONE_ITEM))).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void requiresCustomerName(String name) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> validator.validate(request(name, "Moscow", ONE_ITEM)))
                .withMessage("customerFullName is required");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void requiresCustomerAddress(String address) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> validator.validate(request("Ivan Petrov", address, ONE_ITEM)))
                .withMessage("customerAddress is required");
    }

    @ParameterizedTest
    @NullAndEmptySource
    void requiresAtLeastOneItem(List<CreateOrderRequest.Item> items) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> validator.validate(request("Ivan Petrov", "Moscow", items)))
                .withMessage("order must contain at least one item");
    }

    @Test
    void missingQuantityDefaultsToOne() {
        assertThat(validator.validQuantity(new CreateOrderRequest.Item(1L, null))).isEqualTo(1);
    }

    @Test
    void keepsPositiveQuantity() {
        assertThat(validator.validQuantity(new CreateOrderRequest.Item(1L, 3))).isEqualTo(3);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void rejectsNonPositiveQuantity(int quantity) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> validator.validQuantity(new CreateOrderRequest.Item(1L, quantity)))
                .withMessage("quantity must be positive");
    }
}
