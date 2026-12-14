package lk.ijse.nirman.controller;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.SQLException;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.util.List;
import java.util.ResourceBundle;

import javafx.application.Platform;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.concurrent.Task;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import lk.ijse.nirman.dao.ReportDAO;
import lk.ijse.nirman.dto.ReportDataDTO;
import lk.ijse.nirman.util.BillPrinter;
import lk.ijse.nirman.util.NavigationUtil;
import lk.ijse.nirman.util.SessionManager;

public class ReportController implements Initializable {

    // header (same ids as the other pages)
    @FXML private VBox mainContent;
    @FXML private HBox headerBox;
    @FXML private Label usernameLabel;
    @FXML private Label roleLabel;
    @FXML private Button topLogoutBtn;

    // cards
    @FXML private Label ordersLabel;
    @FXML private Label salesLabel;
    @FXML private Label profitLabel;
    @FXML private Label purchasesLabel;
    @FXML private Label paymentsLabel;

    // filters
    @FXML private ComboBox<String> reportTypeComboBox;
    @FXML private DatePicker fromPicker;
    @FXML private DatePicker toPicker;
    @FXML private Button generateBtn;
    @FXML private Button exportBtn;
    @FXML private Button printBillBtn;

    // result
    @FXML private TableView<List<String>> reportTable;
    @FXML private Label reportTitleLabel;
    @FXML private Label totalsLabel;

    private static final String R_SALES = "Sales Report";
    private static final String R_TOP = "Top Selling Items";
    private static final String R_PURCHASE = "Purchase Report";
    private static final String R_PAYMENT = "Payment Report";
    private static final String R_STOCK = "Stock Report (current)";
    private static final String R_DELIVERY = "Delivery Report";

    private static final DecimalFormat MONEY = new DecimalFormat("#,##0.00");

    private final ReportDAO reportDAO = new ReportDAO();
    private ReportDataDTO current;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        String username = SessionManager.getCurrentUsername();
        usernameLabel.setText(username == null ? "Guest" : username);
        roleLabel.setText(lk.ijse.nirman.util.UserRole.currentDisplayName());

        reportTypeComboBox.setItems(FXCollections.observableArrayList(
                R_SALES, R_TOP, R_PURCHASE, R_PAYMENT, R_STOCK, R_DELIVERY));
        reportTypeComboBox.getSelectionModel().selectFirst();

        LocalDate today = LocalDate.now();
        fromPicker.setValue(today.withDayOfMonth(1));
        toPicker.setValue(today);

        reportTable.setFixedCellSize(40);
        reportTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        reportTable.setPlaceholder(new Label("No data for the selected period"));

        // regenerate automatically when the type or dates change
        reportTypeComboBox.valueProperty().addListener((o, a, b) -> generate(false));
        fromPicker.valueProperty().addListener((o, a, b) -> generate(false));
        toPicker.valueProperty().addListener((o, a, b) -> generate(false));

