package ua.op.pcstore.dto;

import java.math.BigDecimal;
import java.util.Map;

public record ProductDetailDto(
        Long id,
        String name,
        String model,
        Long categoryId,
        String categoryName,
        String categorySlug,
        Long manufacturerId,
        String manufacturerName,
        String description,
        String imageUrl,
        Map<String, String> specifications,
        BigDecimal price,
        BigDecimal oldPrice,
        int stockQuantity,
        boolean active,
        boolean featured,
        Long version
) {
    public boolean isInStock() {
        return active && stockQuantity > 0;
    }
}
