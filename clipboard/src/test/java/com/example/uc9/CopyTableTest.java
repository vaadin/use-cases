package com.example.uc9;

import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CopyTableTest {

    private final CopyTable table = new CopyTable(List.of("Customer", "Note"),
            List.of(List.of("Smith & Sons", "<b>urgent</b>"),
                    List.of("Initech", "line one\nline\ttwo")));

    @Test
    void htmlHasTheHeadersAsThCellsAndEscapesTheValues() {
        assertEquals("<table><thead><tr><th>Customer</th><th>Note</th></tr>"
                + "</thead><tbody>"
                + "<tr><td>Smith &amp; Sons</td><td>&lt;b&gt;urgent&lt;/b&gt;</td></tr>"
                + "<tr><td>Initech</td><td>line one\nline\ttwo</td></tr>"
                + "</tbody></table>", table.html());
    }

    @Test
    void tsvPutsTheHeadersFirstAndKeepsTabsAndLineBreaksInsideACell() {
        assertEquals("Customer\tNote\n" + "Smith & Sons\t<b>urgent</b>\n"
                + "Initech\tline one line two", table.tsv());
    }
}
