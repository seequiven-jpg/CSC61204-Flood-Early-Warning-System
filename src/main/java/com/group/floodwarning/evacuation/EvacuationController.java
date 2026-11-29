package com.group.floodwarning.evacuation;
//class to store all controller function for the Evacuation center module
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.List;

public class EvacuationController {
//initialise all relevant fxml details
    @FXML
    private VBox centreListContainer;
    @FXML
    private ComboBox<String> districtComboBox;

    private final EvacuationService service;

    public EvacuationController() {
        EvacuationRepository repository = new JSONEvacuationRepository();
        service = new EvacuationService(repository);
    }
//controller initialisation
    @FXML
    public void initialize() {
        districtComboBox.getItems().setAll(service.getAvailableDistricts());

        districtComboBox.setOnAction(event -> {
            String selectedDistrict = districtComboBox.getValue();
            if(selectedDistrict != null) {
                displayCenters(selectedDistrict);
            }
        });
    }
//displays all information needed by the UI to the user
    private void displayCenters(String district) {
        centreListContainer.getChildren().clear();

        List<EvacuationCenter> centers = service.findCentres(district);
        if(centers.isEmpty()) {
            centreListContainer.getChildren().add(new Label("No evac centers found"));
            return;
        }
        for(EvacuationCenter center: centers) {
            VBox centerVBox = new VBox(8);
            Label nameLabel = new Label(center.getName());
            Label capacityLabel = new Label( "Capacity: "+center.getCapacity());
            Label occupiedLabel = new Label("Occupied: "+center.getOccupied());
            Label vacancyLabel = new Label("Available Spaces: "+ center.getAvailableSpaces());
            Label statusLabel = new Label("Center Status" + center.getVacancyStatus());

            centerVBox.getChildren().addAll(
                    nameLabel,
                    capacityLabel,
                    occupiedLabel,
                    vacancyLabel,
                    statusLabel
            );

            centreListContainer.getChildren().add(centerVBox);
        }
    }
}
