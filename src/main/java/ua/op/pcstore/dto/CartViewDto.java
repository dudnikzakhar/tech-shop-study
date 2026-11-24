package ua.op.pcstore.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartViewDto(
        List<CartItemViewDto> items,
        int totalItemsCount,
        BigDecimal subtotalAmount,
        String promoCode,
        BigDecimal discountAmount,
        BigDecimal totalAmount,
        boolean hasPriceChanges,
        String promoWarning
) {}
