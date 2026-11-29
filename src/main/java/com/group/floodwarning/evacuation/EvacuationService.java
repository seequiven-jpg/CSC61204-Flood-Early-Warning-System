package com.group.floodwarning.evacuation;


import java.util.List;
//gets the information from the filled repository to be used for the UI
public class EvacuationService {
    private final EvacuationRepository repository;
    //checks to see if the repository is empty or not
    public EvacuationService(EvacuationRepository repository) {

        if (repository == null) {
            throw new IllegalArgumentException(
                    "Evacuation repository cannot be null."
            );
        }

        this.repository = repository;
    }

    public List<String> getAvailableDistricts() {

        return repository.getAllDistricts();
    }
//checks to see if the list of evac centers are full or not
    public List<EvacuationCenter> findCentres(String district) {

        if (district == null || district.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "District cannot be empty."
            );
        }

        return repository.getCentersByDistrict(district);
    }
}
