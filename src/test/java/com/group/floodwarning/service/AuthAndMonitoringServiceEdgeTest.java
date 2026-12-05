package com.group.floodwarning.service;

import com.group.floodwarning.model.FloodReading;
import com.group.floodwarning.model.RiskLevel;
import com.group.floodwarning.model.User;
import com.group.floodwarning.repository.userRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthAndMonitoringServiceEdgeTest {

    @TempDir
    Path tempDir;

    @Test
    void authService_registrationAndLoginBranches_behaveAsExpected() throws Exception {
        userRepository repo = new userRepository(tempDir.resolve("users.txt"));
        authService service = new authService(repo);

        service.createFirstAdmin("First Admin", "admin@example.com",
                "Secret123!".toCharArray(), "Secret123!".toCharArray());
        service.registerResident("Resident One", "res1@example.com",
                "Resident123!".toCharArray(), "Resident123!".toCharArray());

        User loggedIn = service.login("ADMIN@example.com", "Secret123!".toCharArray(), User.Role.ADMIN);

        assertAll(
                () -> assertEquals("First Admin", loggedIn.name()),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        service.createFirstAdmin("Second Admin", "admin2@example.com",
                                "Secret123!".toCharArray(), "Secret123!".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        service.registerResident("Dup", "res1@example.com",
                                "Resident123!".toCharArray(), "Resident123!".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        service.registerResident("Bad|Name", "badname@example.com",
                                "Resident123!".toCharArray(), "Resident123!".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        service.registerResident("Bad Email", "not-an-email",
                                "Resident123!".toCharArray(), "Resident123!".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        service.registerResident("Blank Pass", "blank@example.com",
                                "        ".toCharArray(), "        ".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        service.registerResident("Mismatch", "mm@example.com",
                                "Resident123!".toCharArray(), "Different123!".toCharArray())),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        service.login("res1@example.com", "Resident123!".toCharArray(), User.Role.ADMIN)),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        service.login("res1@example.com", "WrongPass!".toCharArray(), User.Role.RESIDENT)),
                () -> assertThrows(IllegalArgumentException.class, () ->
                        service.login("res1@example.com", new char[0], User.Role.RESIDENT))
        );
    }

    @Test
    void assessLatestReadings_normalAndElevated_notifiesOnlyForElevated() throws Exception {
        FloodReading normal = new FloodReading("DistrictA", 1.0, 5.0, "2026-12-01T10:00:00");
        FloodReading elevated = new FloodReading("DistrictB", 4.5, 60.0, "2026-12-01T10:05:00");

        FloodMonitoringService service = new FloodMonitoringService(
                () -> List.of(normal, elevated),
                reading -> reading.equals(elevated) ? RiskLevel.WARNING : RiskLevel.NORMAL
        );

        AtomicInteger alerts = new AtomicInteger();
        service.addObserver((reading, level) -> alerts.incrementAndGet());

        Map<FloodReading, RiskLevel> map = service.assessLatestReadings();

        assertAll(
                () -> assertEquals(2, map.size()),
                () -> assertEquals(RiskLevel.NORMAL, map.get(normal)),
                () -> assertEquals(RiskLevel.WARNING, map.get(elevated)),
                () -> assertEquals(1, alerts.get())
        );
    }
}