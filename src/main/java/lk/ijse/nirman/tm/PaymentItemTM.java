package lk.ijse.nirman.tm;

import java.math.BigDecimal;

/** One order line shown on the Payment page. Getter names match PropertyValueFactory keys. */
public class PaymentItemTM {
    private final int no;
    private final String itemName;
    private final int quantity;
    private final BigDecimal unitPrice;

    public PaymentItemTM(int no, String itemName, int quantity, BigDecimal unitPrice) {
        this.no = no;
        this.itemName = itemName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public int getNo() { return no; }
    public String getItemName() { return itemName; }
    public int getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getTotal() { return unitPrice.multiply(BigDecimal.valueOf(quantity)); }
}
