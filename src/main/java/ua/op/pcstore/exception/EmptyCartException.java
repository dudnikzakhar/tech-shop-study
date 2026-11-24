package ua.op.pcstore.exception;

import org.springframework.http.HttpStatus;

public class EmptyCartException extends DomainException {

    public EmptyCartException() {
        super("EMPTY_CART", HttpStatus.BAD_REQUEST, "Кошик порожній. Додайте хоча б один товар перед оформленням.");
    }
}
