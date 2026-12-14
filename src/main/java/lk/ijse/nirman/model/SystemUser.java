package lk.ijse.nirman.model;

public class SystemUser extends Person {

    private String username;
    private String passwordHash;
    private int roleId;
    private String status;

    public SystemUser() {
    }

    public SystemUser(String username, String passwordHash,
                      int roleId, String status,
                      int personId, String name,
                      String phone, String address) {

        super(personId, name, phone, address);
        this.username = username;
        this.passwordHash = passwordHash;
        this.roleId = roleId;
        this.status = status;
    }

    public SystemUser(String username, String passwordHash,
                      int roleId, String status) {

        this.username = username;
        this.passwordHash = passwordHash;
        this.roleId = roleId;
        this.status = status;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public int getRoleId() {
        return roleId;
    }

    public void setRoleId(int roleId) {
        this.roleId = roleId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public void changePassword(String newPasswordHash) {
        this.passwordHash = newPasswordHash;
    }

    public boolean isActive() {
        return "ACTIVE".equalsIgnoreCase(status);
    }

    public void displayDetails() {
        System.out.println("User ID   : " + getPersonId());
        System.out.println("Username  : " + username);
        System.out.println("Full Name : " + getName());
        System.out.println("Role ID   : " + roleId);
        System.out.println("Status    : " + status);
    }

    @Override
    public String toString() {
        return "SystemUser{" + "username=" + username + ", passwordHash=" + passwordHash + ", roleId=" + roleId + ", status=" + status + '}';
    }
}
