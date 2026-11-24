package ua.op.pcstore.dto;

import ua.op.pcstore.domain.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PromoCodeDto(
        Long id,
        String code,
        DiscountType discountType,
        BigDecimal discountValue,
        BigDecimal minOrderAmount,
        int maxUses,
        int usedCount,
        LocalDateTime expiresAt,
        boolean active
) {}
