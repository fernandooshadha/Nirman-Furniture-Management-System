package lk.ijse.nirman.dto;

/** One line of a bill. Property names are the field names used in Bill.jrxml. */
public class BillItemDTO {

    private int itemNo;
    private String code;
    private String itemName;
    private int quantity;
    private double unitPrice;

    public BillItemDTO(int itemNo, String code, String itemName, int quantity, double unitPrice) {
        this.itemNo = itemNo;
        this.code = code;
        this.itemName = itemName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
    }

    public int getItemNo() { return itemNo; }
    public String getCode() { return code; }
    public String getItemName() { return itemName; }
    public int getQuantity() { return quantity; }
    public double getUnitPrice() { return unitPrice; }
    public double getLineTotal() { return quantity * unitPrice; }
}
