package ua.op.pcstore.exception;

import org.springframework.http.HttpStatus;

public class OrderAccessDeniedException extends DomainException {

    public OrderAccessDeniedException(String message) {
        super("ACCESS_DENIED", HttpStatus.FORBIDDEN, message);
    }
}
