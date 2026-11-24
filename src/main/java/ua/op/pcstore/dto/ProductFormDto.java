package ua.op.pcstore.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductFormDto {

    private Long id;

    @NotBlank(message = "Назва товару обов'язкова")
    @Size(max = 200, message = "Назва не може перевищувати 200 символів")
    private String name;

    @NotBlank(message = "Модель / артикул обов'язкові")
    @Size(max = 100, message = "Модель не може перевищувати 100 символів")
    private String model;

    @NotNull(message = "Оберіть категорію")
    private Long categoryId;

    private Long manufacturerId;

    @Size(max = 100, message = "Назва виробника не може перевищувати 100 символів")
    private String newManufacturerName;

    @Size(max = 4000, message = "Опис не може перевищувати 4000 символів")
    private String description;

    @Size(max = 300, message = "Шлях до зображення занадто довгий")
    private String imageUrl = "/images/cpu.svg";

    @NotNull(message = "Вкажіть ціну")
    @DecimalMin(value = "0.01", message = "Ціна має бути більшою за 0")
    private BigDecimal price;

    @DecimalMin(value = "0.01", message = "Стара ціна має бути більшою за 0")
    private BigDecimal oldPrice;

    @NotNull(message = "Вкажіть залишок на складі")
    @Min(value = 0, message = "Залишок не може бути від'ємним")
    private Integer stockQuantity = 0;

    private boolean active = true;

    private boolean featured = false;

    private String specificationsText;

    private Long version;
}
