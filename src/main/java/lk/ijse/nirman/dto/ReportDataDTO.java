package lk.ijse.nirman.dto;

import java.util.ArrayList;
import java.util.List;

/** A generic report: column headers + rows of text, plus an optional totals line. */
public class ReportDataDTO {

    private final List<String> headers = new ArrayList<>();
    private final List<List<String>> rows = new ArrayList<>();
    private String totals = "";

    public ReportDataDTO(String... headers) {
        for (String h : headers) {
            this.headers.add(h);
        }
    }

    public List<String> getHeaders() { return headers; }
    public List<List<String>> getRows() { return rows; }

    public void addRow(String... cells) {
        List<String> row = new ArrayList<>();
        for (String c : cells) {
            row.add(c == null ? "" : c);
        }
        rows.add(row);
    }

    public String getTotals() { return totals; }
    public void setTotals(String totals) { this.totals = totals; }
}
