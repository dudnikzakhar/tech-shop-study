package ua.op.pcstore.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ua.op.pcstore.domain.*;
import ua.op.pcstore.dto.CheckoutRequestDto;
import ua.op.pcstore.dto.OrderDetailDto;
import ua.op.pcstore.dto.OrderItemDto;
import ua.op.pcstore.dto.OrderSummaryDto;
import ua.op.pcstore.exception.*;
import ua.op.pcstore.repository.OrderRepository;
import ua.op.pcstore.repository.ProductRepository;
import ua.op.pcstore.repository.PromoCodeRepository;
import ua.op.pcstore.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private static final DateTimeFormatter ORDER_NUM_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final PromoCodeRepository promoCodeRepository;
    private final UserRepository userRepository;
    private final PromoCodeService promoCodeService;

    @Transactional
    public OrderDetailDto placeOrder(
            Long userId,
            CheckoutRequestDto request,
            Map<Long, CartService.SessionCartEntry> cartEntries,
            String promoCodeStr
    ) {
        if (request.getIdempotencyKey() == null || request.getIdempotencyKey().isBlank()) {
            throw new InvalidQuantityException("Ключ ідемпотентності відсутній");
        }

        Optional<Order> existingOrder = orderRepository.findByIdempotencyKey(request.getIdempotencyKey().trim());
        if (existingOrder.isPresent()) {
            Order existing = existingOrder.get();
            if (!existing.getUser().getId().equals(userId)) {
                throw new OrderAccessDeniedException("Неприпустимий ключ ідемпотентності");
            }
            log.info("Idempotent replay detected for order {} (key={})", existing.getOrderNumber(), request.getIdempotencyKey());
            return toDetailDto(existing);
        }

        if (cartEntries == null || cartEntries.isEmpty()) {
            throw new EmptyCartException();
        }

        for (CartService.SessionCartEntry entry : cartEntries.values()) {
            if (entry.getQuantity() <= 0) {
                throw new InvalidQuantityException("Кількість товару має бути більшою за 0");
            }
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Користувача не знайдено"));

        List<Long> sortedIds = cartEntries.keySet().stream().sorted().toList();
        List<Product> lockedProducts = productRepository.findAllByIdInForUpdate(sortedIds);
        Map<Long, Product> productMap = lockedProducts.stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<PriceChangedException.PriceChangeDetail> priceChanges = new ArrayList<>();
        for (Long productId : sortedIds) {
            CartService.SessionCartEntry entry = cartEntries.get(productId);
            Product product = productMap.get(productId);
            if (product == null || !product.isActive()) {
                throw new ResourceNotFoundException("Товар #" + productId + " більше недоступний для замовлення");
            }
            if (!request.isConfirmPriceChange()
                    && entry.getAddedPrice() != null
                    && product.getPrice().compareTo(entry.getAddedPrice()) != 0) {
                priceChanges.add(new PriceChangedException.PriceChangeDetail(
                        product.getId(),
                        product.getName(),
                        entry.getAddedPrice(),
                        product.getPrice()
                ));
            }
            if (product.getStockQuantity() < entry.getQuantity()) {
                throw new OutOfStockException(
                        product.getId(),
                        product.getName(),
                        entry.getQuantity(),
                        product.getStockQuantity()
                );
            }
        }

        if (!priceChanges.isEmpty()) {
            throw new PriceChangedException(priceChanges);
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        Order order = Order.builder()
                .orderNumber(generateOrderNumber())
                .idempotencyKey(request.getIdempotencyKey().trim())
                .user(user)
                .status(OrderStatus.NEW)
                .paymentStatus(PaymentStatus.UNPAID)
                .shippingAddress(request.getShippingAddress().trim())
                .customerPhone(request.getCustomerPhone().trim())
                .comment(request.getComment() == null ? null : request.getComment().trim())
                .build();

        for (Long productId : sortedIds) {
            CartService.SessionCartEntry entry = cartEntries.get(productId);
            Product product = productMap.get(productId);

            product.decreaseStock(entry.getQuantity());
            BigDecimal currentUnitPrice = product.getPrice();
            BigDecimal lineTotal = currentUnitPrice.multiply(BigDecimal.valueOf(entry.getQuantity()));
            subtotal = subtotal.add(lineTotal);

            OrderItem item = OrderItem.builder()
                    .product(product)
                    .productNameSnapshot(product.getName())
                    .quantity(entry.getQuantity())
                    .unitPrice(currentUnitPrice)
                    .lineTotal(lineTotal)
                    .build();
            order.addItem(item);
        }

        BigDecimal discount = BigDecimal.ZERO;
        String appliedPromoCode = null;
        if (promoCodeStr != null && !promoCodeStr.isBlank()) {
            PromoCode promo = promoCodeRepository.findByCodeIgnoreCaseForUpdate(promoCodeStr.trim())
                    .orElseThrow(() -> new InvalidPromoCodeException("Промокод «" + promoCodeStr + "» не знайдено"));
            promoCodeService.validateBusinessRules(promo, subtotal, LocalDateTime.now());
            discount = promo.calculateDiscount(subtotal);
            promo.incrementUsage();
            appliedPromoCode = promo.getCode();
        }

        order.setSubtotalAmount(subtotal);
        order.setDiscountAmount(discount);
        order.setTotalAmount(subtotal.subtract(discount).max(BigDecimal.ZERO));
        order.setPromoCode(appliedPromoCode);

        Order saved = orderRepository.save(order);
        log.info("Order {} placed by user {} (total={} UAH, items={})",
                saved.getOrderNumber(), userId, saved.getTotalAmount(), saved.getItems().size());
        return toDetailDto(saved);
    }

    @Transactional(readOnly = true)
    public Page<OrderSummaryDto> getUserOrders(Long userId, int page, int size) {
        return orderRepository.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size))))
                .map(this::toSummaryDto);
    }

    @Transactional(readOnly = true)
    public Page<OrderSummaryDto> getAllOrdersForAdmin(OrderStatus statusFilter, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        Page<Order> orders = statusFilter == null
                ? orderRepository.findAllByOrderByCreatedAtDesc(pageable)
                : orderRepository.findByStatusOrderByCreatedAtDesc(statusFilter, pageable);
        return orders.map(this::toSummaryDto);
    }

    @Transactional(readOnly = true)
    public OrderDetailDto getOrderDetail(Long orderId, Long actorUserId, boolean isAdmin) {
        Order order = orderRepository.findWithDetailsById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Замовлення #" + orderId + " не знайдено"));
        if (!isAdmin && !order.getUser().getId().equals(actorUserId)) {
            throw new OrderAccessDeniedException("Ви не маєте доступу до чужого замовлення");
        }
        return toDetailDto(order);
    }

    @Transactional
    public OrderDetailDto cancelOrder(Long orderId, Long actorUserId, boolean isAdmin) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Замовлення #" + orderId + " не знайдено"));

        if (!isAdmin && !order.getUser().getId().equals(actorUserId)) {
            throw new OrderAccessDeniedException("Неможливо скасувати чуже замовлення");
        }
        if (!order.getStatus().isCancellable()) {
            throw new InvalidOrderStatusException(
                    "Замовлення у статусі «" + order.getStatus().getLabelUk() + "» не можна скасувати"
            );
        }

        restoreStockForOrder(order);
        order.setStatus(OrderStatus.CANCELLED);
        if (order.getPaymentStatus() == PaymentStatus.SIMULATED_PAID) {
            order.setPaymentStatus(PaymentStatus.REFUNDED_SIMULATED);
        }

        Order saved = orderRepository.saveAndFlush(order);
        log.info("Order {} cancelled by user {} (admin={}); stock restored", saved.getOrderNumber(), actorUserId, isAdmin);
        return toDetailDto(saved);
    }

    @Transactional
    public OrderDetailDto simulatePayment(Long orderId, Long actorUserId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Замовлення #" + orderId + " не знайдено"));

        if (!order.getUser().getId().equals(actorUserId)) {
            throw new OrderAccessDeniedException("Неможливо оплатити чуже замовлення");
        }
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.COMPLETED) {
            throw new InvalidOrderStatusException("Оплата недоступна для замовлення у статусі «" + order.getStatus().getLabelUk() + "»");
        }
        if (order.getPaymentStatus() == PaymentStatus.SIMULATED_PAID) {
            return toDetailDto(order);
        }

        order.setPaymentStatus(PaymentStatus.SIMULATED_PAID);
        return toDetailDto(orderRepository.saveAndFlush(order));
    }

    @Transactional
    public OrderDetailDto updateStatusByAdmin(Long orderId, OrderStatus targetStatus) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Замовлення #" + orderId + " не знайдено"));

        if (!order.getStatus().canTransitionTo(targetStatus)) {
            throw new InvalidOrderStatusException(
                    "Неприпустимий перехід статусу: «" + order.getStatus().getLabelUk()
                            + "» → «" + (targetStatus == null ? "null" : targetStatus.getLabelUk()) + "»"
            );
        }

        if (targetStatus == OrderStatus.CANCELLED) {
            restoreStockForOrder(order);
            if (order.getPaymentStatus() == PaymentStatus.SIMULATED_PAID) {
                order.setPaymentStatus(PaymentStatus.REFUNDED_SIMULATED);
            }
        }

        order.setStatus(targetStatus);
        Order saved = orderRepository.saveAndFlush(order);
        log.info("Admin updated order {} status to {}", saved.getOrderNumber(), targetStatus);
        return toDetailDto(saved);
    }

    private void restoreStockForOrder(Order order) {
        List<Long> productIds = order.getItems().stream()
                .map(i -> i.getProduct().getId())
                .distinct()
                .sorted()
                .toList();
        Map<Long, Product> lockedProducts = productRepository.findAllByIdInForUpdate(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        for (OrderItem item : order.getItems()) {
            Product product = lockedProducts.get(item.getProduct().getId());
            if (product != null) {
                product.restoreStock(item.getQuantity());
            }
        }
    }

    private String generateOrderNumber() {
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase(Locale.ROOT);
        return "PC-" + LocalDateTime.now().format(ORDER_NUM_FMT) + "-" + suffix;
    }

    private OrderSummaryDto toSummaryDto(Order o) {
        int itemsCount = o.getItems().stream().mapToInt(OrderItem::getQuantity).sum();
        return new OrderSummaryDto(
                o.getId(),
                o.getOrderNumber(),
                o.getUser().getName(),
                o.getUser().getEmail(),
                o.getStatus(),
                o.getStatus().getLabelUk(),
                o.getPaymentStatus(),
                o.getPaymentStatus().getLabelUk(),
                o.getTotalAmount(),
                itemsCount,
                o.getCreatedAt()
        );
    }

    private OrderDetailDto toDetailDto(Order o) {
        List<OrderItemDto> itemDtos = o.getItems().stream()
                .map(i -> new OrderItemDto(
                        i.getProduct().getId(),
                        i.getProductNameSnapshot(),
                        i.getQuantity(),
                        i.getUnitPrice(),
                        i.getLineTotal()
                ))
                .toList();

        boolean canPay = o.getPaymentStatus() == PaymentStatus.UNPAID
                && o.getStatus() != OrderStatus.CANCELLED
                && o.getStatus() != OrderStatus.COMPLETED;

        return new OrderDetailDto(
                o.getId(),
                o.getOrderNumber(),
                o.getUser().getName(),
                o.getUser().getEmail(),
                o.getStatus(),
                o.getStatus().getLabelUk(),
                o.getPaymentStatus(),
                o.getPaymentStatus().getLabelUk(),
                o.getSubtotalAmount(),
                o.getDiscountAmount(),
                o.getTotalAmount(),
                o.getPromoCode(),
                o.getShippingAddress(),
                o.getCustomerPhone(),
                o.getComment(),
                o.getCreatedAt(),
                o.getUpdatedAt(),
                o.getStatus().isCancellable(),
                canPay,
                itemDtos
        );
    }
}
