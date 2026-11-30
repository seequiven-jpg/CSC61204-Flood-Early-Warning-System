package com.group.floodwarning.WaterLevel;

import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLEditorKit;
import javax.swing.text.html.parser.ParserDelegator;

final class WaterLevelTableParser {
    // Define the row length and the station ID columns
    private static final int STATION_COLUMN_COUNT = 18;
    private static final int PRIMARY_ID_COLUMN = 1;
    private static final int ALTERNATE_ID_COLUMN = 2;

    private WaterLevelTableParser() {}

    // Read gauge rows from the public HTML table and index them by station ID
    static Map<String, List<String>> parse(Reader html) throws IOException {
        Map<String, List<String>> stationRows = new HashMap<>();
        new ParserDelegator().parse(html, new HTMLEditorKit.ParserCallback() {
            private final List<String> row = new ArrayList<>();
            private final StringBuilder cell = new StringBuilder();
            private boolean inCell;

            @Override
            public void handleStartTag(HTML.Tag tag, MutableAttributeSet attrs, int position) {
                // Reset the row or cell when its opening tag appears
                if (tag == HTML.Tag.TR) {
                    row.clear();
                } else if (tag == HTML.Tag.TD) {
                    cell.setLength(0);
                    inCell = true;
                }
            }

            @Override
            public void handleText(char[] data, int position) {
                // Collect text inside the current table cell
                if (inCell) {
                    cell.append(data);
                }
            }

            @Override
            public void handleEndTag(HTML.Tag tag, int position) {
                // Save completed cells and store complete rows by station ID
                if (tag == HTML.Tag.TD) {
                    row.add(cell.toString().strip());
                    inCell = false;
                } else if (tag == HTML.Tag.TR && row.size() == STATION_COLUMN_COUNT) {
                    String primaryId = row.get(PRIMARY_ID_COLUMN);
                    String stationId = "-".equals(primaryId) ? row.get(ALTERNATE_ID_COLUMN) : primaryId;
                    // Keep the first complete row when a station ID is repeated
                    stationRows.putIfAbsent(stationId, List.copyOf(row));
                }
            }
        }, true);
        return stationRows;
    }
}
