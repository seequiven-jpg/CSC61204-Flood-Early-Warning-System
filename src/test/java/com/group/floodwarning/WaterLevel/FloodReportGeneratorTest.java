package com.group.floodwarning.WaterLevel;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FloodReportGeneratorTest {

    private static final ZoneId KL = ZoneId.of("Asia/Kuala_Lumpur");
    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-01T10:00:00Z"), KL);
    private static final LocalDateTime NOW = LocalDateTime.now(FIXED_CLOCK.withZone(KL));

    private static final List<String> ALL_STATION_IDS = List.of(
            "3116435", "0232161WL", "0232051WL",
            "3216467", "3117482", "3115403", "3015436", "3015490", "3014401", "2917402"
    );

    private static List<String> validRow(String id, String altId, String timestamp, String level,
                                         String alert, String warning, String danger, String status) {
        return List.of(
                "1", id, altId, "Station Name", "District", "River",
                "0", "0", timestamp, level,
                "0", "0", "0", "0",
                alert, warning, danger, status
        );
    }

    @Test
    void parse_mixedRows_keepsFirstCompleteRows() throws IOException {
        String html = "<div class=\"wrap\"><table><tbody>"
                + "<tr><td>1</td><td>3116435</td><td>-</td><td>S1</td><td>KL</td><td>R1</td><td>0</td><td>0</td><td>01/12/2026 17:30</td><td>1.50</td><td>0</td><td>0</td><td>0</td><td>0</td><td>2.00</td><td>3.00</td><td>4.00</td><td>ON</td></tr>"
                + "<tr><td>1</td><td>3116435</td><td>-</td><td>Dup</td><td>KL</td><td>R1</td><td>0</td><td>0</td><td>01/12/2026 17:30</td><td>9.99</td><td>0</td><td>0</td><td>0</td><td>0</td><td>2.00</td><td>3.00</td><td>4.00</td><td>ON</td></tr>"
                + "<tr><td>2</td><td>-</td><td>0232161WL</td><td>S2</td><td>KL</td><td>R2</td><td>0</td><td>0</td><td>01/12/2026 17:30</td><td>2.50</td><td>0</td><td>0</td><td>0</td><td>0</td><td>2.00</td><td>3.00</td><td>4.00</td><td>ON</td></tr>"
                + "<tr><td>3</td><td>incomplete</td><td>row</td></tr>"
                + "</tbody></table></div>";

        Map<String, List<String>> parsed = WaterLevelTableParser.parse(new StringReader(html));

        assertAll(
                () -> assertEquals(2, parsed.size()),
                () -> assertTrue(parsed.containsKey("3116435")),
                () -> assertTrue(parsed.containsKey("0232161WL")),
                () -> assertEquals("1.50", parsed.get("3116435").get(9))
        );
    }

    @Test
    void format_validAndInvalidRows_returnsCategoryOrUnavailable() {
        var low = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 17:30", "1.20", "2.00", "3.00", "4.00", "ON"), NOW);
        var med = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 17:30", "2.20", "2.00", "3.00", "4.00", "ON"), NOW);
        var high = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 17:30", "3.20", "2.00", "3.00", "4.00", "ON"), NOW);
        var danger = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 17:30", "4.20", "2.00", "3.00", "4.00", "ON"), NOW);
        var offStation = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 17:30", "4.20", "2.00", "3.00", "4.00", "OFF"), NOW);
        var staleReading = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 14:00", "2.50", "2.00", "3.00", "4.00", "ON"), NOW);
        var futureReading = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 19:00", "2.50", "2.00", "3.00", "4.00", "ON"), NOW);
        var zeroLevel = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 17:30", "0.00", "2.00", "3.00", "4.00", "ON"), NOW);
        var badNumberLevel = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 17:30", "abc", "2.00", "3.00", "4.00", "ON"), NOW);
        var badDate = FloodStatusFormatter.format(
                validRow("S1", "-", "not-a-date", "2.50", "2.00", "3.00", "4.00", "ON"), NOW);
        var invalidThresholds = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 17:30", "2.50", "4.00", "3.00", "2.00", "ON"), NOW);
        var nonNumericThresholds = FloodStatusFormatter.format(
                validRow("S1", "-", "01/12/2026 17:30", "2.50", "bad", "3.00", "4.00", "ON"), NOW);
        var shortRow = FloodStatusFormatter.format(List.of("only", "two"), NOW);
        var missingRow = FloodStatusFormatter.format(null, NOW);

        assertAll(
                () -> assertEquals(new FloodStatusFormatter.Status("1.20 m", "LOW", "4.00 m"), low),
                () -> assertEquals(new FloodStatusFormatter.Status("2.20 m", "MED", "4.00 m"), med),
                () -> assertEquals(new FloodStatusFormatter.Status("3.20 m", "HIGH", "4.00 m"), high),
                () -> assertEquals(new FloodStatusFormatter.Status("4.20 m", "DANGEROUS", "4.00 m"), danger),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "4.00 m"), offStation),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "4.00 m"), staleReading),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "4.00 m"), futureReading),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "4.00 m"), zeroLevel),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "4.00 m"), badNumberLevel),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "4.00 m"), badDate),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "UNAVAILABLE"), invalidThresholds),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "UNAVAILABLE"), nonNumericThresholds),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "UNAVAILABLE"), shortRow),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "UNAVAILABLE"), missingRow)
        );
    }

    @Test
    void report_fullDataAndFetchFailure_showsReadingsOrUnavailable() {
        FloodReportGenerator.StationDataSource fullSource = state -> {
            Map<String, List<String>> map = new HashMap<>();
            for (String id : ALL_STATION_IDS) {
                map.put(id, validRow(id, "-", "01/12/2026 17:45", "3.50", "2.00", "3.00", "4.00", "ON"));
            }
            return map;
        };
        FloodReportGenerator generator = new FloodReportGenerator(fullSource, FIXED_CLOCK);
        String validReport = generator.report();

        FloodReportGenerator.StationDataSource failingSource = state -> {
            throw new IOException("Network down");
        };
        String failedReport = new FloodReportGenerator(failingSource, FIXED_CLOCK).report();

        assertAll(
                () -> assertEquals(10, generator.readings().size()),
                () -> assertFalse(validReport.isBlank()),
                () -> assertTrue(validReport.contains("Kuala Lumpur (Sg. Klang di Jambatan Tun Perak) : 3.50 m : HIGH : 4.00 m")),
                () -> assertTrue(validReport.contains("Kajang (Sg. Langat di Taman West Country) : 3.50 m : HIGH : 4.00 m")),
                () -> assertTrue(failedReport.contains("Kuala Lumpur (Sg. Klang di Jambatan Tun Perak) : UNAVAILABLE : UNAVAILABLE : UNAVAILABLE")),
                () -> assertTrue(failedReport.contains("Kajang (Sg. Langat di Taman West Country) : UNAVAILABLE : UNAVAILABLE : UNAVAILABLE"))
        );
    }
}