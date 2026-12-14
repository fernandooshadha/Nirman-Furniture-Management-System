package lk.ijse.nirman.guide;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import lk.ijse.nirman.util.UserRole;
import lk.ijse.nirman.util.UserRole.Page;

/**
 * Everything the assistant says. The tour is built from the signed-in user's role, so people only
 * hear about pages they can actually open. Edit the texts here; no other file needs to change.
 *
 * The "Ask me" box is a plain keyword matcher over {@link #FAQ}: it works offline and answers
 * instantly. (It is not a language model. See {@link #answer} if you want to plug one in later.)
 */
public final class GuideContent {

    private GuideContent() {
    }

    // ============================================================ tour

    public static List<GuideStep> stepsFor(UserRole role, String firstName) {
        List<GuideStep> steps = new ArrayList<>();

        steps.add(new GuideStep("Welcome, " + firstName + "!",
                "I'm your Nirman assistant. I'll show you around in about a minute. "
                        + "You're signed in as " + role.getDisplayName() + ", so I'll only cover the pages you can use. "
                        + dayToDay(role),
                Arrays.asList(Page.HOME)));

        add(steps, role, "Set up your catalogue",
                "Category groups your furniture (sofas, beds, tables). Supplier keeps the details of the people "
                        + "you buy from. Furniture is the product list itself: code, cost and selling price, photo and "
                        + "the reorder level that triggers low-stock alerts. Add categories first, because every "
                        + "furniture item belongs to one.",
                Page.CATEGORY, Page.SUPPLIER, Page.FURNITURE);

        add(steps, role, "Customers",
                "Save a customer's contact details once, then pick them whenever you create an order.",
                Page.CUSTOMER);

        add(steps, role, "Purchases",
                "Record stock you buy from a supplier. Saving a purchase adds the quantities to your stock "
                        + "automatically.",
                Page.PURCHASE);

        add(steps, role, "Orders",
                "Create a sale: choose the customer, add furniture to the cart, apply a discount if needed and "
                        + "save. After that you can print the customer's bill or open a WhatsApp message for them.",
                Page.ORDER);

        add(steps, role, "Payments",
                "Record money received against an order. Part-payments are fine: the remaining balance is "
                        + "tracked for you, and you can't take more than is still owed.",
                Page.PAYMENT);

        add(steps, role, "Inventory",
                "See live stock levels and the history of every stock movement. You can adjust stock and set each "
                        + "item's reorder level; items at or below it are flagged as low stock.",
                Page.INVENTORY);

        add(steps, role, "Reports",
                "Sales, top sellers, purchases, payments, stock and deliveries for any date range. Export to CSV, "
                        + "or select an order row and press Print Bill.",
                Page.REPORT);

        add(steps, role, "Deliveries",
                "Schedule a delivery for an order, set the address and charge, then move its status from "
                        + "Scheduled to In Transit to Delivered.",
                Page.DELIVERY);

        add(steps, role, "Expenses",
                "Record running costs such as rent, electricity, water, transport and salaries so you can see "
                        + "where the money goes.",
                Page.EXPENSES);

        add(steps, role, "Settings and Profile",
                "In Settings you can switch between the Light and Dark theme and manage your notifications. "
                        + "In Profile you can update your contact details, photo and password.",
                Page.SETTINGS, Page.PROFILE);

        steps.add(new GuideStep("You're all set!",
                "That's the tour. I won't pop up again the next time you sign in. If you ever want a refresher, "
                        + "open Settings and press \"Replay guide\". You can also type a question below and I'll "
                        + "point you in the right direction.",
                new ArrayList<Page>()));

        return steps;
    }

    private static String dayToDay(UserRole role) {
        switch (role) {
            case ADMIN:
                return "You can open every page, so you can look after the whole shop.";
            case CASHIER:
                return "Your day-to-day is Customer, then Order, then Payment, plus Report for printing bills.";
            case INVENTORY:
                return "Your day-to-day is Furniture, Purchase and Inventory.";
            case DELIVERY:
                return "Your day-to-day is the Delivery page.";
            default:
                return "";
        }
    }

    /** Adds a step only when the role can open at least one of the pages; lights up only the allowed ones. */
    private static void add(List<GuideStep> steps, UserRole role, String title, String message, Page... pages) {
        List<Page> allowed = new ArrayList<>();
        for (Page p : pages) {
            if (role.canOpen(p)) {
                allowed.add(p);
            }
        }
        if (!allowed.isEmpty()) {
            steps.add(new GuideStep(title, message, allowed));
        }
    }

    // ============================================================ ask me

    private static final class Faq {
        final Page page;          // null = not tied to a page
        final String[] keywords;
        final String answer;

        Faq(Page page, String answer, String... keywords) {
            this.page = page;
            this.answer = answer;
            this.keywords = keywords;
        }
    }

