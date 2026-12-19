package com.peoplesphere.spms.util;

import java.util.ArrayList;
import java.util.List;

/** A generic tabular report used for HTML display, printing and CSV export. */
public class ReportTable {
    private final String title;
    private final String summary;
    private final List<String> headers;
    private final List<List<String>> rows = new ArrayList<>();

    public ReportTable(String title, String summary, List<String> headers) {
        this.title = title; this.summary = summary; this.headers = headers;
    }
    public void addRow(String... cells) {
        List<String> r = new ArrayList<>(cells.length);
        for (String c : cells) r.add(c == null ? "" : c);
        rows.add(r);
    }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public List<String> getHeaders() { return headers; }
    public List<List<String>> getRows() { return rows; }
    public int getTotal() { return rows.size(); }

    public List<List<String>> page(int page, int size) {
        int from = Math.min(page * size, rows.size());
        int to = Math.min(from + size, rows.size());
        return rows.subList(from, to);
    }

    public String toCsv() {
        StringBuilder sb = new StringBuilder();
        appendRow(sb, headers);
        for (List<String> r : rows) appendRow(sb, r);
        return sb.toString();
    }

    private void appendRow(StringBuilder sb, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) sb.append(',');
            sb.append(escape(cells.get(i)));
        }
        sb.append("\r\n");
    }

    /** Escapes CSV and neutralises spreadsheet formula injection (cells starting with = + - @). */
    private String escape(String v) {
        String s = v == null ? "" : v;
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
