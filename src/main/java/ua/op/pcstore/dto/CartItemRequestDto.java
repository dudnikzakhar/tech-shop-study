package ua.op.pcstore.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItemRequestDto {

    @NotNull(message = "Ідентифікатор товару обов'язковий")
    private Long productId;

    @NotNull(message = "Кількість обов'язкова")
    @Min(value = 1, message = "Кількість має бути не менше 1")
    private Integer quantity;
}
