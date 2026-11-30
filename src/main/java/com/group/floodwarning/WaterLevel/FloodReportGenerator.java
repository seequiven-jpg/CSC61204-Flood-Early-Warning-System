package com.group.floodwarning.WaterLevel;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

public final class FloodReportGenerator {
    // List the station IDs and display names.
    private static final List<Station> KUALA_LUMPUR = List.of(
            new Station("3116435", "Kuala Lumpur (Sg. Klang di Jambatan Tun Perak)"),
            new Station("0232161WL", "Jalan Tun Razak (Sg. Klang)"),
            new Station("0232051WL", "Sri Rampai (Sg. Bunus)"));
    private static final List<Station> SELANGOR = List.of(
            new Station("3216467", "Batu Caves (Sg. Batu)"),
            new Station("3117482", "Ampang (Sg. Ampang di Kg. Lembah Jaya Utara)"),
            new Station("3115403", "Petaling Jaya (Sg. Kayu Ara di Taman Mayang)"),
            new Station("3015436", "Puchong (Sg. Klang di Puchong Drop)"),
            new Station("3015490", "Shah Alam (Sg. Damansara di TTDI Jaya)"),
            new Station("3014401", "Bandar Klang (Sg. Klang)"),
            new Station("2917402", "Kajang (Sg. Langat di Taman West Country)"));
    private static final ZoneId MALAYSIA = ZoneId.of("Asia/Kuala_Lumpur");

    private final StationDataSource stationSource;
    private final Clock clock;

    FloodReportGenerator(StationDataSource stationSource, Clock clock) {
        this.stationSource = stationSource;
        this.clock = clock;
    }

    public static String check() {
        return live().report();
    }

    // Use the live data source and the current time in Malaysia
    static FloodReportGenerator live() {
        return new FloodReportGenerator(WaterLevelDataFetcher::load, Clock.system(MALAYSIA));
    }

    // Combine station readings into a plain-text report
    String report() {
        var lines = new StringJoiner(System.lineSeparator());
        for (StationReading reading : readings()) {
            var status = reading.status();
            lines.add(String.join(" : ", reading.location(), status.waterLevel(),
                    status.category(), status.dangerThreshold()));
        }
        return lines.toString();
    }

    // Collect readings in order that they should appear
    List<StationReading> readings() {
        var readings = new ArrayList<StationReading>();
        addReadings(readings, "WLH", KUALA_LUMPUR);
        addReadings(readings, "SEL", SELANGOR);
        return List.copyOf(readings);
    }

    // Load one page for the state and look up each station by ID
    private void addReadings(List<StationReading> readings, String state, List<Station> stations) {
        Map<String, List<String>> rows = loadStations(state);
        LocalDateTime now = LocalDateTime.now(clock.withZone(MALAYSIA));
        for (Station station : stations) {
            var status = FloodStatusFormatter.format(rows.get(station.id()), now);
            readings.add(new StationReading(station.location(), status));
        }
    }

    // Treat a failed request as missing data for that state
    private Map<String, List<String>> loadStations(String state) {
        try {
            return stationSource.load(state);
        } catch (IOException failure) {
            return Map.of();
        }
    }

    // Allow tests to supply station data without a network request
    @FunctionalInterface
    interface StationDataSource {
        Map<String, List<String>> load(String state) throws IOException;
    }

    record StationReading(String location, FloodStatusFormatter.Status status) {}

    private record Station(String id, String location) {}
}
