package com.rbdip.bookstore.order;

import com.rbdip.bookstore.order.dto.CreateOrder;
import com.rbdip.bookstore.order.dto.CreateOrderItem;
import com.rbdip.bookstore.order.entities.Customer;
import com.rbdip.bookstore.order.entities.Order;
import com.rbdip.bookstore.order.repository.CustomerRepository;
import com.rbdip.bookstore.order.repository.OrderRepository;
import org.springframework.stereotype.Component;

@Component
public class OrderPersistence {

    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;

    public OrderPersistence(CustomerRepository customerRepository, OrderRepository orderRepository) {
        this.customerRepository = customerRepository;
        this.orderRepository = orderRepository;
    }

    public Order save(CreateOrder input) {
        CreateOrderRequest request = input.request();
        Customer customer = customerRepository.getOrCreate(
                request.customerFullName(), request.customerAddress(), request.customerPhone());
        Order order = new Order(customer, "new");
        for (CreateOrderItem item : input.items()) {
            order.addItem(item.product(), item.quantity());
        }
        return orderRepository.save(order);
    }
}
