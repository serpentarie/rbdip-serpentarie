package com.rbdip.bookstore.purchase;

/** ЛР4: контракт для review вместо прямого доступа к order. */
@FunctionalInterface
public interface PurchaseVerifier {

    boolean hasPurchased(Long productId);
}
