package com.example.uc9;

import java.util.List;
import java.util.stream.Collectors;

import org.jsoup.nodes.Entities;

/**
 * A grid's headers and rows as text, in the two formats the clipboard carries a
 * table in: an HTML {@code 
 * 
<table>
 * } for spreadsheets, documents and mail clients, and tab-separated text for
 * plain-text targets. These are the same two formats UC5 reads when a table is
 * pasted.
 *
 * @param headers
 *            one header text per column
 * @param rows
 *            the data rows, each with one cell per column
 */
record CopyTable(List<String> headers, List<List<String>> rows) {

    /**
     * The table as HTML, with the headers as {@code 
     * 
    <th>} cells.
     */
    String html() {
        StringBuilder html = new StringBuilder("<table><thead><tr>");
        headers.forEach(header -> html.append("<th>")
                .append(Entities.escape(header)).append("</th>"));
        html.append("</tr></thead><tbody>");
        for (List<String> row : rows) {
            html.append("<tr>");
            row.forEach(cell -> html.append("<td>")
                    .append(Entities.escape(cell)).append("</td>"));
            html.append("</tr>");
        }
        return html.append("</tbody></table>").toString();
    }

    /**
     * The table as tab-separated text, the headers on the first line. A tab or
     * line break inside a cell would start a new cell or row, so it becomes a
     * space.
     */
    String tsv() {
        StringBuilder tsv = new StringBuilder(line(headers));
        rows.forEach(row -> tsv.append('\n').append(line(row)));
        return tsv.toString();
    }

    private static String line(List<String> cells) {
        return cells.stream().map(cell -> cell.replaceAll("[\\t\\r\\n]+", " "))
                .collect(Collectors.joining("\t"));
    }
}
