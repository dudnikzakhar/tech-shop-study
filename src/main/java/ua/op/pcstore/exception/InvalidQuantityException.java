package ua.op.pcstore.exception;

import org.springframework.http.HttpStatus;

public class InvalidQuantityException extends DomainException {

    public InvalidQuantityException(String message) {
        super("INVALID_QUANTITY", HttpStatus.BAD_REQUEST, message);
    }
}
