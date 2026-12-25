package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.rbdip.bookstore.product.Product;
import com.rbdip.bookstore.product.ProductRepository;
import com.rbdip.bookstore.purchase.PurchaseHistory;
import com.rbdip.bookstore.reference.AbstractIntegrationTest;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;

class OrderQueryTest extends AbstractIntegrationTest {

    @Autowired
    private OrderService orderService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PurchaseHistory purchaseHistory;

    @Test
    void returnsEachOrderOnceWithItsOwnItemsInRequestOrder() {
        Long first = product("Java");
        Long second = product("SQL");
        placeOrder("Anna Petrova", new CreateOrderRequest.Item(second, 2), new CreateOrderRequest.Item(first, 1));
        placeOrder("Ivan", new CreateOrderRequest.Item(first, 3));

        var response = restTemplate.getForEntity("/orders", JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        JsonNode orders = response.getBody();
        assertThat(orders).hasSize(2);
        assertThat(orders.findValuesAsText("customerFullName")).containsExactlyInAnyOrder("Anna Petrova", "Ivan");
        for (JsonNode order : orders) {
            JsonNode items = order.get("items");
            if ("Anna Petrova".equals(order.get("customerFullName").asText())) {
                assertThat(items.findValuesAsText("productName")).containsExactly("SQL", "Java");
                assertThat(items.findValuesAsText("quantity")).containsExactly("2", "1");
            } else {
                assertThat(items.findValuesAsText("productName")).containsExactly("Java");
                assertThat(items.findValuesAsText("quantity")).containsExactly("3");
            }
        }
    }

    @Test
    void matchesBothProductAndCustomerAcrossDifferentOrders() {
        Long first = product("Java");
        Long second = product("SQL");
        placeOrder("Anna de Souza", new CreateOrderRequest.Item(first, 1));
        placeOrder("Ivan", new CreateOrderRequest.Item(second, 1));

        assertThat(purchaseHistory.hasMatchingPurchase(first, "Anna de Souza")).isTrue();
        assertThat(purchaseHistory.hasMatchingPurchase(second, "Ivan")).isTrue();
        assertThat(purchaseHistory.hasMatchingPurchase(first, "Ivan")).isFalse();
        assertThat(purchaseHistory.hasMatchingPurchase(second, "Anna de Souza")).isFalse();
    }

    private Long product(String name) {
        return productRepository.save(new Product(name, BigDecimal.TEN, null)).getId();
    }

    private void placeOrder(String name, CreateOrderRequest.Item... items) {
        orderService.createOrder(new CreateOrderRequest(name, "Moscow", null, null, null, List.of(items)));
    }
}
