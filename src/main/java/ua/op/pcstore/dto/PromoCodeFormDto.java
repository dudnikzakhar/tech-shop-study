package ua.op.pcstore.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;
import ua.op.pcstore.domain.DiscountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PromoCodeFormDto {

    @NotBlank(message = "Вкажіть код промокоду")
    @Size(min = 3, max = 50, message = "Код має містити від 3 до 50 символів")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$", message = "Дозволено лише латинські літери, цифри, дефіс та підкреслення")
    private String code;

    @NotNull(message = "Оберіть тип знижки")
    private DiscountType discountType = DiscountType.PERCENTAGE;

    @NotNull(message = "Вкажіть розмір знижки")
    @DecimalMin(value = "0.01", message = "Знижка має бути більшою за 0")
    private BigDecimal discountValue;

    @NotNull(message = "Вкажіть мінімальну суму замовлення")
    @DecimalMin(value = "0.00", message = "Мінімальна сума не може бути від'ємною")
    private BigDecimal minOrderAmount = BigDecimal.ZERO;

    @NotNull(message = "Вкажіть ліміт використань")
    @Min(value = 1, message = "Ліміт використань має бути не менше 1")
    private Integer maxUses = 50;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime expiresAt;

    private boolean active = true;
}
