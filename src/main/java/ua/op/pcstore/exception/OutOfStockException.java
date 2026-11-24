package ua.op.pcstore.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public class OutOfStockException extends DomainException {

    private final Long productId;
    private final String productName;
    private final int requested;
    private final int available;

    public OutOfStockException(Long productId, String productName, int requested, int available) {
        super(
                "OUT_OF_STOCK",
                HttpStatus.CONFLICT,
                available == 0
                        ? "Товар «" + productName + "» наразі відсутній на складі"
                        : "Недостатньо товару «" + productName + "»: запитано " + requested + ", доступно " + available
        );
        this.productId = productId;
        this.productName = productName;
        this.requested = requested;
        this.available = available;
    }
}
