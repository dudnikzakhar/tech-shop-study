package ua.op.pcstore.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ua.op.pcstore.domain.*;
import ua.op.pcstore.dto.CheckoutRequestDto;
import ua.op.pcstore.dto.OrderDetailDto;
import ua.op.pcstore.exception.*;
import ua.op.pcstore.repository.OrderRepository;
import ua.op.pcstore.repository.ProductRepository;
import ua.op.pcstore.repository.PromoCodeRepository;
import ua.op.pcstore.repository.UserRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrderServiceUnitTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private PromoCodeRepository promoCodeRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private PromoCodeService promoCodeService;

    @InjectMocks
    private OrderService orderService;

    private User client;
    private Product gpu;

    @BeforeEach
    void setUp() {
        client = User.builder()
                .id(10L)
                .name("Олена Коваленко")
                .email("olena@pcstore.local")
                .role(Role.CLIENT)
                .build();

        gpu = Product.builder()
                .id(4L)
                .name("ASUS ROG Strix RTX 4070 Super")
                .model("RTX4070S")
                .price(new BigDecimal("31499.00"))
                .stockQuantity(3)
                .active(true)
                .build();
    }

    @Test
    void rejectsNegativeOrZeroQuantity() {
        CheckoutRequestDto req = validCheckout("key-neg");
        Map<Long, CartService.SessionCartEntry> entries = Map.of(
                4L, new CartService.SessionCartEntry(4L, -2, gpu.getPrice())
        );

        when(orderRepository.findByIdempotencyKey("key-neg")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.placeOrder(10L, req, entries, null))
                .isInstanceOf(InvalidQuantityException.class);
        verify(orderRepository, never()).save(any());
    }

    @Test
    void rejectsEmptyCart() {
        CheckoutRequestDto req = validCheckout("key-empty");
        when(orderRepository.findByIdempotencyKey("key-empty")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> orderService.placeOrder(10L, req, Map.of(), null))
                .isInstanceOf(EmptyCartException.class);
    }

    @Test
    void detectsPriceChangeAfterAddingToCart() {
        CheckoutRequestDto req = validCheckout("key-price-change");
        Map<Long, CartService.SessionCartEntry> entries = Map.of(
                4L, new CartService.SessionCartEntry(4L, 1, new BigDecimal("29999.00"))
        );

        when(orderRepository.findByIdempotencyKey("key-price-change")).thenReturn(Optional.empty());
        when(userRepository.findById(10L)).thenReturn(Optional.of(client));
        when(productRepository.findAllByIdInForUpdate(List.of(4L))).thenReturn(List.of(gpu));

        assertThatThrownBy(() -> orderService.placeOrder(10L, req, entries, null))
                .isInstanceOf(PriceChangedException.class)
                .satisfies(ex -> {
                    PriceChangedException pce = (PriceChangedException) ex;
                    assertThat(pce.getChanges()).hasSize(1);
                    assertThat(pce.getChanges().get(0).oldPrice()).isEqualByComparingTo("29999.00");
                    assertThat(pce.getChanges().get(0).newPrice()).isEqualByComparingTo("31499.00");
                });
        assertThat(gpu.getStockQuantity()).isEqualTo(3);
    }

    @Test
    void preservesUnitPriceSnapshotWhenProductPriceChangesLater() {
        CheckoutRequestDto req = validCheckout("key-ok");
        Map<Long, CartService.SessionCartEntry> entries = Map.of(
                4L, new CartService.SessionCartEntry(4L, 2, new BigDecimal("31499.00"))
        );

        when(orderRepository.findByIdempotencyKey("key-ok")).thenReturn(Optional.empty());
        when(userRepository.findById(10L)).thenReturn(Optional.of(client));
        when(productRepository.findAllByIdInForUpdate(List.of(4L))).thenReturn(List.of(gpu));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(99L);
            return o;
        });

        OrderDetailDto result = orderService.placeOrder(10L, req, entries, null);

        gpu.setPrice(new BigDecimal("35000.00"));

        assertThat(result.items().get(0).unitPrice()).isEqualByComparingTo("31499.00");
        assertThat(result.totalAmount()).isEqualByComparingTo("62998.00");
        assertThat(gpu.getStockQuantity()).isEqualTo(1);
    }

    @Test
    void idempotentReplayReturnsExistingOrderWithoutReprocessing() {
        Order existing = Order.builder()
                .id(55L)
                .orderNumber("PC-2026-0055")
                .idempotencyKey("same-key")
                .user(client)
                .status(OrderStatus.NEW)
                .paymentStatus(PaymentStatus.UNPAID)
                .subtotalAmount(new BigDecimal("31499.00"))
                .discountAmount(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("31499.00"))
                .shippingAddress("Одеса")
                .customerPhone("+380671234567")
                .build();

        when(orderRepository.findByIdempotencyKey("same-key")).thenReturn(Optional.of(existing));

        OrderDetailDto replay = orderService.placeOrder(10L, validCheckout("same-key"), Map.of(), null);
        assertThat(replay.id()).isEqualTo(55L);
        verify(productRepository, never()).findAllByIdInForUpdate(any());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void cancellingOrderRestoresStockAndRefundsSimulatedPayment() {
        Order order = Order.builder()
                .id(77L)
                .orderNumber("PC-2026-0077")
                .user(client)
                .status(OrderStatus.CONFIRMED)
                .paymentStatus(PaymentStatus.SIMULATED_PAID)
                .subtotalAmount(new BigDecimal("31499.00"))
                .discountAmount(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("31499.00"))
                .shippingAddress("Одеса")
                .customerPhone("+380671234567")
                .build();
        order.addItem(OrderItem.builder()
                .product(gpu)
                .productNameSnapshot(gpu.getName())
                .quantity(2)
                .unitPrice(gpu.getPrice())
                .lineTotal(gpu.getPrice().multiply(BigDecimal.valueOf(2)))
                .build());

        when(orderRepository.findByIdForUpdate(77L)).thenReturn(Optional.of(order));
        when(productRepository.findAllByIdInForUpdate(List.of(4L))).thenReturn(List.of(gpu));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        OrderDetailDto cancelled = orderService.cancelOrder(77L, 10L, false);

        assertThat(cancelled.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelled.paymentStatus()).isEqualTo(PaymentStatus.REFUNDED_SIMULATED);
        assertThat(gpu.getStockQuantity()).isEqualTo(5);
    }

    @Test
    void cannotCancelShippedOrder() {
        Order shipped = Order.builder()
                .id(88L)
                .user(client)
                .status(OrderStatus.SHIPPED)
                .paymentStatus(PaymentStatus.SIMULATED_PAID)
                .build();
        when(orderRepository.findByIdForUpdate(88L)).thenReturn(Optional.of(shipped));

        assertThatThrownBy(() -> orderService.cancelOrder(88L, 10L, false))
                .isInstanceOf(InvalidOrderStatusException.class);
    }

    @Test
    void otherClientCannotReadOrder() {
        Order order = Order.builder()
                .id(90L)
                .user(client)
                .status(OrderStatus.NEW)
                .build();
        when(orderRepository.findWithDetailsById(90L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> orderService.getOrderDetail(90L, 999L, false))
                .isInstanceOf(OrderAccessDeniedException.class);
    }

    @Test
    void placeOrderAppliesPromoAndHandlesBlankKeyAndOutOfStock() {
        assertThatThrownBy(() -> orderService.placeOrder(10L, validCheckout("  "), Map.of(), null))
                .isInstanceOf(InvalidQuantityException.class);

        PromoCode promo = PromoCode.builder()
                .id(3L)
                .code("TECH10")
                .discountType(DiscountType.PERCENTAGE)
                .discountValue(new BigDecimal("10.00"))
                .minOrderAmount(new BigDecimal("1000.00"))
                .maxUses(10)
                .usedCount(0)
                .active(true)
                .build();

        CheckoutRequestDto req = validCheckout("key-promo");
        Map<Long, CartService.SessionCartEntry> entries = Map.of(
                4L, new CartService.SessionCartEntry(4L, 1, gpu.getPrice())
        );

        when(orderRepository.findByIdempotencyKey("key-promo")).thenReturn(Optional.empty());
        when(userRepository.findById(10L)).thenReturn(Optional.of(client));
        when(productRepository.findAllByIdInForUpdate(List.of(4L))).thenReturn(List.of(gpu));
        when(promoCodeRepository.findByCodeIgnoreCaseForUpdate("TECH10")).thenReturn(Optional.of(promo));
        when(orderRepository.save(any(Order.class))).thenAnswer(inv -> {
            Order o = inv.getArgument(0);
            o.setId(101L);
            return o;
        });

        OrderDetailDto result = orderService.placeOrder(10L, req, entries, "TECH10");

        assertThat(result.promoCode()).isEqualTo("TECH10");
        assertThat(result.discountAmount()).isEqualByComparingTo("3149.90");
        assertThat(result.totalAmount()).isEqualByComparingTo("28349.10");
        assertThat(promo.getUsedCount()).isEqualTo(1);

        CheckoutRequestDto overStockReq = validCheckout("key-over");
        Map<Long, CartService.SessionCartEntry> overEntries = Map.of(
                4L, new CartService.SessionCartEntry(4L, 10, gpu.getPrice())
        );
        when(orderRepository.findByIdempotencyKey("key-over")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> orderService.placeOrder(10L, overStockReq, overEntries, null))
                .isInstanceOf(OutOfStockException.class);
    }

    @Test
    void simulatePaymentAndAdminTransitionsWorkAndEnforceRules() {
        Order order = Order.builder()
                .id(77L)
                .orderNumber("PC-2026-0077")
                .user(client)
                .status(OrderStatus.NEW)
                .paymentStatus(PaymentStatus.UNPAID)
                .subtotalAmount(new BigDecimal("31499.00"))
                .discountAmount(BigDecimal.ZERO)
                .totalAmount(new BigDecimal("31499.00"))
                .shippingAddress("Одеса")
                .customerPhone("+380671234567")
                .build();
        order.addItem(OrderItem.builder()
                .product(gpu)
                .productNameSnapshot(gpu.getName())
                .quantity(1)
                .unitPrice(gpu.getPrice())
                .lineTotal(gpu.getPrice())
                .build());

        when(orderRepository.findByIdForUpdate(77L)).thenReturn(Optional.of(order));
        when(orderRepository.saveAndFlush(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> orderService.simulatePayment(77L, 999L))
                .isInstanceOf(OrderAccessDeniedException.class);

        OrderDetailDto paid = orderService.simulatePayment(77L, 10L);
        assertThat(paid.paymentStatus()).isEqualTo(PaymentStatus.SIMULATED_PAID);
        assertThat(orderService.simulatePayment(77L, 10L).paymentStatus()).isEqualTo(PaymentStatus.SIMULATED_PAID);

        OrderDetailDto confirmed = orderService.updateStatusByAdmin(77L, OrderStatus.CONFIRMED);
        assertThat(confirmed.status()).isEqualTo(OrderStatus.CONFIRMED);

        assertThatThrownBy(() -> orderService.updateStatusByAdmin(77L, OrderStatus.COMPLETED))
                .isInstanceOf(InvalidOrderStatusException.class);

        when(productRepository.findAllByIdInForUpdate(List.of(4L))).thenReturn(List.of(gpu));
        OrderDetailDto cancelledByAdmin = orderService.updateStatusByAdmin(77L, OrderStatus.CANCELLED);
        assertThat(cancelledByAdmin.status()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(cancelledByAdmin.paymentStatus()).isEqualTo(PaymentStatus.REFUNDED_SIMULATED);
        assertThat(gpu.getStockQuantity()).isEqualTo(4);

        assertThatThrownBy(() -> orderService.simulatePayment(77L, 10L))
                .isInstanceOf(InvalidOrderStatusException.class);
    }

    @Test
    void orderListingQueriesReturnMappedSummaries() {
        Order order = Order.builder()
                .id(12L)
                .orderNumber("PC-2026-0012")
                .user(client)
                .status(OrderStatus.NEW)
                .paymentStatus(PaymentStatus.UNPAID)
                .totalAmount(new BigDecimal("1000.00"))
                .build();
        when(orderRepository.findByUserIdOrderByCreatedAtDesc(eq(10L), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(order)));
        when(orderRepository.findAllByOrderByCreatedAtDesc(any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(order)));
        when(orderRepository.findByStatusOrderByCreatedAtDesc(eq(OrderStatus.NEW), any()))
                .thenReturn(new org.springframework.data.domain.PageImpl<>(List.of(order)));

        assertThat(orderService.getUserOrders(10L, 0, 10).getContent()).hasSize(1);
        assertThat(orderService.getAllOrdersForAdmin(null, 0, 15).getContent()).hasSize(1);
        assertThat(orderService.getAllOrdersForAdmin(OrderStatus.NEW, 0, 15).getContent()).hasSize(1);
    }

    private CheckoutRequestDto validCheckout(String idempotencyKey) {
        CheckoutRequestDto dto = new CheckoutRequestDto();
        dto.setIdempotencyKey(idempotencyKey);
        dto.setShippingAddress("м. Одеса, пр. Шевченка, 1");
        dto.setCustomerPhone("+380671234567");
        return dto;
    }
}
