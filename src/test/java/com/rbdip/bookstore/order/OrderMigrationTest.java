package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
class OrderMigrationTest {

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Test
    void migratesExistingOrdersAndPreservesHistoricalPrices() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(dataSource).target("1").load().migrate();
        JdbcTemplate jdbc = new JdbcTemplate(dataSource);
        jdbc.update("""
                INSERT INTO orders (customer_full_name, customer_address, customer_phone)
                VALUES ('Ivan', 'Moscow', NULL), ('Ivan', 'Moscow', NULL), ('Ivan', 'Moscow', '123')
                """);
        jdbc.update("INSERT INTO products (name, price) VALUES ('Java', 20), ('Java', 20)");
        jdbc.update("""
                INSERT INTO order_items (order_id, product_name, product_price, quantity)
                VALUES (1, 'Java', 20, 2), (2, 'Java', 15, 1), (3, 'Java', 15, 3)
                """);

        Flyway.configure().dataSource(dataSource).target("2").load().migrate();

        assertThat(jdbc.queryForObject("SELECT count(*) FROM customers", Long.class)).isEqualTo(2L);
        assertThat(jdbc.queryForList("""
                SELECT c.phone FROM orders o JOIN customers c ON c.id = o.customer_id ORDER BY o.id
                """, String.class)).containsExactly(null, null, "123");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM products", Long.class)).isEqualTo(3L);
        assertThat(jdbc.queryForList("""
                SELECT i.product_id FROM order_items i ORDER BY i.id
                """, Long.class)).containsExactly(1L, 3L, 3L);
        assertThat(jdbc.queryForList("""
                SELECT p.price * i.quantity FROM order_items i JOIN products p ON p.id = i.product_id ORDER BY i.id
                """, Integer.class)).containsExactly(40, 15, 45);
    }
}
