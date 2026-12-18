package com.rbdip.bookstore.order.dto;

import com.rbdip.bookstore.product.Product;

public record CreateOrderItem(Product product, int quantity) {
    public CreateOrderItem {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
    }
}
