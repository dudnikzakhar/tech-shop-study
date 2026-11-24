package ua.op.pcstore.dto;

import java.math.BigDecimal;

public record CartItemViewDto(
        Long productId,
        String name,
        String model,
        String imageUrl,
        BigDecimal currentPrice,
        BigDecimal addedPrice,
        boolean priceChanged,
        int quantity,
        int availableStock,
        BigDecimal lineTotal
) {}
