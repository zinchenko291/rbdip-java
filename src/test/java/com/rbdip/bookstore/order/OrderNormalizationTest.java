package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import com.rbdip.bookstore.reference.AbstractIntegrationTest;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OrderNormalizationTest extends AbstractIntegrationTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void sharesCustomerWithoutPhoneAndKeepsDistinctProductIds() {
        Product first = productRepository.save(new Product("Java", BigDecimal.TEN, "First edition"));
        Product second = productRepository.save(new Product("Java", BigDecimal.TEN, "Second edition"));
        CreateOrderRequest request = new CreateOrderRequest("Ivan Petrov", "Moscow", null, null, null,
                List.of(new CreateOrderRequest.Item(first.getId(), 1), new CreateOrderRequest.Item(second.getId(), 2)));

        orderService.createOrder(request);
        orderService.createOrder(request);

        Long customerId = jdbcTemplate.queryForObject("SELECT id FROM customers", Long.class);
        assertThat(jdbcTemplate.queryForList("SELECT customer_id FROM orders", Long.class))
                .containsExactly(customerId, customerId);
        assertThat(jdbcTemplate.queryForList("SELECT product_id FROM order_items ORDER BY id", Long.class))
                .containsExactly(first.getId(), second.getId(), first.getId(), second.getId());
    }
}
