package ua.op.pcstore.exception;

import org.springframework.http.HttpStatus;

public class DuplicateEmailException extends DomainException {

    public DuplicateEmailException(String email) {
        super("DUPLICATE_EMAIL", HttpStatus.CONFLICT, "Користувач з email " + email + " вже зареєстрований");
    }
}
