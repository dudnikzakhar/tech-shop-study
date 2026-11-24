package ua.op.pcstore.dto;

import ua.op.pcstore.domain.OrderStatus;
import ua.op.pcstore.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderDetailDto(
        Long id,
        String orderNumber,
        String customerName,
        String customerEmail,
        OrderStatus status,
        String statusLabel,
        PaymentStatus paymentStatus,
        String paymentStatusLabel,
        BigDecimal subtotalAmount,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        String promoCode,
        String shippingAddress,
        String customerPhone,
        String comment,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        boolean cancellable,
        boolean canSimulatePayment,
        List<OrderItemDto> items
) {}
