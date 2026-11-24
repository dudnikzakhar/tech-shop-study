package ua.op.pcstore.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ua.op.pcstore.domain.*;
import ua.op.pcstore.repository.OrderRepository;
import ua.op.pcstore.repository.ProductRepository;
import ua.op.pcstore.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        User admin = ensureUser("Адміністратор Системи", "admin@pcstore.local", "AdminStore2026!", Role.ADMIN);
        User olena = ensureUser("Олена Коваленко", "olena@pcstore.local", "ClientOlena2026", Role.CLIENT);
        User andriy = ensureUser("Андрій Шевченко", "andriy@pcstore.local", "ClientAndriy26!", Role.CLIENT);

        seedOrderIfMissing(
                "seed-order-olena-001",
                "PC-2026-0001",
                olena,
                OrderStatus.COMPLETED,
                PaymentStatus.SIMULATED_PAID,
                "м. Одеса, пр. Шевченка, 1, кв. 12",
                "+380671112233",
                "Тестове виконане замовлення для демонстрації історії"
        );

        seedOrderIfMissing(
                "seed-order-andriy-002",
                "PC-2026-0002",
                andriy,
                OrderStatus.NEW,
                PaymentStatus.UNPAID,
                "м. Одеса, вул. Дерибасівська, 15",
                "+380509998877",
                "Тестове нове замовлення іншого покупця (перевірка ізоляції доступу)"
        );

        log.info("Demo users verified (admin={}, clients={},{})", admin.getEmail(), olena.getEmail(), andriy.getEmail());
    }

    private User ensureUser(String name, String email, String rawPassword, Role role) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseGet(() -> userRepository.save(User.builder()
                        .name(name)
                        .email(email)
                        .passwordHash(passwordEncoder.encode(rawPassword))
                        .role(role)
                        .createdAt(LocalDateTime.now())
                        .build()));
    }

    private void seedOrderIfMissing(
            String idempotencyKey,
            String orderNumber,
            User owner,
            OrderStatus status,
            PaymentStatus paymentStatus,
            String address,
            String phone,
            String comment
    ) {
        if (orderRepository.findByIdempotencyKey(idempotencyKey).isPresent()) {
            return;
        }
        var sampleProducts = productRepository.findTop4ByActiveTrueAndFeaturedTrueOrderByIdAsc();
        if (sampleProducts.isEmpty()) {
            return;
        }
        Product product = sampleProducts.get(0);
        BigDecimal unitPrice = product.getPrice();

        Order order = Order.builder()
                .orderNumber(orderNumber)
                .idempotencyKey(idempotencyKey)
                .user(owner)
                .status(status)
                .paymentStatus(paymentStatus)
                .subtotalAmount(unitPrice)
                .discountAmount(BigDecimal.ZERO)
                .totalAmount(unitPrice)
                .shippingAddress(address)
                .customerPhone(phone)
                .comment(comment)
                .build();

        OrderItem item = OrderItem.builder()
                .product(product)
                .productNameSnapshot(product.getName())
                .quantity(1)
                .unitPrice(unitPrice)
                .lineTotal(unitPrice)
                .build();
        order.addItem(item);
        orderRepository.save(order);
    }
}
