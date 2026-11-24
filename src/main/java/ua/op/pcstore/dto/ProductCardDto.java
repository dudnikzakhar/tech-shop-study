package ua.op.pcstore.dto;

import java.math.BigDecimal;

public record ProductCardDto(
        Long id,
        String name,
        String model,
        String categoryName,
        String categorySlug,
        String manufacturerName,
        String imageUrl,
        BigDecimal price,
        BigDecimal oldPrice,
        int stockQuantity,
        boolean active,
        boolean featured
) {
    public boolean isInStock() {
        return active && stockQuantity > 0;
    }

    public boolean hasDiscount() {
        return oldPrice != null && oldPrice.compareTo(price) > 0;
    }
}
