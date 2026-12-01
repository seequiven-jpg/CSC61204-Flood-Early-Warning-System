package com.group.floodwarning.notification.repository;

import com.group.floodwarning.evacuation.EvacuationCenter;
import com.group.floodwarning.evacuation.EvacuationRepository;
import com.group.floodwarning.notification.model.Shelter;
import java.util.ArrayList;
import java.util.List;

public final class EvacuationShelterLoader {
    private EvacuationShelterLoader() {}


    public static List<Shelter> load(EvacuationRepository repository) {
        List<Shelter> shelters = new ArrayList<>();
        for (String district : repository.getAllDistricts()) {
            for (EvacuationCenter centre : repository.getCentersByDistrict(district)) {
                shelters.add(new Shelter(centre.getName(), district,
                        centre.getCapacity(), centre.getOccupied()));
            }
        }
        return shelters;
    }
}