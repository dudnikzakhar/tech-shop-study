package ua.op.pcstore.exception;

import org.springframework.http.HttpStatus;

public class InvalidOrderStatusException extends DomainException {

    public InvalidOrderStatusException(String message) {
        super("INVALID_ORDER_STATUS", HttpStatus.CONFLICT, message);
    }
}
