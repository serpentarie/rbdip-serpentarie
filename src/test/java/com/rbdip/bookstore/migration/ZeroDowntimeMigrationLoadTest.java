package com.rbdip.bookstore.migration;

import static org.assertj.core.api.Assertions.assertThat;

import com.rbdip.bookstore.order.CreateOrderRequest;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestClientException;
import org.testcontainers.containers.PostgreSQLContainer;

/** ЛР3: под нагрузкой на API накатываются V3 и V4 - без 5xx и таймаутов. */
@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "spring.flyway.enabled=false")
class ZeroDowntimeMigrationLoadTest {

    private static final int LEGACY_ORDERS = 300;
    private static final int WORKERS = 4;
    private static final int REQUESTS_AFTER_MIGRATION = 40;
    private static final Duration MAX_LATENCY = Duration.ofSeconds(5);

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("bookstore_load")
            .withUsername("bookstore")
            .withPassword("bookstore");

    static {
        POSTGRES.start();
        flyway("1").migrate();
        seedLegacyOrders();
        flyway("2").migrate();
    }

    @DynamicPropertySource
    static void configureDatasource(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final List<String> failures = new CopyOnWriteArrayList<>();
    private final AtomicInteger createdOrders = new AtomicInteger();
    private final AtomicInteger successfulRequests = new AtomicInteger();

    @Test
    void apiHasNoErrorsWhileExpandContractMigrationsAreApplied() throws Exception {
        Long productId = createProduct();

        AtomicBoolean running = new AtomicBoolean(true);
        CountDownLatch warmedUp = new CountDownLatch(WORKERS);
        ExecutorService pool = Executors.newFixedThreadPool(WORKERS);
        for (int worker = 0; worker < WORKERS; worker++) {
            int workerId = worker;
            pool.submit(() -> generateLoad(productId, workerId, running, warmedUp));
        }
        assertThat(warmedUp.await(30, TimeUnit.SECONDS)).as("нагрузка запустилась").isTrue();

        flyway(null).migrate();

        int afterMigration = successfulRequests.get() + REQUESTS_AFTER_MIGRATION;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        while (successfulRequests.get() < afterMigration && failures.isEmpty() && System.nanoTime() < deadline) {
            TimeUnit.MILLISECONDS.sleep(10);
        }
        running.set(false);
        pool.shutdown();
        assertThat(pool.awaitTermination(30, TimeUnit.SECONDS)).isTrue();

        assertThat(failures).as("запросы, упавшие во время миграции").isEmpty();
        assertThat(flyway(null).info().current().getVersion().getVersion()).isEqualTo("4");
        assertAllOrdersAreReadableAfterContract();
    }

    private void generateLoad(Long productId, int workerId, AtomicBoolean running, CountDownLatch warmedUp) {
        int iteration = 0;
        while (running.get()) {
            String customer = "Load Customer" + workerId + " " + iteration;
            if (call(() -> restTemplate.postForEntity("/orders", orderRequest(customer, productId), Map.class))) {
                createdOrders.incrementAndGet();
            }
            if (iteration % 5 == 0) {
                call(() -> restTemplate.getForEntity("/orders", List.class));
            }
            if (iteration == 0) {
                warmedUp.countDown();
            }
            iteration++;
        }
    }

    private boolean call(java.util.function.Supplier<ResponseEntity<?>> request) {
        long started = System.nanoTime();
        try {
            ResponseEntity<?> response = request.get();
            Duration latency = Duration.ofNanos(System.nanoTime() - started);
            if (!response.getStatusCode().is2xxSuccessful()) {
                failures.add("HTTP " + response.getStatusCode() + ": " + response.getBody());
                return false;
            }
            if (latency.compareTo(MAX_LATENCY) > 0) {
                failures.add("timeout: request took " + latency.toMillis() + " ms");
                return false;
            }
            successfulRequests.incrementAndGet();
            return true;
        } catch (RestClientException e) {
            failures.add(e.toString());
            return false;
        }
    }

    private void assertAllOrdersAreReadableAfterContract() {
        ResponseEntity<List> response = restTemplate.getForEntity("/orders", List.class);
        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        List<?> orders = response.getBody();
        assertThat(orders).hasSize(LEGACY_ORDERS + createdOrders.get());

        Map<?, ?> legacy = (Map<?, ?>) orders.get(0);
        assertThat(legacy.get("customerFullName")).isEqualTo("Legacy Customer 0");
        assertThat((List<?>) legacy.get("items")).hasSize(1);

        Integer customersWithoutSplitName = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM customers WHERE first_name = ''", Integer.class);
        assertThat(customersWithoutSplitName).isZero();
    }

    private Long createProduct() {
        Map<?, ?> body = restTemplate.postForEntity(
                        "/products", Map.of("name", "Refactoring Databases", "price", new BigDecimal("45.00")), Map.class)
                .getBody();
        return Long.valueOf(body.get("id").toString());
    }

    private static CreateOrderRequest orderRequest(String customer, Long productId) {
        return new CreateOrderRequest(customer, "Load Street 1", null, "regular", null,
                List.of(new CreateOrderRequest.Item(productId, 1)));
    }

    private static void seedLegacyOrders() {
        JdbcTemplate jdbc = new JdbcTemplate(
                new org.springframework.jdbc.datasource.DriverManagerDataSource(
                        POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword()));
        jdbc.update("INSERT INTO products (name, price) VALUES ('Legacy Book', 30.00)");
        for (int i = 0; i < LEGACY_ORDERS; i++) {
            Long orderId = jdbc.queryForObject(
                    "INSERT INTO orders (customer_full_name, customer_address, customer_phone) "
                            + "VALUES (?, 'Old Street 1', NULL) RETURNING id",
                    Long.class, "Legacy Customer " + i);
            String productName = i % 3 == 0 ? "Discontinued Book" : "Legacy Book";
            jdbc.update("INSERT INTO order_items (order_id, product_name, product_price, quantity) "
                    + "VALUES (?, ?, 30.00, 1)", orderId, productName);
        }
    }

    private static Flyway flyway(String target) {
        var configuration = Flyway.configure()
                .dataSource(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword())
                .locations("classpath:db/migration");
        if (target != null) {
            configuration.target(target);
        }
        return configuration.load();
    }
}
