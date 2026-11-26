package lk.ijse.nirman.model;

public abstract class Person {

    private int personId;
    private String name;
    private String phone;
    private String address;

    public Person() {
    }

    public Person(int personId, String name, String phone, String address) {
        this.personId = personId;
        this.name = name;
        this.phone = phone;
        this.address = address;
    }

    public int getPersonId() {
        return personId;
    }

    public void setPersonId(int personId) {
        this.personId = personId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    @Override
    public String toString() {
        return "Person{" + "personId=" + personId + ", name=" + name + ", phone=" + phone + ", address=" + address + '}';
    }

}
