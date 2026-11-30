package com.group.floodwarning.ShowEvacuationCenters.src.main.java.org.example;

import com.group.floodwarning.evacuation.EvacuationCenter;
import com.group.floodwarning.evacuation.EvacuationRepository;
import com.group.floodwarning.evacuation.EvacuationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvacuationControllerTest {

    private EvacuationService service;

    @BeforeEach
    void setUp() {
        EvacuationCenter center = new EvacuationCenter();
        center.setName("Dewan Orang Ramai");
        center.setCapacity(100);
        center.setOccupied(40);

        Map<String, List<EvacuationCenter>> byDistrict = Map.of(
            "Gombak", List.of(center),
            "Petaling", List.of()
        );
        EvacuationRepository stubRepo = new EvacuationRepository() {
            @Override
            public List<EvacuationCenter> getCentersByDistrict(String district) {
                return byDistrict.getOrDefault(district, List.of());
            }

            @Override
            public List<String> getAllDistricts() {
                return List.of("Gombak", "Petaling");
            }
        };
        service = new EvacuationService(stubRepo);
    }

    @Test
    void constructor_nullService_throwsIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> new EvacuationService(null));
    }

    @Test
    void findCentres_populatedAndEmptyDistricts_behavesAsExpected() {
        List<EvacuationCenter> gombakCenters = service.findCentres("Gombak");
        List<EvacuationCenter> petalingCenters = service.findCentres("Petaling");

        assertAll(
            () -> assertEquals(1, gombakCenters.size()),
            () -> assertEquals("Dewan Orang Ramai", gombakCenters.get(0).getName()),
            () -> assertEquals(60, gombakCenters.get(0).getAvailableSpaces()),
            () -> assertEquals("AVAILABLE", gombakCenters.get(0).getVacancyStatus()),
            () -> assertTrue(petalingCenters.isEmpty())
        );
    }
}