        generate(false);
    }

    // ================= GENERATE =================

    @FXML
    void clickGenerate(ActionEvent event) {
        generate(true);
    }

    /**
     * @param userInitiated true when the person pressed Generate. Automatic refreshes (page load,
     *                      changing the type or a date) never pop up dialogs for a bad date range;
     *                      they just say so under the table.
     */
    private void generate(boolean userInitiated) {
        if (reportTable == null || reportTypeComboBox.getValue() == null) {
            return;
        }
        LocalDate from = fromPicker.getValue();
        LocalDate to = toPicker.getValue();
        if (from == null || to == null) {
            return;
        }
        if (from.isAfter(to)) {
            totalsLabel.setText("The \"From\" date cannot be after the \"To\" date.");
            if (userInitiated) {
                warn("The \"From\" date cannot be after the \"To\" date.");
            }
            return;
        }

        String type = reportTypeComboBox.getValue();
        try {
            updateCards(reportDAO.getSummary(from, to));

            switch (type) {
                case R_SALES:    current = reportDAO.salesReport(from, to); break;
                case R_TOP:      current = reportDAO.topSellingReport(from, to); break;
                case R_PURCHASE: current = reportDAO.purchaseReport(from, to); break;
                case R_PAYMENT:  current = reportDAO.paymentReport(from, to); break;
                case R_DELIVERY: current = reportDAO.deliveryReport(from, to); break;
                default:         current = reportDAO.stockReport(); break;
            }

            showReport(type, from, to);
        } catch (SQLException e) {
            e.printStackTrace();
            current = null;
            reportTable.getColumns().clear();
            reportTable.getItems().clear();
            // Never open a dialog straight from here: this also runs while the page is still being
            // built / laid out, where showAndWait() throws IllegalStateException.
            Platform.runLater(() -> alertOnce("Database Error",
                    "Could not load the report.\n" + BillPrinter.rootMessage(e)));
        }
    }

    private boolean errorShowing;

    /** One database-error dialog at a time (changing two filters quickly must not stack them). */
    private void alertOnce(String title, String msg) {
        if (errorShowing) {
            return;
        }
        errorShowing = true;
        try {
            alert(Alert.AlertType.ERROR, title, msg);
        } finally {
            errorShowing = false;
        }
    }

    private void updateCards(double[] s) {
        ordersLabel.setText(String.valueOf((int) s[0]));
        salesLabel.setText(MONEY.format(s[1]));
        profitLabel.setText(MONEY.format(s[1] - s[2]));
        purchasesLabel.setText(MONEY.format(s[3]));
        paymentsLabel.setText(MONEY.format(s[4]));
    }

    /** Builds the columns from the report headers, so one table serves every report. */
    private void showReport(String type, LocalDate from, LocalDate to) {
        reportTable.getColumns().clear();

        List<String> headers = current.getHeaders();
        for (int i = 0; i < headers.size(); i++) {
            final int index = i;
            TableColumn<List<String>, String> col = new TableColumn<>(headers.get(i));
            col.setCellValueFactory(d -> new ReadOnlyStringWrapper(
                    index < d.getValue().size() ? d.getValue().get(index) : ""));
            col.setCellFactory(c -> new TableCell<List<String>, String>() {
                @Override
                protected void updateItem(String text, boolean empty) {
                    super.updateItem(text, empty);
                    setText(empty ? null : text);
                    // right-align numbers
                    setAlignment(!empty && text != null && text.matches("-?[\\d,]+(\\.\\d+)?")
                            ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);
                }
            });
            reportTable.getColumns().add(col);
        }
        reportTable.setItems(FXCollections.observableArrayList(current.getRows()));

        boolean dated = !R_STOCK.equals(type);
        reportTitleLabel.setText(type + (dated ? "   (" + from + " to " + to + ")" : ""));
        totalsLabel.setText(current.getTotals());
    }

    // ================= EXPORT =================

    @FXML
    void clickExport(ActionEvent event) {
        if (current == null || current.getRows().isEmpty()) {
            warn("There is no data to export.");
            return;
        }

        FileChooser chooser = new FileChooser();
        chooser.setTitle("Export report");
        chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV file", "*.csv"));
        chooser.setInitialFileName(reportTypeComboBox.getValue()
                .replaceAll("[^A-Za-z0-9]+", "_") + "_" + LocalDate.now() + ".csv");

        File file = chooser.showSaveDialog(exportBtn.getScene().getWindow());
        if (file == null) {
            return;
        }

        StringBuilder sb = new StringBuilder("\uFEFF"); // BOM so Excel reads UTF-8
        appendCsvRow(sb, current.getHeaders());
        for (List<String> row : current.getRows()) {
            appendCsvRow(sb, row);
        }

        try {
            Files.write(file.toPath(), sb.toString().getBytes(StandardCharsets.UTF_8));
            alert(Alert.AlertType.INFORMATION, "Export", "Report saved to:\n" + file.getAbsolutePath());
        } catch (IOException e) {
            alert(Alert.AlertType.ERROR, "Export Error", e.getMessage());
        }
    }

    private void appendCsvRow(StringBuilder sb, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            String c = cells.get(i) == null ? "" : cells.get(i);
            sb.append('"').append(c.replace("\"", "\"\"")).append('"');
        }
        sb.append("\r\n");
    }

    /** Prints the bill of the order in the selected row (Sales, Payment or Delivery report). */
    @FXML
    void clickPrintBill(ActionEvent event) {
        List<String> row = reportTable.getSelectionModel().getSelectedItem();
        int orderId = -1;
        if (row != null) {
            for (String cell : row) {
                if (cell != null && cell.startsWith("ORD-")) {
                    orderId = BillPrinter.parseOrderNumber(cell);
                    break;
                }
            }
        }
        if (orderId <= 0) {
            warn("Select a row that has an order number (Sales, Payment or Delivery report).");
            return;
        }
        // The first bill compiles the template, which takes a few seconds: keep the window responsive.
        final int id = orderId;
        final String idleText = printBillBtn.getText();
        printBillBtn.setDisable(true);
        printBillBtn.setText("Generating...");

        Task<File> task = new Task<File>() {
            @Override
            protected File call() throws Exception {
                File pdf = BillPrinter.generate(id);
                BillPrinter.open(pdf);
                return pdf;
            }
        };
        task.setOnSucceeded(e -> {
            printBillBtn.setDisable(false);
            printBillBtn.setText(idleText);
            alert(Alert.AlertType.INFORMATION, "Bill", "Bill saved to:\n" + task.getValue().getAbsolutePath());
        });
        task.setOnFailed(e -> {
            printBillBtn.setDisable(false);
            printBillBtn.setText(idleText);
            Throwable t = task.getException();
            if (t instanceof IllegalArgumentException) {
                warn(t.getMessage());
            } else {
                t.printStackTrace();
                alert(Alert.AlertType.ERROR, "Bill", "Could not generate the bill.\n" + BillPrinter.rootMessage(t));
            }
        });
        Thread worker = new Thread(task, "bill-generator");
        worker.setDaemon(true);
        worker.start();
    }

    @FXML
    void clickDashbrdLogOutBtn(ActionEvent event) {
        NavigationUtil.logout(event);
    }

    private void warn(String msg) {
        alert(Alert.AlertType.WARNING, "Report", msg);
    }

    private void alert(Alert.AlertType type, String title, String msg) {
        Alert a = new Alert(type);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        a.showAndWait();
    }
}
