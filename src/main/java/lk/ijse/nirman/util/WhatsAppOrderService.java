package lk.ijse.nirman.util;

import java.awt.Desktop;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import lk.ijse.nirman.dto.BillDTO;
import lk.ijse.nirman.dto.BillItemDTO;

/**
 * Builds the "order placed" WhatsApp message for a customer and opens WhatsApp
 * with that message already typed in, addressed to the customer's number.
 *
 * It uses a wa.me click-to-chat link, so no WhatsApp Business account, API key
 * or extra library is needed: WhatsApp (desktop app or WhatsApp Web) opens with
 * the message ready and the cashier just presses Send.
 */
public final class WhatsAppOrderService {

    // ---- edit these to suit the shop ----
    private static final String SHOP_NAME = "Nirman Furniture";
    private static final String CURRENCY = "LKR";
    /** Country code added to local numbers such as 0771234567 (94 = Sri Lanka). */
    private static final String DEFAULT_COUNTRY_CODE = "94";

    // Emoji / symbols written as escapes so the source compiles the same in any IDE or encoding.
    private static final String WAVE = "\uD83D\uDC4B";        // waving hand
    private static final String HEART = "\u2764\uFE0F";       // red heart
    private static final String TIMES = "\u00D7";             // multiplication sign
    private static final String DASH = "\u2014";              // em dash

    private static final DecimalFormat MONEY =
            new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.US));
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private WhatsAppOrderService() {
    }

    /** The full message text for one order. */
    public static String buildMessage(BillDTO bill) {
        String name = isBlank(bill.getCustomerName()) ? "Customer" : bill.getCustomerName().trim();
        String date = bill.getOrderDate() == null ? "" : bill.getOrderDate().format(DATE);

        StringBuilder sb = new StringBuilder();
        sb.append("Hello ").append(name).append("! ").append(WAVE).append('\n');
        sb.append("Thank you for shopping with ").append(SHOP_NAME).append(".\n");
        sb.append("Your order has been successfully placed.\n");
        sb.append("Order Details\n\n");
        sb.append("* Order ID: ").append(bill.getOrderNo()).append('\n');
        sb.append("* Date: ").append(date).append("\n\n");

        sb.append("Items\n\n");
        for (BillItemDTO item : bill.getItems()) {
            sb.append(item.getItemNo()).append(". ")
              .append(item.getItemName()).append(' ').append(TIMES).append(' ').append(item.getQuantity())
              .append(' ').append(DASH).append(' ')
              .append(money(item.getLineTotal())).append('\n');
        }

        sb.append('\n');
        sb.append("Subtotal: ").append(money(bill.getSubtotal())).append('\n');
        sb.append("Discount: ").append(money(bill.getDiscount())).append('\n');
        sb.append("Grand Total: ").append(money(bill.getTotal())).append('\n');
        sb.append("Thank you for choosing ").append(SHOP_NAME).append("! ").append(HEART).append('\n');
        sb.append("Please contact us if you have any questions.");
        return sb.toString();
    }

    /**
     * Converts a phone number as stored in the system (e.g. 0771234567,
     * 077 123 4567, +94771234567) to the digits-only international form
     * WhatsApp needs (94771234567).
     *
     * @return the number, or null when it does not look like a valid phone number
     */
    public static String toInternationalPhone(String phone) {
        if (phone == null) {
            return null;
        }
        String digits = phone.replaceAll("\\D", "");
        if (digits.startsWith("00")) {                 // 0094771234567
            digits = digits.substring(2);
        } else if (digits.startsWith("0")) {           // 0771234567
            digits = DEFAULT_COUNTRY_CODE + digits.substring(1);
        } else if (digits.length() == 9) {             // 771234567
            digits = DEFAULT_COUNTRY_CODE + digits;
        }
        return digits.length() >= 11 && digits.length() <= 15 ? digits : null;
    }

    /** The wa.me link that opens a chat with the number and the message pre-filled. */
    public static URI buildLink(String internationalPhone, String message) {
        String text = URLEncoder.encode(message, StandardCharsets.UTF_8).replace("+", "%20");
        return URI.create("https://wa.me/0788341396" + internationalPhone + "?text=" + text);
    }

    /**
     * Opens WhatsApp for the given customer number with the message ready to send.
     *
     * @return false when this computer cannot open a browser/WhatsApp link
     */
    public static boolean open(String internationalPhone, String message) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(buildLink(internationalPhone, message));
                return true;
            }
        } catch (Exception ignored) {
            // the caller falls back to copying the message
        }
        return false;
    }

    private static String money(double amount) {
        return CURRENCY + " " + MONEY.format(amount);
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
