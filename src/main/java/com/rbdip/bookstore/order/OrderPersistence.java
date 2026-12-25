package com.rbdip.bookstore.order;

import com.rbdip.bookstore.order.dto.CreateOrder;
import com.rbdip.bookstore.order.dto.CreateOrderItem;
import com.rbdip.bookstore.order.entities.Customer;
import com.rbdip.bookstore.order.entities.Order;
import com.rbdip.bookstore.order.entities.OrderItem;
import com.rbdip.bookstore.order.repository.CustomerRepository;
import com.rbdip.bookstore.order.repository.OrderItemRepository;
import com.rbdip.bookstore.order.repository.OrderRepository;
import org.springframework.stereotype.Component;

@Component
public class OrderPersistence {

    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;

    public OrderPersistence(CustomerRepository customerRepository, OrderRepository orderRepository,
                            OrderItemRepository orderItemRepository) {
        this.customerRepository = customerRepository;
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
    }

    public Order save(CreateOrder input) {
        CreateOrderRequest request = input.request();
        Customer customer = customerRepository.getOrCreate(
                request.customerFullName(), request.customerAddress(), request.customerPhone());
        Order order = orderRepository.save(new Order(customer, "new"));
        for (CreateOrderItem item : input.items()) {
            orderItemRepository.save(new OrderItem(order.getId(), item.product(), item.quantity()));
        }
        return order;
    }
}
