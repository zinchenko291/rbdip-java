package com.rbdip.bookstore.order.dto;

import com.rbdip.bookstore.order.CreateOrderRequest;
import java.util.List;

public record CreateOrder(CreateOrderRequest request, List<CreateOrderItem> items) {
}
