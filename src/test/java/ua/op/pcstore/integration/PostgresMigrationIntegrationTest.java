package ua.op.pcstore.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import ua.op.pcstore.domain.OrderStatus;
import ua.op.pcstore.domain.Product;
import ua.op.pcstore.domain.User;
import ua.op.pcstore.dto.CheckoutRequestDto;
import ua.op.pcstore.dto.OrderDetailDto;
import ua.op.pcstore.exception.InvalidOrderStatusException;
import ua.op.pcstore.repository.OrderRepository;
import ua.op.pcstore.repository.ProductRepository;
import ua.op.pcstore.repository.UserRepository;
import ua.op.pcstore.service.CartService;
import ua.op.pcstore.service.OrderService;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class PostgresMigrationIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer(DockerImageName.parse("postgres:16-alpine"));

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    @Test
    void flywayMigrationsAndSeedDataLoadInRealPostgreSql() {
        assertThat(productRepository.count()).isGreaterThanOrEqualTo(17);
    }

    @Test
    void concurrentCancelRestoresStockOnlyOnceInRealPostgreSql() throws Exception {
        User olena = userRepository.findByEmailIgnoreCase("olena@pcstore.local").orElseThrow();
        Product product = productRepository.findAll().stream()
                .filter(p -> p.isActive() && p.getStockQuantity() >= 3)
                .findFirst()
                .orElseThrow();

        int initialStock = product.getStockQuantity();
        int orderQty = 2;

        CheckoutRequestDto req = new CheckoutRequestDto();
        req.setIdempotencyKey("pg-cancel-race-" + UUID.randomUUID());
        req.setShippingAddress("м. Одеса, вул. Тестова, 15");
        req.setCustomerPhone("+380671234567");

        OrderDetailDto created = orderService.placeOrder(
                olena.getId(),
                req,
                Map.of(product.getId(), new CartService.SessionCartEntry(product.getId(), orderQty, product.getPrice())),
                null
        );

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger invalidStatusFailures = new AtomicInteger(0);
        List<Throwable> unexpectedErrors = new CopyOnWriteArrayList<>();

        Callable<Void> task1 = () -> {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
                orderService.cancelOrder(created.id(), olena.getId(), false);
                successes.incrementAndGet();
            } catch (InvalidOrderStatusException ex) {
                invalidStatusFailures.incrementAndGet();
            } catch (Throwable ex) {
                unexpectedErrors.add(ex);
            }
            return null;
        };
        Callable<Void> task2 = () -> {
            ready.countDown();
            start.await(5, TimeUnit.SECONDS);
            try {
                orderService.updateStatusByAdmin(created.id(), OrderStatus.CANCELLED);
                successes.incrementAndGet();
            } catch (InvalidOrderStatusException ex) {
                invalidStatusFailures.incrementAndGet();
            } catch (Throwable ex) {
                unexpectedErrors.add(ex);
            }
            return null;
        };

        try {
            List<Future<Void>> futures = List.of(pool.submit(task1), pool.submit(task2));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();
            for (Future<Void> f : futures) {
                f.get(10, TimeUnit.SECONDS);
            }

            assertThat(unexpectedErrors).isEmpty();
            assertThat(successes.get()).isEqualTo(1);
            assertThat(invalidStatusFailures.get()).isEqualTo(1);
            assertThat(orderRepository.findById(created.id()).orElseThrow().getStatus())
                    .isEqualTo(OrderStatus.CANCELLED);
            assertThat(productRepository.findById(product.getId()).orElseThrow().getStockQuantity())
                    .isEqualTo(initialStock);
        } finally {
            pool.shutdownNow();
            Product restore = productRepository.findById(product.getId()).orElseThrow();
            restore.setStockQuantity(initialStock);
            productRepository.saveAndFlush(restore);
        }
    }
}
