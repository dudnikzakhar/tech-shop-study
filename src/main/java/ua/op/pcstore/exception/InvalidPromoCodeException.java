package ua.op.pcstore.exception;

import org.springframework.http.HttpStatus;

public class InvalidPromoCodeException extends DomainException {

    public InvalidPromoCodeException(String message) {
        super("INVALID_PROMO_CODE", HttpStatus.BAD_REQUEST, message);
    }
}
