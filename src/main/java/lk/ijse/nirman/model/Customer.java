package lk.ijse.nirman.model;

public class Customer extends Person implements Deletable {

    private String email;
    private boolean deleted;

    public Customer() {
    }

    public Customer(int personId, String name, String phone,
                    String address, String email) {

        super(personId, name, phone, address);
        this.email = email;
        this.deleted = false;
    }

    public Customer(String email) {
        this.email = email;
        this.deleted = false;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    @Override
    public void softDelete() {
        this.deleted = true;
    }

    @Override
    public void restore() {
        this.deleted = false;
    }

    @Override
    public boolean isDeleted() {
        return deleted;
    }

    public void displayDetails() {
        System.out.println("Customer ID : " + getPersonId());
        System.out.println("Name        : " + getName());
        System.out.println("Phone       : " + getPhone());
        System.out.println("Email       : " + email);
        System.out.println("Address     : " + getAddress());
        System.out.println("Deleted     : " + deleted);
    }

    @Override
    public String toString() {
        return "Customer{" +
                "customerId=" + getPersonId() +
                ", name='" + getName() + '\'' +
                ", phone='" + getPhone() + '\'' +
                ", email='" + email + '\'' +
                ", address='" + getAddress() + '\'' +
                ", deleted=" + deleted +
                '}';
    }
}
