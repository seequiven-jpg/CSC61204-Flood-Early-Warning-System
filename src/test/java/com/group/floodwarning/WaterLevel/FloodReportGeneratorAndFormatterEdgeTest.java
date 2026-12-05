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

class FloodReportGeneratorAndFormatterEdgeTest {

    private static final ZoneId KL = ZoneId.of("Asia/Kuala_Lumpur");
    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-01T10:00:00Z"), KL);
    private static final LocalDateTime NOW = LocalDateTime.now(FIXED_CLOCK.withZone(KL));

    private static List<String> row(String id, String altId, String timestamp, String level,
                                    String alert, String warning, String danger, String status) {
        return List.of(
                "1", id, altId, "Station", "District", "River",
                "0", "0", timestamp, level,
                "0", "0", "0", "0",
                alert, warning, danger, status
        );
    }

    @Test
    void formatter_exactThresholdsAndNonFiniteInputs_handledAccurately() {
        var atAlert = FloodStatusFormatter.format(
                row("S1", "-", "01/12/2026 17:30", "2.00", "2.00", "3.00", "4.00", "ON"), NOW);
        var atWarning = FloodStatusFormatter.format(
                row("S1", "-", "01/12/2026 17:30", "3.00", "2.00", "3.00", "4.00", "ON"), NOW);
        var atDanger = FloodStatusFormatter.format(
                row("S1", "-", "01/12/2026 17:30", "4.00", "2.00", "3.00", "4.00", "ON"), NOW);
        var nanLevel = FloodStatusFormatter.format(
                row("S1", "-", "01/12/2026 17:30", "NaN", "2.00", "3.00", "4.00", "ON"), NOW);
        var infLevel = FloodStatusFormatter.format(
                row("S1", "-", "01/12/2026 17:30", "Infinity", "2.00", "3.00", "4.00", "ON"), NOW);
        var zeroDanger = FloodStatusFormatter.format(
                row("S1", "-", "01/12/2026 17:30", "1.50", "1.00", "2.00", "0.00", "ON"), NOW);
        var invertedWarning = FloodStatusFormatter.format(
                row("S1", "-", "01/12/2026 17:30", "1.50", "2.50", "2.00", "4.00", "ON"), NOW);

        assertAll(
                () -> assertEquals(new FloodStatusFormatter.Status("2.00 m", "MED", "4.00 m"), atAlert),
                () -> assertEquals(new FloodStatusFormatter.Status("3.00 m", "HIGH", "4.00 m"), atWarning),
                () -> assertEquals(new FloodStatusFormatter.Status("4.00 m", "DANGEROUS", "4.00 m"), atDanger),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "4.00 m"), nanLevel),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "4.00 m"), infLevel),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "UNAVAILABLE"), zeroDanger),
                () -> assertEquals(new FloodStatusFormatter.Status("UNAVAILABLE", "UNAVAILABLE", "UNAVAILABLE"), invertedWarning)
        );
    }

    @Test
    void parseAndCheck_emptyHtml_returnsEmptyMapAndNonBlankReport() throws IOException {
        Map<String, List<String>> emptyParsed = WaterLevelTableParser.parse(new StringReader("<div>no table</div>"));
        String checkOutput = FloodReportGenerator.check();

        assertAll(
                () -> assertTrue(emptyParsed.isEmpty()),
                () -> assertNotNull(checkOutput),
                () -> assertFalse(checkOutput.isBlank())
        );
    }

    @Test
    void generator_partialDataSource_marksMissingStationsUnavailable() {
        FloodReportGenerator.StationDataSource partialSource = state -> Map.of(
                "3116435", row("3116435", "-", "01/12/2026 17:45", "1.10", "2.00", "3.00", "4.00", "ON")
        );
        String report = new FloodReportGenerator(partialSource, FIXED_CLOCK).report();

        assertAll(
                () -> assertNotNull(report),
                () -> assertFalse(report.isBlank()),
                () -> assertTrue(report.contains("1.10 m : LOW : 4.00 m")),
                () -> assertTrue(report.contains("UNAVAILABLE : UNAVAILABLE : UNAVAILABLE"))
        );
    }
}