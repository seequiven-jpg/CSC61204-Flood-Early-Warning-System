package com.group.floodwarning.notification.controller;

import com.group.floodwarning.evacuation.EvacuationRepository;
import com.group.floodwarning.evacuation.JSONEvacuationRepository;
import com.group.floodwarning.notification.model.FloodReading;
import com.group.floodwarning.notification.model.RiskLevel;
import com.group.floodwarning.notification.observer.ShelterAwareFloodAlertObserver;
import com.group.floodwarning.notification.repository.EvacuationShelterLoader;
import com.group.floodwarning.notification.repository.ShelterRepository;
import com.group.floodwarning.notification.sender.FloodMonitoringService;
import com.group.floodwarning.notification.sender.NotificationSender;
import com.group.floodwarning.notification.sender.UiNotificationSender;
import com.group.floodwarning.notification.strategy.BasicRiskAssessmentStrategy;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import javafx.animation.Animation;
import javafx.animation.FadeTransition;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.util.Duration;

/** Controller for the notification screen: reads input, runs the assessment, shows the result. */
public class NotificationController {
    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final Map<RiskLevel, String> RISK_COLOURS = Map.of(
            RiskLevel.NORMAL, "#2E7D32", RiskLevel.ALERT, "#F9A825",
            RiskLevel.WARNING, "#EF6C00", RiskLevel.DANGER, "#C62828");
    private static final String ERROR_COLOUR = "#C62828";
    private static final RiskLevel FLASH_FROM_LEVEL = RiskLevel.WARNING;
    private static final double FLASH_MILLIS = 250;
    private static final int FLASH_CYCLES = 8;
    private static final double FLASH_MIN_OPACITY = 0.1;
    private static final double FULL_OPACITY = 1.0;
    private static final List<String> RESIDENTS = List.of("residents@floodwarning.demo");
    private static final List<String> SHELTER_MANAGERS = List.of("shelter.managers@floodwarning.demo");
    private static final List<String> DISTRICT_OFFICE = List.of("district.office@floodwarning.demo");

    @FXML private ComboBox<String> districtComboBox;
    @FXML private TextField riverLevelField;
    @FXML private TextField rainfallField;
    @FXML private Label riskLabel;
    @FXML private Label messageLabel;
    @FXML private ListView<String> alertListView;

    private FloodReading pendingReading;
    private FloodMonitoringService monitoringService;
    private Animation activeFlash;
    private Runnable evacuationNavigation;

    public void setEvacuationNavigation(Runnable navigation) {
        evacuationNavigation = navigation;
    }

    public void dispose() {
        stopFlash();
    }

    @FXML
    public void initialize() {
        EvacuationRepository repository = new JSONEvacuationRepository();
        districtComboBox.getItems().setAll(repository.getAllDistricts());
        ShelterRepository shelters = new ShelterRepository(EvacuationShelterLoader.load(repository));
        NotificationSender sender = new UiNotificationSender(this::showAlert);
        monitoringService = new FloodMonitoringService(
                () -> List.of(pendingReading), new BasicRiskAssessmentStrategy());
        for (List<String> audience : List.of(RESIDENTS, SHELTER_MANAGERS, DISTRICT_OFFICE)) {
            monitoringService.addObserver(new ShelterAwareFloodAlertObserver(audience, shelters, sender));
        }
    }

    @FXML
    private void onAssessClicked() {
        try {
            pendingReading = readInput();
            int alertsBefore = alertListView.getItems().size();
            RiskLevel level = monitoringService.assessLatestReadings().get(pendingReading);
            showRisk(level, alertsBefore);
        } catch (IllegalArgumentException e) {
            showError(e.getMessage());
        } catch (IOException e) {
            showError("Could not load flood data. Please try again.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            showError("The assessment was interrupted. Please try again.");
        }
    }

    @FXML
    private void openEvacuationCenters() {
        if (evacuationNavigation != null) {
            evacuationNavigation.run();
            return;
        }
        try {
            Parent root = FXMLLoader.load(getClass().getResource("/showevaccenter.fxml"));
            districtComboBox.getScene().setRoot(root);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private FloodReading readInput() {
        String district = districtComboBox.getValue();
        if (district == null) {
            throw new IllegalArgumentException("Please choose a district.");
        }
        double river = parseNumber(riverLevelField.getText(), "River level");
        double rainfall = parseNumber(rainfallField.getText(), "Rainfall");
        return new FloodReading(district, river, rainfall, LocalDateTime.now().toString());
    }

    private double parseNumber(String text, String fieldName) {
        try {
            double value = Double.parseDouble(text.trim());
            if (!Double.isFinite(value) || value < 0) {
                throw new IllegalArgumentException(fieldName + " must be a finite, non-negative number.");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(fieldName + " must be a number, e.g. 4.2");
        }
    }

    private void showRisk(RiskLevel level, int alertsBefore) {
        stopFlash();
        riskLabel.setText("Risk: " + level);
        riskLabel.setTextFill(Color.web(RISK_COLOURS.get(level)));
        boolean alertsSent = alertListView.getItems().size() > alertsBefore;
        messageLabel.setTextFill(Color.BLACK);
        messageLabel.setText(alertsSent
                ? "Alerts sent to residents, shelter managers and the district office."
                : "Risk level unchanged, so no new alert was sent.");
        if (alertsSent && level.compareTo(FLASH_FROM_LEVEL) >= 0) {
            flashRiskLabel();
        }
    }

    private void flashRiskLabel() {
        FadeTransition fade = new FadeTransition(Duration.millis(FLASH_MILLIS), riskLabel);
        fade.setFromValue(FULL_OPACITY);
        fade.setToValue(FLASH_MIN_OPACITY);
        fade.setCycleCount(FLASH_CYCLES);
        fade.setAutoReverse(true);
        fade.setOnFinished(event -> riskLabel.setOpacity(FULL_OPACITY));
        activeFlash = fade;
        fade.play();
    }

    private void stopFlash() {
        if (activeFlash != null) {
            activeFlash.stop();
        }
        riskLabel.setOpacity(FULL_OPACITY);
    }

    private void showError(String text) {
        messageLabel.setTextFill(Color.web(ERROR_COLOUR));
        messageLabel.setText(text);
    }

    private void showAlert(String line) {
        alertListView.getItems().add(0, LocalTime.now().format(CLOCK) + "  " + line);
    }
}
