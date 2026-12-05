package com.group.floodwarning.WaterLevel;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterLevelParserAndReportFullCoverageTest {

    private static final ZoneId KL = ZoneId.of("Asia/Kuala_Lumpur");
    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-01T10:00:00Z"), KL);
    private static final LocalDateTime NOW = LocalDateTime.now(FIXED_CLOCK.withZone(KL));

    private static String htmlRow(String primaryId, String altId, String ts, String level,
                                  String alert, String warning, String danger, String status) {
        return "<tr>"
                + "<td>1</td>"
                + "<td>" + primaryId + "</td>"
                + "<td>" + altId + "</td>"
                + "<td>Station A</td>"
                + "<td>District A</td>"
                + "<td>River A</td>"
                + "<td>0</td>"
                + "<td>0</td>"
                + "<td>" + ts + "</td>"
                + "<td>" + level + "</td>"
                + "<td>0</td>"
                + "<td>0</td>"
                + "<td>0</td>"
                + "<td>0</td>"
                + "<td>" + alert + "</td>"
                + "<td>" + warning + "</td>"
                + "<td>" + danger + "</td>"
                + "<td>" + status + "</td>"
                + "</tr>";
    }

    @Test
    void parse_primaryAndAlternateIds_indexesBothStations() throws IOException {
        String html = "<html><body><table>"
                + "<tr><th>Header</th></tr>"
                + htmlRow("STN-001", "-", "01/12/2026 17:50", "1.40", "2.00", "3.00", "4.00", "ON")
                + htmlRow("-", "ALT-999", "01/12/2026 17:40", "2.50", "2.00", "3.00", "4.00", "ON")
                + "<tr><td>short</td><td>row</td></tr>"
                + "</table></body></html>";

        Map<String, List<String>> parsed = WaterLevelTableParser.parse(new StringReader(html));

        assertAll(
                () -> assertEquals(2, parsed.size()),
                () -> assertTrue(parsed.containsKey("STN-001")),
                () -> assertTrue(parsed.containsKey("ALT-999")),
                () -> assertEquals(18, parsed.get("STN-001").size()),
                () -> assertEquals("2.50", parsed.get("ALT-999").get(9))
        );
    }

    @Test
    void formatAndReport_staleBadDateAndOffStation_returnUnavailable() {
        List<String> staleRow = List.of(
                "1", "3116435", "-", "S", "D", "R",
                "0", "0", "01/12/2026 12:00", "1.20",
                "0", "0", "0", "0",
                "2.00", "3.00", "4.00", "ON"
        );
        List<String> badDateRow = List.of(
                "1", "3116435", "-", "S", "D", "R",
                "0", "0", "not-a-date", "1.20",
                "0", "0", "0", "0",
                "2.00", "3.00", "4.00", "ON"
        );
        List<String> offStatusRow = List.of(
                "1", "3116435", "-", "S", "D", "R",
                "0", "0", "01/12/2026 17:55", "1.20",
                "0", "0", "0", "0",
                "2.00", "3.00", "4.00", "OFF"
        );

        var staleStatus = FloodStatusFormatter.format(staleRow, NOW);
        var badDateStatus = FloodStatusFormatter.format(badDateRow, NOW);
        var offStatus = FloodStatusFormatter.format(offStatusRow, NOW);

        FloodReportGenerator.StationDataSource fullSource = state -> Map.of(
                "3116435", List.of("1", "3116435", "-", "S", "D", "R", "0", "0",
                        "01/12/2026 17:55", "1.25", "0", "0", "0", "0", "2.00", "3.00", "4.00", "ON")
        );
        String fullReport = new FloodReportGenerator(fullSource, FIXED_CLOCK).report();

        assertAll(
                () -> assertEquals("UNAVAILABLE", staleStatus.waterLevel()),
                () -> assertEquals("UNAVAILABLE", badDateStatus.waterLevel()),
                () -> assertEquals("UNAVAILABLE", offStatus.waterLevel()),
                () -> assertNotNull(fullReport),
                () -> assertFalse(fullReport.isBlank())
        );
    }
}