package com.group.floodwarning.service;

import com.group.floodwarning.evacuation.EvacuationCenter;
import com.group.floodwarning.evacuation.EvacuationRepository;
import com.group.floodwarning.evacuation.EvacuationService;
import com.group.floodwarning.evacuation.JSONEvacuationRepository;
import com.group.floodwarning.model.FloodReading;
import com.group.floodwarning.model.User;
import com.group.floodwarning.model.User.Role;
import com.group.floodwarning.notification.model.RiskLevel;
import com.group.floodwarning.notification.model.Shelter;
import com.group.floodwarning.notification.repository.ShelterRepository;
import com.group.floodwarning.repository.userRepository;
import com.group.floodwarning.strategy.BasicRiskAssessmentStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DomainCoverageTest {

    @Test
    void evacuationCenterAndService_gettersVacancyAndSearch_returnExpectedValues() {
        assertThrows(IllegalArgumentException.class, () -> new EvacuationService(null));

        EvacuationCenter openCenter = new EvacuationCenter();
        openCenter.setName("Dewan Orang Ramai");
        openCenter.setCapacity(100);
        openCenter.setOccupied(40);

        EvacuationCenter fullCenter = new EvacuationCenter();
        fullCenter.setName("Dewan Penuh");
        fullCenter.setCapacity(50);
        fullCenter.setOccupied(50);

        EvacuationRepository repo = new EvacuationRepository() {
            @Override
            public List<EvacuationCenter> getCentersByDistrict(String district) {
                return "Petaling".equalsIgnoreCase(district.trim())
                    ? List.of(openCenter, fullCenter)
                    : List.of();
            }

            @Override
            public List<String> getAllDistricts() {
                return List.of("Petaling", "Gombak");
            }
        };

        EvacuationService svc = new EvacuationService(repo);
        assertAll(
            () -> assertEquals("Dewan Orang Ramai", openCenter.getName()),
            () -> assertEquals(100, openCenter.getCapacity()),
            () -> assertEquals(40, openCenter.getOccupied()),
            () -> assertEquals(60, openCenter.getAvailableSpaces()),
            () -> assertEquals("AVAILABLE", openCenter.getVacancyStatus()),
            () -> assertEquals(0, fullCenter.getAvailableSpaces()),
            () -> assertEquals("FULL", fullCenter.getVacancyStatus()),
            () -> assertEquals(List.of("Petaling", "Gombak"), svc.getAvailableDistricts()),
            () -> assertEquals(2, svc.findCentres("  petaling  ").size()),
            () -> assertTrue(svc.findCentres("Klang").isEmpty()),
            () -> assertThrows(IllegalArgumentException.class, () -> svc.findCentres("   "))
        );
    }

    @Test
    void strategyAndModels_thresholdsAndValidation_returnExpectedResults() {
        BasicRiskAssessmentStrategy strategy = new BasicRiskAssessmentStrategy();
        FloodReading normal = new FloodReading("Ampang", 1.0, 10.0, "2026-11-30T16:00:00");
        FloodReading alert = new FloodReading("Ampang", 2.1, 10.0, "2026-11-30T16:00:00");
        FloodReading warning = new FloodReading("Ampang", 3.1, 10.0, "2026-11-30T16:00:00");
        FloodReading danger = new FloodReading("Ampang", 4.2, 10.0, "2026-11-30T16:00:00");

        Shelter shelter = new Shelter("Hall 1", "Gombak", 120, 45);
        Shelter fullShelter = new Shelter("Hall 2", "Gombak", 50, 50);

        assertAll(
            () -> assertEquals(com.group.floodwarning.model.RiskLevel.NORMAL, strategy.assess(normal)),
            () -> assertEquals(com.group.floodwarning.model.RiskLevel.ALERT, strategy.assess(alert)),
            () -> assertEquals(com.group.floodwarning.model.RiskLevel.WARNING, strategy.assess(warning)),
            () -> assertEquals(com.group.floodwarning.model.RiskLevel.DANGER, strategy.assess(danger)),
            () -> assertEquals(75, shelter.availableBeds()),
            () -> assertEquals(0, fullShelter.availableBeds()),
            () -> assertThrows(IllegalArgumentException.class, () -> new FloodReading("", 1.0, 1.0, "now")),
            () -> assertThrows(IllegalArgumentException.class, () -> new FloodReading("KL", -1.0, 1.0, "now")),
            () -> assertThrows(IllegalArgumentException.class, () -> new FloodReading("KL", 1.0, -2.0, "now")),
            () -> assertThrows(IllegalArgumentException.class, () -> new Shelter("S", "KL", 10, 15)),
            () -> assertThrows(IllegalArgumentException.class, () -> new Shelter("", "KL", 10, 2))
        );
        assertEquals(RiskLevel.DANGER, RiskLevel.valueOf("DANGER"));
    }

    @Test
    void userRepository_missingFileDuplicateAdminAndMalformedLines_handlesSafely(@TempDir Path tempDir) throws Exception {
        Path badFile = tempDir.resolve("bad-users.txt");
        Files.writeString(badFile, "broken-line-without-enough-fields\n");
        userRepository badRepo = new userRepository(badFile);
        assertThrows(IOException.class, () -> badRepo.findByEmail("anyone@example.com"));

        userRepository repo = new userRepository(tempDir.resolve("users.txt"));
        assertTrue(repo.findByEmail("nobody@example.com").isEmpty());

        User admin1 = new User("Admin One", "admin1@example.com", Role.ADMIN, "pbkdf2-sha256$600000$c2FsdA==$aGFzaA==");
        User admin2 = new User("Admin Two", "admin2@example.com", Role.ADMIN, "pbkdf2-sha256$600000$c2FsdA==$aGFzaA==");

        assertAll(
            () -> assertEquals(userRepository.AddResult.SAVED, repo.add(admin1)),
            () -> assertEquals(userRepository.AddResult.ADMIN_ALREADY_EXISTS, repo.add(admin2)),
            () -> assertEquals(userRepository.AddResult.DUPLICATE_EMAIL, repo.add(admin1)),
            () -> assertTrue(repo.findByEmail("ADMIN1@example.com").isPresent())
        );
    }

    @Test
    void repositoriesAndAuthService_jsonSheltersAndAuth_behavesAsExpected(@TempDir Path tempDir) throws Exception {
        JSONEvacuationRepository jsonRepo = new JSONEvacuationRepository();
        assertFalse(jsonRepo.getAllDistricts().isEmpty());
        assertTrue(jsonRepo.getCentersByDistrict("NonExistentDistrict").isEmpty());

        ShelterRepository shelterRepo = new ShelterRepository();
        assertEquals(2, shelterRepo.findAvailableByLocation("Kampung Baru").size());
        assertTrue(shelterRepo.findAvailableByLocation("Taman Jaya").isEmpty());

        String hash = passwordUtil.hash("Pass1234!".toCharArray());
        assertTrue(passwordUtil.matches("Pass1234!".toCharArray(), hash));
        assertFalse(passwordUtil.matches("Wrong123!".toCharArray(), hash));
        assertFalse(passwordUtil.matches("Pass1234!".toCharArray(), "invalid-stored-hash"));

        userRepository repo = new userRepository(tempDir.resolve("auth-users.txt"));
        authService service = new authService(repo);
        service.createFirstAdmin("First Admin", "admin@example.com", "AdminPass1!".toCharArray(), "AdminPass1!".toCharArray());
        service.registerResident("Resident User", "res@example.com", "ResPass1!".toCharArray(), "ResPass1!".toCharArray());

        assertAll(
            () -> assertEquals("admin@example.com", service.login("admin@example.com", "AdminPass1!".toCharArray(), Role.ADMIN).email()),
            () -> assertEquals("res@example.com", service.login("res@example.com", "ResPass1!".toCharArray(), Role.RESIDENT).email()),
            () -> assertThrows(IllegalArgumentException.class, () -> service.login("admin@example.com", "ResPass1!".toCharArray(), Role.ADMIN)),
            () -> assertThrows(IllegalArgumentException.class, () -> service.login("res@example.com", "ResPass1!".toCharArray(), Role.ADMIN))
        );
    }
}