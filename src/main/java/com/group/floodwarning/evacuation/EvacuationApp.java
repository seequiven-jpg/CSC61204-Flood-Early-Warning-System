package com.group.floodwarning.evacuation;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class EvacuationApp extends Application {
//initiliases the fxml and scenebuilder
    @Override
    public void start(Stage stage) throws IOException {

        // Load the FXML file from the resources folder
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/showevaccenter.fxml")
        );

        Parent root = loader.load();

        // Display the JavaFX window
        Scene scene = new Scene(root);

        stage.setTitle("Available Evacuation Centers");
        stage.setScene(scene);
        stage.show();
    }
}

