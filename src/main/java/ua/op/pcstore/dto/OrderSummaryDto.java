package ua.op.pcstore.dto;

import ua.op.pcstore.domain.OrderStatus;
import ua.op.pcstore.domain.PaymentStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderSummaryDto(
        Long id,
        String orderNumber,
        String customerName,
        String customerEmail,
        OrderStatus status,
        String statusLabel,
        PaymentStatus paymentStatus,
        String paymentStatusLabel,
        BigDecimal totalAmount,
        int itemsCount,
        LocalDateTime createdAt
) {}
