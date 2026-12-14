package lk.ijse.nirman.tm;

import java.math.BigDecimal;

/** One previous payment of an order. Getter names match PropertyValueFactory keys. */
public class PaymentHistoryTM {
    private final String date;
    private final String method;
    private final BigDecimal amount;
    private final String reference;

    public PaymentHistoryTM(String date, String method, BigDecimal amount, String reference) {
        this.date = date;
        this.method = method;
        this.amount = amount;
        this.reference = reference;
    }

    public String getDate() { return date; }
    public String getMethod() { return method; }
    public BigDecimal getAmount() { return amount; }
    public String getReference() { return reference; }
}
