package lk.ijse.nirman.util;

import java.awt.Desktop;
import java.io.File;
import java.io.InputStream;
import java.text.DecimalFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import lk.ijse.nirman.dao.BillDAO;
import lk.ijse.nirman.dto.BillDTO;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRBeanCollectionDataSource;

/**
 * Builds the customer bill for an order with JasperReports (template:
 * /report/Bill.jrxml) and saves it as a PDF.
 *
 * NOTE: the template format must match the JasperReports version in pom.xml.
 * Bill.jrxml is in the 7.x format (saved by Jaspersoft Studio 7).
 */
public final class BillPrinter {

    // ---- shop details printed at the top of every bill: edit these ----
    private static final String SHOP_NAME = "Nirman Furniture";
    private static final String SHOP_ADDRESS = "No. 54, Willorawatta, Moratuwa";
    private static final String SHOP_CONTACT = "Tel: 078 834 1396   |   nirman@gmail.com";

    private static final String TEMPLATE = "/report/Bill.jrxml";
    private static final String HEADER_IMAGE = "/report/images/nirman-header.png";
    private static final String WATERMARK_IMAGE = "/report/images/bill-watermark.png"; // faint picture behind the bill (0.4 opacity)
    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd  HH:mm");
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private static JasperReport compiled; // compiling is slow, so do it once

    private BillPrinter() {
    }

    /**
     * Creates the PDF bill for an order and returns the file
     * (saved in the user's home folder under NirmanBills).
     */
    public static File generate(int orderId) throws Exception {

        BillDTO bill = new BillDAO().getBill(orderId);
        if (bill == null) {
            throw new IllegalArgumentException("Order " + String.format("ORD-%05d", orderId) + " was not found.");
        }
        if (bill.getItems().isEmpty()) {
            throw new IllegalArgumentException("Order " + bill.getOrderNo() + " has no items.");
        }

        Map<String, Object> params = new HashMap<>();
        params.put("shopName", SHOP_NAME);
        params.put("shopAddress", SHOP_ADDRESS);
        params.put("shopContact", SHOP_CONTACT);
        params.put("orderNo", bill.getOrderNo());
        params.put("orderDate", bill.getOrderDate() == null ? "" : bill.getOrderDate().format(DATE));
        params.put("customerName", nz(bill.getCustomerName()));
        params.put("customerPhone", nz(bill.getCustomerPhone()));
        params.put("customerAddress", nz(bill.getCustomerAddress()));
        params.put("cashier", nz(bill.getCashier()));
        params.put("subtotal", MONEY.format(bill.getSubtotal()));
        params.put("discount", MONEY.format(bill.getDiscount()));
        params.put("total", MONEY.format(bill.getTotal()));
        params.put("paid", MONEY.format(bill.getPaid()));
        params.put("balance", MONEY.format(bill.getBalance()));

        File dir = new File(System.getProperty("user.home"), "NirmanBills");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("Cannot create folder " + dir.getAbsolutePath());
        }
        // timestamp in the name so a bill that is still open in a PDF viewer is never overwritten
        File out = new File(dir, bill.getOrderNo() + "_" + LocalDateTime.now().format(STAMP) + ".pdf");

        // pictures: read from the classpath (never from a path on one machine);
        // if one is missing the bill still prints, just without that picture
        try (InputStream headerImage = BillPrinter.class.getResourceAsStream(HEADER_IMAGE);
             InputStream watermark = BillPrinter.class.getResourceAsStream(WATERMARK_IMAGE)) {
            params.put("headerImage", headerImage);
            params.put("watermarkImage", watermark);

            JasperPrint print = JasperFillManager.fillReport(
                    getReport(), params, new JRBeanCollectionDataSource(bill.getItems()));
            JasperExportManager.exportReportToPdfFile(print, out.getAbsolutePath());
        }
        return out;
    }

    /** Opens the PDF in the default viewer. Does nothing if the system cannot do that. */
    public static void open(File file) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(file);
            }
        } catch (Exception ignored) {
            // the caller still tells the user where the file was saved
        }
    }

    /** Accepts "5", "00005" or "ORD-00005". Returns -1 when it is not an order number. */
    public static int parseOrderNumber(String text) {
        if (text == null) {
            return -1;
        }
        String t = text.trim().toUpperCase();
        if (t.startsWith("ORD-")) {
            t = t.substring(4);
        }
        try {
            int id = Integer.parseInt(t);
            return id > 0 ? id : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    private static synchronized JasperReport getReport() throws Exception {
        if (compiled == null) {
            try (InputStream in = BillPrinter.class.getResourceAsStream(TEMPLATE)) {
                if (in == null) {
                    throw new IllegalStateException("Bill template not found: " + TEMPLATE);
                }
                compiled = JasperCompileManager.compileReport(in);
            }
        }
        return compiled;
    }

    /** The innermost cause message, so the user sees the real problem and not just "Error compiling report". */
    public static String rootMessage(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) {
            root = root.getCause();
        }
        String msg = root.getMessage();
        return (msg == null || msg.trim().isEmpty()) ? root.getClass().getSimpleName() : msg;
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}