package com.group.floodwarning.notification.repository;

import com.group.floodwarning.evacuation.EvacuationCenter;
import com.group.floodwarning.evacuation.EvacuationRepository;
import com.group.floodwarning.notification.model.Shelter;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EvacuationShelterLoaderExtraTest {

    @Test
    void load_severalDistricts_mapsEveryCentre() {
        EvacuationCenter c1 = new EvacuationCenter();
        c1.setName("Dewan A");
        c1.setCapacity(100);
        c1.setOccupied(25);

        EvacuationCenter c2 = new EvacuationCenter();
        c2.setName("Dewan B");
        c2.setCapacity(80);
        c2.setOccupied(80);

        EvacuationRepository repo = new EvacuationRepository() {
            @Override
            public List<EvacuationCenter> getCentersByDistrict(String district) {
                if ("Gombak".equals(district)) {
                    return List.of(c1, c2);
                }
                return List.of();
            }

            @Override
            public List<String> getAllDistricts() {
                return List.of("Gombak", "EmptyDistrict");
            }
        };

        List<Shelter> loaded = EvacuationShelterLoader.load(repo);

        assertAll(
                () -> assertEquals(2, loaded.size()),
                () -> assertEquals("Dewan A", loaded.get(0).name()),
                () -> assertEquals("Gombak", loaded.get(0).location()),
                () -> assertEquals(75, loaded.get(0).availableBeds()),
                () -> assertEquals(0, loaded.get(1).availableBeds()),
                () -> assertTrue(loaded.stream().noneMatch(s -> "EmptyDistrict".equals(s.location())))
        );
    }
}