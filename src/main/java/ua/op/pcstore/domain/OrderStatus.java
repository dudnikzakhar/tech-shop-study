package ua.op.pcstore.domain;

public enum OrderStatus {
    NEW("Нове"),
    CONFIRMED("Підтверджено"),
    SHIPPED("Відправлено"),
    COMPLETED("Виконано"),
    CANCELLED("Скасовано");

    private final String labelUk;

    OrderStatus(String labelUk) {
        this.labelUk = labelUk;
    }

    public String getLabelUk() {
        return labelUk;
    }

    public boolean canTransitionTo(OrderStatus target) {
        if (target == null || this == target) {
            return false;
        }
        return switch (this) {
            case NEW -> target == CONFIRMED || target == CANCELLED;
            case CONFIRMED -> target == SHIPPED || target == CANCELLED;
            case SHIPPED -> target == COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
    }

    public boolean isCancellable() {
        return this == NEW || this == CONFIRMED;
    }
}
