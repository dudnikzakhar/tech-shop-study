package ua.op.pcstore.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import ua.op.pcstore.domain.Order;
import ua.op.pcstore.domain.OrderStatus;
import ua.op.pcstore.domain.Product;
import ua.op.pcstore.domain.User;
import ua.op.pcstore.dto.CheckoutRequestDto;
import ua.op.pcstore.dto.OrderDetailDto;
import ua.op.pcstore.exception.InvalidOrderStatusException;
import ua.op.pcstore.exception.OutOfStockException;
import ua.op.pcstore.repository.OrderRepository;
import ua.op.pcstore.repository.ProductRepository;
import ua.op.pcstore.repository.UserRepository;
import ua.op.pcstore.service.CartService;
import ua.op.pcstore.service.OrderService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderFlowAndSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private OrderService orderService;

    @Test
    void publicCatalogLoadsAndFiltersWork() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("PCSTORE")));

        mockMvc.perform(get("/catalog").param("category", "gpu").param("inStockOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("RTX 5070 Ti")));
    }

    @Test
    void cartApiRejectsNegativeQuantityAndUpdatesWithoutReload() throws Exception {
        Product product = productRepository.findTop8ByActiveTrueOrderByIdDesc().stream()
                .filter(p -> p.getStockQuantity() >= 2)
                .findFirst()
                .orElseThrow();

        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/api/cart/items")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + product.getId() + ",\"quantity\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/cart/items")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\":" + product.getId() + ",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItemsCount").value(1));

        mockMvc.perform(post("/api/cart/promo")
                        .session(session)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"EXPIRED20\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PROMO_CODE"));
    }

    @Test
    void roleAccessControlBlocksClientFromAdminAndOtherUsersOrders() throws Exception {
        User olena = userRepository.findByEmailIgnoreCase("olena@pcstore.local").orElseThrow();
        User andriy = userRepository.findByEmailIgnoreCase("andriy@pcstore.local").orElseThrow();
        Order olenaOrder = orderRepository.findByIdempotencyKey("seed-order-olena-001").orElseThrow();

        mockMvc.perform(post("/api/orders")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotencyKey\":\"k1\",\"shippingAddress\":\"Одеса, вул. Тест 1\",\"customerPhone\":\"+380671112233\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/admin/products")
                        .with(user(new ua.op.pcstore.config.CustomUserDetails(olena))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/orders/" + olenaOrder.getId())
                        .with(user(new ua.op.pcstore.config.CustomUserDetails(andriy))))
                .andExpect(status().isForbidden());

        User admin = userRepository.findByEmailIgnoreCase("admin@pcstore.local").orElseThrow();
        mockMvc.perform(get("/admin/products")
                        .with(user(new ua.op.pcstore.config.CustomUserDetails(admin))))
                .andExpect(status().isOk());
    }

    @Test
    void priceChangedBetweenCartAndCheckoutTriggersConflictThenSucceedsOnConfirm() throws Exception {
        User olena = userRepository.findByEmailIgnoreCase("olena@pcstore.local").orElseThrow();
        Product product = productRepository.findAll().stream()
                .filter(p -> p.isActive() && p.getStockQuantity() >= 3)
                .findFirst()
                .orElseThrow();

        BigDecimal originalPrice = product.getPrice();
        int initialStock = product.getStockQuantity();
        MockHttpSession session = new MockHttpSession();

        try {
            mockMvc.perform(post("/api/cart/items")
                            .session(session)
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"productId\":" + product.getId() + ",\"quantity\":1}"))
                    .andExpect(status().isOk());

            BigDecimal updatedPrice = originalPrice.add(new BigDecimal("500.00"));
            product.setPrice(updatedPrice);
            productRepository.save(product);

            String key1 = "price-test-" + UUID.randomUUID();
            mockMvc.perform(post("/api/orders")
                            .session(session)
                            .with(user(new ua.op.pcstore.config.CustomUserDetails(olena)))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "idempotencyKey": "%s",
                                      "shippingAddress": "м. Одеса, вул. Канатна, 22",
                                      "customerPhone": "+380671112233",
                                      "confirmPriceChange": false
                                    }
                                    """.formatted(key1)))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("PRICE_CHANGED"));

            String key2 = "price-test-confirm-" + UUID.randomUUID();
            mockMvc.perform(post("/api/orders")
                            .session(session)
                            .with(user(new ua.op.pcstore.config.CustomUserDetails(olena)))
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "idempotencyKey": "%s",
                                      "shippingAddress": "м. Одеса, вул. Канатна, 22",
                                      "customerPhone": "+380671112233",
                                      "confirmPriceChange": true
                                    }
                                    """.formatted(key2)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.totalAmount").value(updatedPrice.doubleValue()));

            Order saved = orderRepository.findByIdempotencyKey(key2).orElseThrow();
            assertThat(saved.getItems().get(0).getUnitPrice()).isEqualByComparingTo(updatedPrice);

            OrderDetailDto cancelled = orderService.cancelOrder(saved.getId(), olena.getId(), false);
            assertThat(cancelled.status()).isEqualTo(OrderStatus.CANCELLED);
            assertThat(productRepository.findById(product.getId()).orElseThrow().getStockQuantity()).isEqualTo(initialStock);
        } finally {
            Product restore = productRepository.findById(product.getId()).orElseThrow();
            restore.setPrice(originalPrice);
            restore.setStockQuantity(initialStock);
            productRepository.save(restore);
        }
    }

    @Test
    void concurrentCheckoutForLastUnitAllowsOnlyOneWinner() throws Exception {
        User olena = userRepository.findByEmailIgnoreCase("olena@pcstore.local").orElseThrow();
        User andriy = userRepository.findByEmailIgnoreCase("andriy@pcstore.local").orElseThrow();

        Product lastUnitProduct = productRepository.findAll().stream()
                .filter(p -> "GV-N507TWF3OC-16GD".equals(p.getModel()))
                .findFirst()
                .orElseThrow();
        lastUnitProduct.setStockQuantity(1);
        productRepository.saveAndFlush(lastUnitProduct);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger outOfStockFailures = new AtomicInteger(0);
        List<Long> createdOrderIds = new CopyOnWriteArrayList<>();

        Callable<Void> task1 = () -> runConcurrentPurchase(olena.getId(), lastUnitProduct, ready, start, successes, outOfStockFailures, createdOrderIds);
        Callable<Void> task2 = () -> runConcurrentPurchase(andriy.getId(), lastUnitProduct, ready, start, successes, outOfStockFailures, createdOrderIds);

        List<Future<Void>> futures = new ArrayList<>();
        futures.add(pool.submit(task1));
        futures.add(pool.submit(task2));

        assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
        start.countDown();

        for (Future<Void> f : futures) {
            f.get(10, TimeUnit.SECONDS);
        }
        pool.shutdown();

        try {
            assertThat(successes.get()).isEqualTo(1);
            assertThat(outOfStockFailures.get()).isEqualTo(1);
            assertThat(productRepository.findById(lastUnitProduct.getId()).orElseThrow().getStockQuantity()).isEqualTo(0);
        } finally {
            for (Long oid : createdOrderIds) {
                orderService.cancelOrder(oid, olena.getId(), true);
            }
        }
    }

    private Void runConcurrentPurchase(
            Long userId,
            Product product,
            CountDownLatch ready,
            CountDownLatch start,
            AtomicInteger successes,
            AtomicInteger outOfStockFailures,
            List<Long> createdOrderIds
    ) throws InterruptedException {
        ready.countDown();
        start.await(5, TimeUnit.SECONDS);

        CheckoutRequestDto req = new CheckoutRequestDto();
        req.setIdempotencyKey("race-" + userId + "-" + UUID.randomUUID());
        req.setShippingAddress("м. Одеса, вул. Тестова, 1");
        req.setCustomerPhone("+380671234567");

        Map<Long, CartService.SessionCartEntry> entries = Map.of(
                product.getId(), new CartService.SessionCartEntry(product.getId(), 1, product.getPrice())
        );

        try {
            OrderDetailDto order = orderService.placeOrder(userId, req, entries, null);
            createdOrderIds.add(order.id());
            successes.incrementAndGet();
        } catch (OutOfStockException ex) {
            outOfStockFailures.incrementAndGet();
        }
        return null;
    }

    @Test
    void concurrentCancelRestoresStockOnlyOnce() throws Exception {
        User olena = userRepository.findByEmailIgnoreCase("olena@pcstore.local").orElseThrow();
        Product product = productRepository.findAll().stream()
                .filter(p -> p.isActive() && p.getStockQuantity() >= 3)
                .findFirst()
                .orElseThrow();

        int initialStock = product.getStockQuantity();
        int orderQty = 2;

        CheckoutRequestDto req = new CheckoutRequestDto();
        req.setIdempotencyKey("cancel-race-" + UUID.randomUUID());
        req.setShippingAddress("м. Одеса, вул. Тестова, 10");
        req.setCustomerPhone("+380671234567");

        OrderDetailDto created = orderService.placeOrder(
                olena.getId(),
                req,
                Map.of(product.getId(), new CartService.SessionCartEntry(product.getId(), orderQty, product.getPrice())),
                null
        );
        assertThat(productRepository.findById(product.getId()).orElseThrow().getStockQuantity())
                .isEqualTo(initialStock - orderQty);

        int threadCount = 3;
        ExecutorService pool = Executors.newFixedThreadPool(threadCount);
        CountDownLatch ready = new CountDownLatch(threadCount);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger successes = new AtomicInteger(0);
        AtomicInteger invalidStatusFailures = new AtomicInteger(0);
        List<Throwable> unexpectedErrors = new CopyOnWriteArrayList<>();

        Callable<Void> clientCancel1 = () -> runConcurrentCancel(
                () -> orderService.cancelOrder(created.id(), olena.getId(), false),
                ready, start, successes, invalidStatusFailures, unexpectedErrors
        );
        Callable<Void> clientCancel2 = () -> runConcurrentCancel(
                () -> orderService.cancelOrder(created.id(), olena.getId(), false),
                ready, start, successes, invalidStatusFailures, unexpectedErrors
        );
        Callable<Void> adminCancel = () -> runConcurrentCancel(
                () -> orderService.updateStatusByAdmin(created.id(), OrderStatus.CANCELLED),
                ready, start, successes, invalidStatusFailures, unexpectedErrors
        );

        try {
            List<Future<Void>> futures = List.of(
                    pool.submit(clientCancel1),
                    pool.submit(clientCancel2),
                    pool.submit(adminCancel)
            );
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            for (Future<Void> f : futures) {
                f.get(10, TimeUnit.SECONDS);
            }

            assertThat(unexpectedErrors).isEmpty();
            assertThat(successes.get()).isEqualTo(1);
            assertThat(invalidStatusFailures.get()).isEqualTo(threadCount - 1);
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

    private Void runConcurrentCancel(
            Runnable cancelAction,
            CountDownLatch ready,
            CountDownLatch start,
            AtomicInteger successes,
            AtomicInteger invalidStatusFailures,
            List<Throwable> unexpectedErrors
    ) throws InterruptedException {
        ready.countDown();
        start.await(5, TimeUnit.SECONDS);
        try {
            cancelAction.run();
            successes.incrementAndGet();
        } catch (InvalidOrderStatusException ex) {
            invalidStatusFailures.incrementAndGet();
        } catch (Throwable ex) {
            unexpectedErrors.add(ex);
        }
        return null;
    }
}
