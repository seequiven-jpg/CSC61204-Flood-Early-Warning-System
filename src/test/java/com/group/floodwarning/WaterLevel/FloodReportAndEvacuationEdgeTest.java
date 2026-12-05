package com.group.floodwarning.WaterLevel;

import com.group.floodwarning.evacuation.EvacuationService;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FloodReportAndEvacuationEdgeTest {

    private static final ZoneId KL = ZoneId.of("Asia/Kuala_Lumpur");
    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-01T10:00:00Z"), KL);

    @Test
    void readings_dataSourceThrowsIOException_showsUnavailable() {
        FloodReportGenerator.StationDataSource failingSource = state -> {
            throw new IOException("Simulated network failure for " + state);
        };
        FloodReportGenerator generator = new FloodReportGenerator(failingSource, FIXED_CLOCK);

        List<FloodReportGenerator.StationReading> readings = generator.readings();
        String report = generator.report();

        assertAll(
                () -> assertNotNull(readings),
                () -> assertFalse(readings.isEmpty()),
                () -> assertEquals("UNAVAILABLE", readings.get(0).status().waterLevel()),
                () -> assertNotNull(report),
                () -> assertTrue(report.contains("UNAVAILABLE"))
        );
    }

    @Test
    void evacuationService_nullInputs_throwIllegalArgument() {
        assertAll(
                () -> assertThrows(IllegalArgumentException.class, () -> new EvacuationService(null)),
                () -> assertThrows(IllegalArgumentException.class, () -> {
                    FloodReportGenerator.StationDataSource emptySource = state -> Map.of();
                    assertNotNull(emptySource);
                    new EvacuationService(new com.group.floodwarning.evacuation.JSONEvacuationRepository())
                            .findCentres(null);
                })
        );
    }
}