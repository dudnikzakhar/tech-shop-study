package ua.op.pcstore.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CheckoutRequestDto {

    @NotBlank(message = "Ключ ідемпотентності обов'язковий")
    @Size(max = 64)
    private String idempotencyKey;

    @NotBlank(message = "Вкажіть адресу доставки")
    @Size(min = 5, max = 300, message = "Адреса доставки має містити від 5 до 300 символів")
    private String shippingAddress;

    @NotBlank(message = "Вкажіть контактний телефон")
    @Pattern(regexp = "^\\+?[0-9\\s\\-()]{10,25}$", message = "Некоректний формат номера телефону")
    private String customerPhone;

    @Size(max = 500, message = "Коментар не може перевищувати 500 символів")
    private String comment;

    private boolean confirmPriceChange = false;
}
