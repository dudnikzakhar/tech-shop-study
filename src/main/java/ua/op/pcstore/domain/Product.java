package ua.op.pcstore.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Entity
@Table(
        name = "products",
        check = {
                @CheckConstraint(name = "chk_products_stock_non_negative", constraint = "stock_quantity >= 0"),
                @CheckConstraint(name = "chk_products_price_non_negative", constraint = "price >= 0")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 200)
    private String name;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String model;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "manufacturer_id", nullable = false)
    private Manufacturer manufacturer;

    @Column(length = 4000)
    private String description;

    @Column(name = "image_url", length = 300)
    private String imageUrl;

    @ElementCollection
    @CollectionTable(name = "product_specifications", joinColumns = @JoinColumn(name = "product_id"))
    @MapKeyColumn(name = "spec_name", length = 100)
    @Column(name = "spec_value", nullable = false, length = 500)
    @Builder.Default
    private Map<String, String> specifications = new LinkedHashMap<>();

    @NotNull
    @DecimalMin("0.00")
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal price;

    @DecimalMin("0.00")
    @Column(name = "old_price", precision = 19, scale = 2)
    private BigDecimal oldPrice;

    @NotNull
    @Min(0)
    @Column(name = "stock_quantity", nullable = false)
    @Builder.Default
    private Integer stockQuantity = 0;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(nullable = false)
    @Builder.Default
    private boolean featured = false;

    @Version
    @Column(nullable = false)
    private Long version;

    public boolean hasEnoughStock(int requestedQuantity) {
        return active && requestedQuantity > 0 && stockQuantity != null && stockQuantity >= requestedQuantity;
    }

    public void decreaseStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Кількість списання має бути більшою за 0");
        }
        if (stockQuantity == null || stockQuantity < quantity) {
            throw new IllegalStateException("Недостатньо товару на складі: " + name);
        }
        this.stockQuantity -= quantity;
    }

    public void restoreStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Кількість повернення має бути більшою за 0");
        }
        this.stockQuantity = (this.stockQuantity == null ? 0 : this.stockQuantity) + quantity;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Product other)) return false;
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
