package ua.op.pcstore.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductFilterDto {
    private String q;
    private String category;
    private Long manufacturerId;
    private BigDecimal minPrice;
    private BigDecimal maxPrice;
    private boolean inStockOnly;
    private String sort = "newest";
    private int page = 0;
    private int size = 12;
}
