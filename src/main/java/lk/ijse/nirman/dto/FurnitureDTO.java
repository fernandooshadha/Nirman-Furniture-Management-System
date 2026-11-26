package lk.ijse.nirman.dto;

public class FurnitureDTO {

    private int furnitureId;
    private String code;
    private String name;
    private int categoryId;
    private String categoryName;
    private String brand;
    private String description;
    private double costPrice;
    private double price;          
    private int quantity;          
    private int reorderLevel;
    private String imagePath;
    private String status;         

    public FurnitureDTO() {
    }

    public FurnitureDTO(int furnitureId, String code, String name, int categoryId,
                        String categoryName, String brand, String description,
                        double costPrice, double price, int quantity,
                        int reorderLevel, String imagePath, String status) {
        this.furnitureId = furnitureId;
        this.code = code;
        this.name = name;
        this.categoryId = categoryId;
        this.categoryName = categoryName;
        this.brand = brand;
        this.description = description;
        this.costPrice = costPrice;
        this.price = price;
        this.quantity = quantity;
        this.reorderLevel = reorderLevel;
        this.imagePath = imagePath;
        this.status = status;
    }

    public int getFurnitureId() {
        return furnitureId;
    }

    public void setFurnitureId(int furnitureId) {
        this.furnitureId = furnitureId;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public int getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(int categoryId) {
        this.categoryId = categoryId;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getCostPrice() {
        return costPrice;
    }

    public void setCostPrice(double costPrice) {
        this.costPrice = costPrice;
    }

    public double getPrice() {
        return price;
    }

    public void setPrice(double price) {
        this.price = price;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    public String getImagePath() {
        return imagePath;
    }

    public void setImagePath(String imagePath) {
        this.imagePath = imagePath;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    

    @Override
    public String toString() {
        return "FurnitureDTO{" + "furnitureId=" + furnitureId + ", code=" + code + ", name=" + name
                + ", category=" + categoryName + ", brand=" + brand + ", price=" + price
                + ", quantity=" + quantity + ", status=" + status + '}';
    }
}