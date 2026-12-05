package com.group.floodwarning.integration;

import com.group.floodwarning.controller.authController;
import com.group.floodwarning.evacuation.EvacuationController;
import com.group.floodwarning.evacuation.EvacuationService;
import com.group.floodwarning.evacuation.JSONEvacuationRepository;
import com.group.floodwarning.model.User.Role;
import com.group.floodwarning.notification.controller.NotificationController;
import com.group.floodwarning.notification.model.FloodReading;
import com.group.floodwarning.notification.model.RiskLevel;
import com.group.floodwarning.notification.observer.ShelterAwareFloodAlertObserver;
import com.group.floodwarning.notification.repository.EvacuationShelterLoader;
import com.group.floodwarning.notification.repository.ShelterRepository;
import com.group.floodwarning.notification.sender.FloodMonitoringService;
import com.group.floodwarning.notification.sender.UiNotificationSender;
import com.group.floodwarning.notification.strategy.BasicRiskAssessmentStrategy;
import com.group.floodwarning.repository.userRepository;
import com.group.floodwarning.service.authService;
import com.group.floodwarning.view.DashboardView;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Frame;
import java.awt.GraphicsEnvironment;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class SystemIntegrationTest {

    @FunctionalInterface
    private interface CheckedSupplier<T> {
        T get() throws Exception;
    }

    @TempDir
    Path tempDir;

    @AfterEach
    void cleanupWindows() throws Exception {
        if (!GraphicsEnvironment.isHeadless()) {
            SwingUtilities.invokeAndWait(() ->
                    Arrays.stream(Frame.getFrames()).forEach(Frame::dispose));
        }
    }

    /** Category 1: GUI action - single-window Swing + JavaFX navigation and logout. */
    @Test
    void guiAction_loginNavigateModulesAndLogoutInSingleWindow() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Swing/JavaFX GUI requires a display.");

        authService service = new authService(new userRepository(tempDir.resolve("users.txt")));
        char[] pass = "ResidentPass123".toCharArray();
        service.registerResident("Farah", "farah@example.com", pass, "ResidentPass123".toCharArray());

        authController controller = new authController(service);
        SwingUtilities.invokeAndWait(controller::showResidentLogin);

        await(() -> hasLabel("Welcome Back"));
        onEdt(() -> {
            List<JTextField> fields = components(visibleFrame(), JTextField.class);
            fields.get(0).setText("farah@example.com");
            fields.get(1).setText("ResidentPass123");
            clickLoginButton();
            return null;
        });

        await(() -> visibleFrame() instanceof JFrame frame
                && frame.getContentPane() instanceof DashboardView
                && hasLabel("Farah (RESIDENT)"));

        onEdt(() -> {
            clickTextButton("Evacuation centers");
            return null;
        });

        awaitFxNode("#districtComboBox");
        onFx(() -> {
            Parent root = currentFxScenePanel().getScene().getRoot();
            @SuppressWarnings("unchecked")
            ComboBox<String> districts = (ComboBox<String>) root.lookup("#districtComboBox");
            assertFalse(districts.getItems().isEmpty());
            districts.getSelectionModel().selectFirst();
            VBox container = (VBox) root.lookup("#centreListContainer");
            assertFalse(container.getChildren().isEmpty());
            ((Button) root.lookup("#button1")).fire();
            return null;
        });

        awaitFxNode("#riverLevelField");
        onEdt(() -> {
            clickTextButton("Log out");
            return null;
        });
        await(() -> hasLabel("Welcome Back"));
    }

    /** Category 2: Successful API call - repository + evacuation service + monitoring alert dispatch. */
    @Test
    void successfulApiCall_loadsDistrictsAndDispatchesAlertForDangerReading() throws Exception {
        EvacuationService service = new EvacuationService(new JSONEvacuationRepository());
        List<String> districts = service.getAvailableDistricts();
        assertFalse(districts.isEmpty());
        String targetDistrict = districts.get(0);

        FloodReading reading = new FloodReading(targetDistrict, 6.2, 150.0, "2026-12-05T00:00:00");
        List<String> dispatchedAlerts = Collections.synchronizedList(new ArrayList<>());

        FloodMonitoringService monitoringService = new FloodMonitoringService(
                () -> List.of(reading),
                new BasicRiskAssessmentStrategy()
        );
        ShelterRepository shelters = new ShelterRepository(
                EvacuationShelterLoader.load(new JSONEvacuationRepository()));
        monitoringService.addObserver(new ShelterAwareFloodAlertObserver(
                List.of("residents@floodwarning.demo"),
                shelters,
                new UiNotificationSender(dispatchedAlerts::add)
        ));

        Map<FloodReading, RiskLevel> results = monitoringService.assessLatestReadings();
        assertEquals(RiskLevel.DANGER, results.get(reading));
        assertFalse(dispatchedAlerts.isEmpty());
    }

    /** Category 3: Failed API response - empty/offline reading source produces no false alerts. */
    @Test
    void failedApiResponse_emptySourceProducesNoAlerts() throws Exception {
        List<String> dispatchedAlerts = Collections.synchronizedList(new ArrayList<>());

        FloodMonitoringService monitoringService = new FloodMonitoringService(
                List::of,
                new BasicRiskAssessmentStrategy()
        );
        ShelterRepository shelters = new ShelterRepository(
                EvacuationShelterLoader.load(new JSONEvacuationRepository()));
        monitoringService.addObserver(new ShelterAwareFloodAlertObserver(
                List.of("residents@floodwarning.demo", "district.office@floodwarning.demo"),
                shelters,
                new UiNotificationSender(dispatchedAlerts::add)
        ));

        Map<FloodReading, RiskLevel> results = monitoringService.assessLatestReadings();
        assertTrue(results.isEmpty());
        assertTrue(dispatchedAlerts.isEmpty());
    }

    /** Category 4: End-to-end logic - auth + repository + evacuation & notification pipeline + FXML. */
    @Test
    void endToEndLogic_authEvacuationAndMonitoringPipelineWorkTogether() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "JavaFX runtime requires a display.");

        initFxRuntime();

        userRepository repo = new userRepository(tempDir.resolve("e2e-users.txt"));
        authService auth = new authService(repo);
        auth.registerResident("Amina", "amina@example.com",
                "Secret123!".toCharArray(), "Secret123!".toCharArray());
        var user = auth.login("amina@example.com", "Secret123!".toCharArray(), Role.RESIDENT);
        assertEquals("Amina", user.name());

        EvacuationService service = new EvacuationService(new JSONEvacuationRepository());
        List<String> districts = service.getAvailableDistricts();
        assertFalse(districts.isEmpty());
        String firstDistrict = districts.get(0);

        AtomicReference<FloodReading> latestReading = new AtomicReference<>();
        List<String> dispatchedAlerts = Collections.synchronizedList(new ArrayList<>());

        FloodMonitoringService monitoringService = new FloodMonitoringService(
                () -> latestReading.get() == null ? List.of() : List.of(latestReading.get()),
                new BasicRiskAssessmentStrategy()
        );
        ShelterRepository shelters = new ShelterRepository(
                EvacuationShelterLoader.load(new JSONEvacuationRepository()));
        monitoringService.addObserver(new ShelterAwareFloodAlertObserver(
                List.of("residents@floodwarning.demo", "district.office@floodwarning.demo"),
                shelters,
                new UiNotificationSender(dispatchedAlerts::add)
        ));

        latestReading.set(new FloodReading(firstDistrict, 6.5, 160.0, "2026-12-04T20:00:00"));
        Map<FloodReading, RiskLevel> results = monitoringService.assessLatestReadings();
        assertEquals(RiskLevel.DANGER, results.get(latestReading.get()));
        assertFalse(dispatchedAlerts.isEmpty());

        onFx(() -> {
            FXMLLoader centerLoader = new FXMLLoader(
                    EvacuationController.class.getResource("/showevaccenter.fxml"));
            assertNotNull(centerLoader.load());
            assertInstanceOf(EvacuationController.class, centerLoader.getController());

            FXMLLoader notifLoader = new FXMLLoader(
                    NotificationController.class.getResource("/notification.fxml"));
            assertNotNull(notifLoader.load());
            assertInstanceOf(NotificationController.class, notifLoader.getController());
            return null;
        });
    }

    /** Category 5: Edge case - invalid/NaN/negative inputs rejected without emitting false alerts. */
    @Test
    void edgeCase_invalidInputsShowValidationErrorWithoutSendingAlerts() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "JavaFX panel requires a display.");

        authService service = new authService(new userRepository(tempDir.resolve("edge-users.txt")));
        char[] pass = "ResidentPass123".toCharArray();
        service.registerResident("Zaki", "zaki@example.com", pass, "ResidentPass123".toCharArray());

        authController controller = new authController(service);
        SwingUtilities.invokeAndWait(controller::showResidentLogin);
        await(() -> hasLabel("Welcome Back"));

        onEdt(() -> {
            List<JTextField> fields = components(visibleFrame(), JTextField.class);
            fields.get(0).setText("zaki@example.com");
            fields.get(1).setText("ResidentPass123");
            clickLoginButton();
            return null;
        });
        await(() -> visibleFrame() instanceof JFrame frame
                && frame.getContentPane() instanceof DashboardView);

        onEdt(() -> {
            clickTextButton("Notifications");
            return null;
        });
        awaitFxNode("#riverLevelField");

        onFx(() -> {
            Parent root = currentFxScenePanel().getScene().getRoot();
            @SuppressWarnings("unchecked")
            ComboBox<String> districts = (ComboBox<String>) root.lookup("#districtComboBox");
            districts.getSelectionModel().selectFirst();

            TextField riverField = (TextField) root.lookup("#riverLevelField");
            TextField rainField = (TextField) root.lookup("#rainfallField");
            @SuppressWarnings("unchecked")
            ListView<String> alerts = (ListView<String>) root.lookup("#alertListView");
            int initialAlertCount = alerts.getItems().size();

            riverField.setText("NaN");
            rainField.setText("50");
            fireAssessRiskButton(root);
            assertTrue(((Label) root.lookup("#messageLabel")).getText().contains("finite"));
            assertEquals(initialAlertCount, alerts.getItems().size());

            riverField.setText("-3.0");
            rainField.setText("20");
            fireAssessRiskButton(root);
            assertTrue(((Label) root.lookup("#messageLabel")).getText().contains("non-negative"));
            assertEquals(initialAlertCount, alerts.getItems().size());
            return null;
        });
    }

    private static void initFxRuntime() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.setImplicitExit(false);
        try {
            Platform.startup(latch::countDown);
        } catch (IllegalStateException alreadyStarted) {
            latch.countDown();
        }
        assertTrue(latch.await(10, TimeUnit.SECONDS));
    }

    private static JFXPanel currentFxScenePanel() throws Exception {
        return onEdt(() -> components(visibleFrame(), JFXPanel.class).get(0));
    }

    private static void awaitFxNode(String cssSelector) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (System.nanoTime() < deadline) {
            JFXPanel panel = currentFxScenePanel();
            Boolean found = onFx(() -> panel.getScene() != null
                    && panel.getScene().getRoot() != null
                    && panel.getScene().getRoot().lookup(cssSelector) != null);
            if (Boolean.TRUE.equals(found)) {
                return;
            }
            sleepMillis(30);
        }
        fail("Timed out waiting for JavaFX node: " + cssSelector);
    }

    private static void fireAssessRiskButton(Parent root) {
        root.applyCss();
        Button target = root.lookupAll(".button").stream()
                .filter(Button.class::isInstance)
                .map(Button.class::cast)
                .filter(b -> "Assess Risk".equals(b.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("FX button not found: Assess Risk"));
        target.fire();
    }

    private static void clickLoginButton() {
        JButton button = components(visibleFrame(), JButton.class).stream()
                .filter(b -> "Login".equals(b.getAccessibleContext().getAccessibleName()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Accessible button not found: Login"));
        assertTrue(button.isEnabled());
        button.doClick(0);
    }

    private static void clickTextButton(String text) {
        JButton button = components(visibleFrame(), JButton.class).stream()
                .filter(b -> text.equals(b.getText()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Text button not found: " + text));
        assertTrue(button.isEnabled());
        button.doClick(0);
    }

    private static boolean hasLabel(String substring) {
        return components(visibleFrame(), JLabel.class).stream()
                .map(JLabel::getText)
                .anyMatch(t -> t != null && t.contains(substring));
    }

    private static Frame visibleFrame() {
        Frame[] showing = Arrays.stream(Frame.getFrames())
                .filter(Frame::isShowing)
                .toArray(Frame[]::new);
        assertEquals(1, showing.length, "Expected exactly one visible application window");
        return showing[0];
    }

    private static <T extends Component> List<T> components(Component root, Class<T> type) {
        List<T> found = new ArrayList<>();
        if (type.isInstance(root)) {
            found.add(type.cast(root));
        }
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                found.addAll(components(child, type));
            }
        }
        return found;
    }

    private static void await(CheckedSupplier<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            if (Boolean.TRUE.equals(onEdt(condition))) {
                return;
            }
            sleepMillis(25);
        }
        fail("Condition was not met in time.");
    }

    private static void sleepMillis(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while waiting", e);
        }
    }

    private static <T> T onEdt(CheckedSupplier<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(() -> {
            try {
                return action.get();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        SwingUtilities.invokeAndWait(task);
        return task.get(15, TimeUnit.SECONDS);
    }

    private static <T> T onFx(CheckedSupplier<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(() -> {
            try {
                return action.get();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        Platform.runLater(task);
        return task.get(15, TimeUnit.SECONDS);
    }
}