package com.rbdip.bookstore.order;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.IntStream;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@DirtiesContext
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.flyway.target=3",
        "spring.jpa.properties.hibernate.generate_statistics=false"
})
class CustomerNameMigrationTest {

    private static final int CLIENTS = 4;

    @Container
    static final PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TestRestTemplate http;

    @DynamicPropertySource
    static void prepareLegacyDatabase(DynamicPropertyRegistry registry) {
        DataSource dataSource = new DriverManagerDataSource(
                postgres.getJdbcUrl(), postgres.getUsername(), postgres.getPassword());
        Flyway.configure().dataSource(dataSource).target("2").load().migrate();
        new JdbcTemplate(dataSource).update("""
                INSERT INTO customers (full_name, address)
                VALUES ('Иван де Соуза', 'Москва'), ('Алиса', 'Москва'), ('Анна  Смирнова', 'Москва')
                """);
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Test
    void servesOrdersDuringBackfillAndContract() throws Exception {
        // Запись старой версии после expand должна сразу читаться через новые поля.
        jdbc.update("""
                WITH customer AS (INSERT INTO customers (full_name) VALUES ('Анна Иванова') RETURNING id)
                INSERT INTO orders (customer_id) SELECT id FROM customer
                """);
        migrateUnderLoad("5", () -> checkOrders("Анна Иванова"));
        assertThat(jdbc.queryForList("SELECT first_name FROM customers ORDER BY id", String.class))
                .containsExactly("Иван", "Алиса", "Анна", "Анна");
        assertThat(jdbc.queryForList("SELECT last_name FROM customers ORDER BY id", String.class))
                .containsExactly("де Соуза", "", " Смирнова", "Иванова");
        checkNameUpdates();

        Long productId = jdbc.queryForObject("INSERT INTO products (name, price) VALUES ('Java', 10) RETURNING id",
                Long.class);
        CreateOrderRequest request = new CreateOrderRequest("Мария ван Дейк", "Москва", null, null, null,
                List.of(new CreateOrderRequest.Item(productId, 1)));
        createOrder(request);
        assertThat(jdbc.queryForObject("SELECT full_name FROM customers WHERE first_name = 'Мария'", String.class))
                .isEqualTo(request.customerFullName());
        migrateUnderLoad("6", () -> {
            createOrder(request);
            checkOrders("Анна Иванова", request.customerFullName());
        });
        assertThat(jdbc.queryForObject("SELECT count(*) FROM customers", Long.class)).isEqualTo(5L);
        checkOrders("Анна Иванова", request.customerFullName());
    }

    private void checkNameUpdates() {
        jdbc.update("UPDATE customers SET full_name = 'Алиса Волкова' WHERE full_name = 'Алиса'");
        assertThat(jdbc.queryForObject("SELECT last_name FROM customers WHERE first_name = 'Алиса'", String.class))
                .isEqualTo("Волкова");
        jdbc.update("UPDATE customers SET last_name = '' WHERE first_name = 'Алиса'");
        assertThat(jdbc.queryForObject("SELECT full_name FROM customers WHERE first_name = 'Алиса'", String.class))
                .isEqualTo("Алиса");
    }

    private void createOrder(CreateOrderRequest request) {
        assertThat(http.postForEntity("/orders", request, JsonNode.class).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    private void checkOrders(String... expectedNames) {
        var response = http.getForEntity("/orders", JsonNode.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().findValuesAsText("customerFullName")).containsOnly(expectedNames);
    }

    private void migrateUnderLoad(String target, Runnable request) throws Exception {
        AtomicBoolean running = new AtomicBoolean(true);
        CountDownLatch ready = new CountDownLatch(CLIENTS);
        try (var pool = Executors.newFixedThreadPool(CLIENTS)) {
            var clients = IntStream.range(0, CLIENTS).mapToObj(i -> pool.submit(() -> {
                try {
                    request.run();
                } finally {
                    ready.countDown();
                }
                while (running.get()) {
                    request.run();
                }
            })).toList();
            try {
                assertThat(ready.await(20, TimeUnit.SECONDS)).isTrue();
                Flyway.configure().dataSource(jdbc.getDataSource()).target(target).load().migrate();
            } finally {
                running.set(false);
            }
            for (Future<?> client : clients) {
                client.get(20, TimeUnit.SECONDS);
            }
        }
    }
}
