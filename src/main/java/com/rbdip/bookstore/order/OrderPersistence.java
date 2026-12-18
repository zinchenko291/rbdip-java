package com.rbdip.bookstore.order;

import com.rbdip.bookstore.order.dto.CreateOrder;
import com.rbdip.bookstore.order.dto.CreateOrderItem;
import com.rbdip.bookstore.order.entities.Order;
import com.rbdip.bookstore.order.entities.OrderItem;
import com.rbdip.bookstore.order.repository.OrderItemRepository;
import com.rbdip.bookstore.order.repository.OrderRepository;
import com.rbdip.bookstore.product.Product;
import org.springframework.stereotype.Component;

@Component
public class OrderPersistence {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public OrderPersistence(OrderRepository orderRepository, OrderItemRepository orderItemRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public Order save(CreateOrder input) {
        CreateOrderRequest request = input.request();
        Order order = orderRepository.save(new Order(
                request.customerFullName(), request.customerAddress(), request.customerPhone(), "new"));
        for (CreateOrderItem item : input.items()) {
            Product product = item.product();
            orderItemRepository.save(new OrderItem(order.getId(), product.getName(), product.getPrice(), item.quantity()));
        }
        return order;
    }
}
