package ua.op.pcstore.domain;

public enum PaymentStatus {
    UNPAID("Не оплачено"),
    SIMULATED_PAID("Оплачено (навчальний симулятор)"),
    REFUNDED_SIMULATED("Повернено (навчальний симулятор)");

    private final String labelUk;

    PaymentStatus(String labelUk) {
        this.labelUk = labelUk;
    }

    public String getLabelUk() {
        return labelUk;
    }
}
