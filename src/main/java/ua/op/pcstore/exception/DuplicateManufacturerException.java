package ua.op.pcstore.exception;

import org.springframework.http.HttpStatus;

public class DuplicateManufacturerException extends DomainException {

    public DuplicateManufacturerException(String name) {
        super("DUPLICATE_MANUFACTURER", HttpStatus.CONFLICT, "Виробник «" + name + "» вже існує. Оберіть його зі списку.");
    }
}