    private static final List<Faq> FAQ = Arrays.asList(
            new Faq(Page.ORDER,
                    "Open Order, choose the customer, add furniture to the cart, apply a discount if you need one "
                            + "and save the order. Then you can print the bill or open a WhatsApp message for the customer.",
                    "order", "sale", "sell", "cart", "discount", "new sale"),
            new Faq(Page.REPORT,
                    "To print a bill, open Report, select an order row (Sales, Payment or Delivery report) and press "
                            + "Print Bill. The PDF is saved in the NirmanBills folder in your home folder and opens "
                            + "automatically. The Order page can print a bill by order number too.",
                    "bill", "invoice", "receipt", "print"),
            new Faq(Page.ORDER,
                    "On the Order page, use the WhatsApp option. WhatsApp opens with the order message already "
                            + "written for the customer; you just press Send.",
                    "whatsapp", "message the customer", "send to customer"),
            new Faq(Page.FURNITURE,
                    "Open Furniture to add or edit products: code, category, cost and selling price, photo and the "
                            + "reorder level. Create the category first on the Category page.",
                    "furniture", "product", "item", "add stock item", "price", "photo", "image"),
            new Faq(Page.CATEGORY,
                    "Open Category to add the groups your furniture belongs to (sofas, beds, tables...). Every "
                            + "furniture item needs a category.",
                    "category", "categories", "group"),
            new Faq(Page.INVENTORY,
                    "Open Inventory to see stock levels and the history of stock movements, adjust stock and set the "
                            + "reorder level. Items at or below the reorder level are flagged. Admins and Inventory "
                            + "Managers also get a low-stock alert at sign-in (you can turn it off in Settings).",
                    "stock", "inventory", "low", "reorder", "out of stock", "adjust", "quantity"),
            new Faq(Page.CUSTOMER,
                    "Open Customer to add or edit customer details. Once saved, you can pick the customer when "
                            + "creating an order.",
                    "customer", "client", "buyer"),
            new Faq(Page.SUPPLIER,
                    "Open Supplier to keep the details of the people you buy stock from. You choose a supplier when "
                            + "you record a purchase.",
                    "supplier", "vendor"),
            new Faq(Page.PURCHASE,
                    "Open Purchase to record stock bought from a supplier. Saving it adds the quantities to your "
                            + "stock automatically.",
                    "purchase", "buy", "bought", "restock"),
            new Faq(Page.PAYMENT,
                    "Open Payment, pick the order and enter the amount received. Part-payments are fine; the balance "
                            + "is shown and you can't enter more than is still owed.",
                    "payment", "pay", "paid", "balance", "owe", "outstanding", "installment"),
            new Faq(Page.DELIVERY,
                    "Open Delivery to schedule a delivery for an order, set the address and charge, and update the "
                            + "status as it moves from Scheduled to In Transit to Delivered.",
                    "deliver", "transport order", "dispatch", "shipping"),
            new Faq(Page.REPORT,
                    "Open Report, choose the report type and date range, and press Generate. Use Export CSV to open "
                            + "it in Excel.",
                    "report", "export", "csv", "excel", "profit", "sales", "top selling"),
            new Faq(Page.EXPENSES,
                    "Open Expenses to record running costs such as rent, electricity, water, transport and salaries.",
                    "expense", "rent", "electricity", "salary", "salaries", "cost"),
            new Faq(Page.SETTINGS,
                    "Open Settings to choose the Light or Dark theme and manage your notifications.",
                    "theme", "dark", "light", "appearance", "notification", "setting", "alert"),
            new Faq(Page.PROFILE,
                    "Open Profile to update your email, phone, address, photo and password.",
                    "profile", "password", "picture", "avatar", "my details", "email"),
            new Faq(null,
                    "Use the Logout button at the top right of any page.",
                    "logout", "log out", "sign out", "signout"),
            new Faq(Page.SETTINGS,
                    "Open Settings and press \"Replay guide\" any time you want the tour again.",
                    "guide", "tour", "tutorial", "help", "replay", "how do i use"));

    /**
     * Answers a free-text question. Matching is by keywords, so it is fast and works offline.
     * To use a real language model instead, replace the body of this method with a call to it
     * (do that from a backend you control; do not ship an API key inside the desktop app).
     */
    public static String answer(UserRole role, String question) {
        String q = question == null ? "" : question.toLowerCase(Locale.ROOT);

        Faq best = null;
        int bestScore = 0;
        for (Faq faq : FAQ) {
            int score = 0;
            for (String k : faq.keywords) {
                if (q.contains(k)) {
                    score += k.length() >= 5 ? 2 : 1;   // longer keywords are more specific
                }
            }
            if (score > bestScore) {
                bestScore = score;
                best = faq;
            }
        }

        if (best == null) {
            return "I'm not sure about that one. Try asking about orders, bills, furniture, stock, customers, "
                    + "payments, deliveries, reports or settings.";
        }
        if (best.page != null && role != null && !role.canOpen(best.page)) {
            return "That's handled on the " + pageName(best.page) + " page, which your role (" + role.getDisplayName()
                    + ") can't open. Ask an Administrator if you need something done there.";
        }
        return best.answer;
    }

    private static String pageName(Page page) {
        String n = page.name();
        return n.charAt(0) + n.substring(1).toLowerCase(Locale.ROOT);
    }
}
