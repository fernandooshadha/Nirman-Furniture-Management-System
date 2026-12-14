package lk.ijse.nirman.dto;

/** A small id + display text pair, used to fill "link to order / purchase" dropdowns. */
public class RefDTO {

    private final int id;
    private final String label;

    public RefDTO(int id, String label) {
        this.id = id;
        this.label = label;
    }

    public int getId() { return id; }
    public String getLabel() { return label; }

    @Override
    public String toString() {
        return label;
    }
}
