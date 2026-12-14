package lk.ijse.nirman.tm;


public class CartItemTM {

    private int no;
    private String furnitureId;
    private String itemName;
    private String category;
    private double unitPrice;
    private int qty;

    public CartItemTM(int no, String furnitureId, String itemName, String category,
                      double unitPrice, int qty) {
        this.no = no;
        this.furnitureId = furnitureId;
        this.itemName = itemName;
        this.category = category;
        this.unitPrice = unitPrice;
        this.qty = qty;
    }

    public int getNo() { return no; }
    public void setNo(int no) { this.no = no; }

    public String getFurnitureId() { return furnitureId; }

    public String getItemName() { return itemName; }

    public String getCategory() { return category; }

    public double getUnitPrice() { return unitPrice; }

    public int getQty() { return qty; }
    public void setQty(int qty) { this.qty = qty; }

    public double getTotal() { return unitPrice * qty; }
}