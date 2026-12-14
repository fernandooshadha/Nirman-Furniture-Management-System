package lk.ijse.nirman.model;

public class Furniture implements Deletable {

    private int furnitureId;
    private String code;
    private String name;
    private int categoryId;
    private String description;
    private double costPrice;
    private double sellingPrice;
    private int reorderLevel;
    private boolean deleted;

    public Furniture() {
    }

    public Furniture(int furnitureId, String code, String name,
                     int categoryId, String description,
                     double costPrice, double sellingPrice,
                     int reorderLevel) {

        this.furnitureId = furnitureId;
        this.code = code;
        this.name = name;
        this.categoryId = categoryId;
        this.description = description;
        this.costPrice = costPrice;
        this.sellingPrice = sellingPrice;
        this.reorderLevel = reorderLevel;
        this.deleted = false;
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

    public double getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(double sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    @Override
    public void softDelete() {
        deleted = true;
    }

    @Override
    public void restore() {
        deleted = false;
    }

    @Override
    public boolean isDeleted() {
        return deleted;
    }

    @Override
    public String toString() {
        return "Furniture{" + "furnitureId=" + furnitureId + ", code=" + code + ", name=" + name + ", categoryId=" + categoryId + ", description=" + description + ", costPrice=" + costPrice + ", sellingPrice=" + sellingPrice + ", reorderLevel=" + reorderLevel + ", deleted=" + deleted + '}';
    }
}
