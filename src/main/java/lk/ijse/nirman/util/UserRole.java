package lk.ijse.nirman.util;

import java.util.EnumSet;
import java.util.Set;

/**
 * Every role the system knows about: its database id, display name, the dashboard it lands on
 * after login and the sidebar pages it may open. Add a new role here and it is available in the
 * Register screen, the login redirect and the sidebar automatically.
 */
public enum UserRole {

    ADMIN(1, "Admin", "Administrator", "Dashboard.fxml",
            EnumSet.allOf(Page.class)),

    CASHIER(2, "Cashier", "Cashier", "CashierDashboard.fxml",
            EnumSet.of(Page.HOME, Page.CUSTOMER, Page.ORDER, Page.PAYMENT,
                    Page.REPORT, Page.SETTINGS, Page.PROFILE)),

    INVENTORY(3, "Inventory Manager", "Inventory Manager", "InventoryDashboard.fxml",
            EnumSet.of(Page.HOME, Page.CATEGORY, Page.SUPPLIER, Page.FURNITURE,
                    Page.PURCHASE, Page.INVENTORY, Page.EXPENSES,
                    Page.SETTINGS, Page.PROFILE)),

    DELIVERY(4, "Delivery Coordinator", "Delivery Coordinator", "DeliveryDashboard.fxml",
            EnumSet.of(Page.HOME, Page.DELIVERY, Page.SETTINGS, Page.PROFILE));

    /** Pages that appear in the shared sidebar. */
    public enum Page {
        HOME, CATEGORY, SUPPLIER, FURNITURE, CUSTOMER, PURCHASE, ORDER,
        PAYMENT, INVENTORY, REPORT, DELIVERY, EXPENSES, SETTINGS, PROFILE
    }

    private final int roleId;
    private final String registerName;
    private final String displayName;
    private final String homeView;
    private final Set<Page> pages;

    UserRole(int roleId, String registerName, String displayName, String homeView, Set<Page> pages) {
        this.roleId = roleId;
        this.registerName = registerName;
        this.displayName = displayName;
        this.homeView = homeView;
        this.pages = pages;
    }

    public int getRoleId() {
        return roleId;
    }

    /** Name shown in the Register drop-down and stored in the roles table. */
    public String getRegisterName() {
        return registerName;
    }

    /** Name shown in the page headers. */
    public String getDisplayName() {
        return displayName;
    }

    /** FXML file (inside /lk/ijse/nirman/view/) opened right after login. */
    public String getHomeView() {
        return NavigationUtil.VIEW_PATH + homeView;
    }

    public boolean canOpen(Page page) {
        return pages.contains(page);
    }

    /** @return the role with this id, or null when the id is unknown */
    public static UserRole fromId(int roleId) {
        for (UserRole role : values()) {
            if (role.roleId == roleId) {
                return role;
            }
        }
        return null;
    }

    /** @return the role with this register name, or null when it is unknown */
    public static UserRole fromRegisterName(String name) {
        if (name == null) {
            return null;
        }
        for (UserRole role : values()) {
            if (role.registerName.equalsIgnoreCase(name.trim())) {
                return role;
            }
        }
        return null;
    }

    /** Role of the signed-in user, or null when nobody is signed in / the role is unknown. */
    public static UserRole current() {
        return SessionManager.isLoggedIn() ? fromId(SessionManager.getCurrentRoleId()) : null;
    }

    /** Header text for the signed-in user, e.g. "Administrator". */
    public static String currentDisplayName() {
        UserRole role = current();
        return role == null ? "Staff" : role.displayName;
    }
}
