package com.rbdip.bookstore.order;

import java.math.BigDecimal;

@FunctionalInterface
interface OrderNotifier {

    void orderPlaced(Order order, BigDecimal total);
}
