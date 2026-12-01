package com.group.floodwarning.notification.repository;

import static org.junit.jupiter.api.Assertions.*;

import com.group.floodwarning.evacuation.EvacuationCenter;
import com.group.floodwarning.evacuation.EvacuationRepository;
import com.group.floodwarning.notification.model.Shelter;
import java.util.List;
import org.junit.jupiter.api.Test;

class EvacuationShelterLoaderTest {
    private static EvacuationRepository repositoryWith(String name, int capacity, int occupied) {
        EvacuationCenter centre = new EvacuationCenter();
        centre.setName(name);
        centre.setCapacity(capacity);
        centre.setOccupied(occupied);
        return new EvacuationRepository() {
            @Override
            public List<EvacuationCenter> getCentersByDistrict(String district) {
                return List.of(centre);
            }

            @Override
            public List<String> getAllDistricts() {
                return List.of("Klang District");
            }
        };
    }

    @Test
    void load_oneCentre_usesDistrictAsLocationAndCopiesBeds() {
        Shelter shelter = EvacuationShelterLoader.load(repositoryWith("SK Merbau", 300, 220)).get(0);
        assertAll(
                () -> assertEquals("SK Merbau", shelter.name()),
                () -> assertEquals("Klang District", shelter.location()),
                () -> assertEquals(80, shelter.availableBeds()));
    }

    @Test
    void load_centreOverCapacity_throwsIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> EvacuationShelterLoader.load(repositoryWith("Bad", 10, 20)));
    }
}