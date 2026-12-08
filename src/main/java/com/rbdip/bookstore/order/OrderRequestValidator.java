package com.rbdip.bookstore.order;

import org.springframework.stereotype.Component;

@Component
class OrderRequestValidator {

    private static final int DEFAULT_QUANTITY = 1;

    void validate(CreateOrderRequest request) {
        requireText(request.customerFullName(), "customerFullName is required");
        requireText(request.customerAddress(), "customerAddress is required");
        if (request.items() == null || request.items().isEmpty()) {
            throw new IllegalArgumentException("order must contain at least one item");
        }
    }

    int validQuantity(CreateOrderRequest.Item item) {
        int quantity = item.quantity() == null ? DEFAULT_QUANTITY : item.quantity();
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        return quantity;
    }

    private static void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }
}
