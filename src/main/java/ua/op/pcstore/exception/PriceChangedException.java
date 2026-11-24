package ua.op.pcstore.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.util.List;

@Getter
public class PriceChangedException extends DomainException {

    public record PriceChangeDetail(Long productId, String productName, BigDecimal oldPrice, BigDecimal newPrice) {}

    private final List<PriceChangeDetail> changes;

    public PriceChangedException(List<PriceChangeDetail> changes) {
        super(
                "PRICE_CHANGED",
                HttpStatus.CONFLICT,
                "Ціна окремих товарів у кошику змінилася після додавання. Перевірте оновлені ціни та підтвердіть замовлення."
        );
        this.changes = List.copyOf(changes);
    }
}
