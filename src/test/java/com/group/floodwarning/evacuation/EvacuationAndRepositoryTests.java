package com.group.floodwarning.evacuation;

import com.group.floodwarning.model.User;
import com.group.floodwarning.model.User.Role;
import com.group.floodwarning.notification.model.FloodReading;
import com.group.floodwarning.notification.model.RiskLevel;
import com.group.floodwarning.notification.model.Shelter;
import com.group.floodwarning.notification.repository.ShelterRepository;
import com.group.floodwarning.repository.userRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvacuationAndRepositoryTests {

    @Test
    void evacuationCenter_settersGettersAndVacancy_workAsExpected() {
        EvacuationCenter center = new EvacuationCenter();
        center.setName("Dewan Serbaguna");
        center.setCapacity(200);
        center.setOccupied(200);

        assertAll(
                () -> assertEquals("Dewan Serbaguna", center.getName()),
                () -> assertEquals(200, center.getCapacity()),
                () -> assertEquals(200, center.getOccupied()),
                () -> assertEquals(0, center.getAvailableSpaces()),
                () -> assertEquals("FULL", center.getVacancyStatus())
        );
    }

    @Test
    void modelsAndShelters_validAndInvalidInputs_validateAndFilter() {
        Shelter repoShelter = new Shelter("Dewan Taman", "  Puchong  ", 50, 10);
        Shelter fullShelter = new Shelter("Dewan Penuh", "Puchong", 50, 50);
        ShelterRepository repo = new ShelterRepository(List.of(repoShelter, fullShelter));
        FloodReading reading = new FloodReading("Puchong", 2.5, 60.0, "2026-12-01T18:00:00");

        assertAll(
                () -> assertEquals("Puchong", reading.location()),
                () -> assertEquals(2.5, reading.riverLevelMetres()),
                () -> assertEquals(60.0, reading.rainfallMillimetresPerHour()),
                () -> assertEquals(4, RiskLevel.values().length),
                () -> assertEquals(1, repo.findAvailableByLocation("puchong").size()),
                () -> assertTrue(repo.findAvailableByLocation("Unknown").isEmpty()),
                () -> assertThrows(IllegalArgumentException.class, () -> new FloodReading(" ", 1.0, 1.0, "t")),
                () -> assertThrows(IllegalArgumentException.class, () -> new FloodReading("KL", -0.1, 1.0, "t")),
                () -> assertThrows(IllegalArgumentException.class, () -> new FloodReading("KL", 1.0, -0.1, "t")),
                () -> assertThrows(IllegalArgumentException.class, () -> new Shelter(" ", "KL", 10, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Shelter("S", " ", 10, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Shelter("S", "KL", -1, 0)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Shelter("S", "KL", 10, -1)),
                () -> assertThrows(IllegalArgumentException.class, () -> new Shelter("S", "KL", 10, 11))
        );
    }

    @Test
    void add_fileWithBlankLines_returnsExpectedAddResults(@TempDir Path tempDir) throws Exception {
        Path file = tempDir.resolve("nested/users.txt");
        userRepository repo = new userRepository(file);

        User u1 = new User("Ali", "ali@example.com", Role.RESIDENT, "hash1");
        User u2 = new User("Admin", "admin@example.com", Role.ADMIN, "hash2");
        assertEquals(userRepository.AddResult.SAVED, repo.add(u1));
        assertEquals(userRepository.AddResult.SAVED, repo.add(u2));

        String withBlank = Files.readString(file) + "\n   \n";
        Files.writeString(file, withBlank);

        assertAll(
                () -> assertTrue(repo.findByEmail("ali@example.com").isPresent()),
                () -> assertEquals(userRepository.AddResult.DUPLICATE_EMAIL, repo.add(u1)),
                () -> assertEquals(userRepository.AddResult.ADMIN_ALREADY_EXISTS,
                        repo.add(new User("Admin2", "admin2@example.com", Role.ADMIN, "hash3")))
        );
    }
}