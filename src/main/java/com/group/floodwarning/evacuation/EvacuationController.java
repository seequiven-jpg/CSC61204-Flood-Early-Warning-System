package com.group.floodwarning.evacuation;
//class to store all controller function for the Evacuation center module
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;

import java.util.List;

public class EvacuationController {
//initialise all relevant fxml details
    @FXML
    private VBox centreListContainer;
    @FXML
    private ComboBox<String> districtComboBox;
    @FXML private Button button1;
    @FXML private Button button2;
    @FXML private Button button3;

    private final EvacuationService service;

    public EvacuationController() {
        EvacuationRepository repository = new JSONEvacuationRepository();
        service = new EvacuationService(repository);
    }
//controller initialisation
    @FXML
    public void initialize() {
        button1.setDisable(true);
        button2.setDisable(true);
        button3.setDisable(true);
        districtComboBox.getItems().setAll(service.getAvailableDistricts());

        districtComboBox.setOnAction(event -> {
            String selectedDistrict = districtComboBox.getValue();
            if(selectedDistrict != null) {
                displayCenters(selectedDistrict);
            }
        });
    }
    public void setNavigation(Runnable notification, Runnable water, Runnable logout) {
        button1.setDisable(false);
        button2.setDisable(false);
        button3.setDisable(false);
        button1.setOnAction(event -> notification.run());
        button2.setOnAction(event -> water.run());
        button3.setOnAction(event -> logout.run());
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
            Label statusLabel = new Label("Center Status: " + center.getVacancyStatus());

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
