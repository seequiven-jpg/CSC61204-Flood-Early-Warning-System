package com.group.floodwarning.view;

import com.group.floodwarning.controller.authController;
import com.group.floodwarning.repository.userRepository;
import com.group.floodwarning.service.authService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.Button;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class AuthFlowTest {
    @TempDir Path projectDirectory;

    @Test
    void followsTheResidentAndAdminFormsThroughToTheDashboard() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "Swing requires a graphical environment.");
        authService service = new authService(new userRepository(projectDirectory.resolve("data/users.txt")));
        char[] adminPassword = "fixture-officer".toCharArray();
        service.createFirstAdmin("Officer Demo", "officer@example.com", adminPassword, adminPassword);
        authController controller = new authController(service);

        try {
            SwingUtilities.invokeAndWait(controller::showResidentLogin);
            applicationWindow = onEdt(AuthFlowTest::visibleFrame);
            assertEquals("Login", onEdt(() -> ((JFrame) visibleFrame()).getRootPane().getDefaultButton().getText()));
            onEdt(() -> click("Don't have an account yet? Sign up."));
            onEdt(() -> {
                fill("Aisyah", "aisyah@example.com", "fixture-resident", "fixture-resident");
                return click("Register");
            });
            await(() -> hasLabel("Registration is successful!"));

            onEdt(() -> click("Don't have an account yet? Sign up."));
            onEdt(() -> {
                fill("Aisyah", "AISYAH@example.com", "fixture-resident", "fixture-resident");
                return click("Register");
            });
            await(() -> hasLabel("This email address is already registered"));
            onEdt(() -> click("Back to resident login"));

            onEdt(() -> click("Admin login"));
            assertTrue(onEdt(() -> hasLabel("Admin sign in")));
            assertFalse(onEdt(() -> components(visibleFrame(), JButton.class).stream()
                    .anyMatch(button -> button.getAccessibleContext().getAccessibleName().contains("Sign up"))));
            onEdt(() -> {
                fill("aisyah@example.com", "fixture-resident");
                return click("Sign in as admin");
            });
            await(() -> hasLabel("this account does not have access"));
            onEdt(() -> click("Back to resident login"));

            onEdt(() -> {
                fill("aisyah@example.com", "wrong password");
                return click("Login");
            });
            await(() -> hasLabel("Incorrect email or password"));
            onEdt(() -> {
                fill("aisyah@example.com", "fixture-resident");
                return click("Login");
            });
            await(() -> ((JFrame) visibleFrame()).getContentPane() instanceof DashboardView && hasLabel("Aisyah (RESIDENT)"));
            assertNull(onEdt(() -> ((JFrame) visibleFrame()).getRootPane().getDefaultButton()));

            onEdt(() -> {
                assertEquals(1, components(visibleFrame(), JTable.class).size());
                return click("Evacuation centers");
            });
            awaitFx("districtComboBox");
            onFx(() -> {
                Parent root = fxPanel.getScene().getRoot();
                ComboBox<?> districts = (ComboBox<?>) root.lookup("#districtComboBox");
                assertFalse(districts.getItems().isEmpty());
                districts.getSelectionModel().selectFirst();
                var centers = (javafx.scene.layout.VBox) root.lookup("#centreListContainer");
                assertFalse(centers.getChildren().isEmpty());
                assertTrue(centers.getChildren().get(0) instanceof javafx.scene.layout.VBox);
                ((Button) root.lookup("#button1")).fire();
                return null;
            });
            awaitFx("riverLevelField");
            onFx(() -> {
                Parent root = fxPanel.getScene().getRoot();
                ComboBox<?> districts = (ComboBox<?>) root.lookup("#districtComboBox");
                districts.getSelectionModel().selectFirst();
                ((TextField) root.lookup("#riverLevelField")).setText("NaN");
                ((TextField) root.lookup("#rainfallField")).setText("120");
                fireFxButton(root, "Assess Risk");
                assertTrue(((Label) root.lookup("#messageLabel")).getText().contains("finite"));
                ((TextField) root.lookup("#riverLevelField")).setText("5");
                fireFxButton(root, "Assess Risk");
                assertEquals("Risk: DANGER", ((Label) root.lookup("#riskLabel")).getText());
                assertFalse(((ListView<?>) root.lookup("#alertListView")).getItems().isEmpty());
                fireFxButton(root, "Evac Centers");
                return null;
            });
            awaitFx("centreListContainer");
            onFx(() -> {
                ((Button) fxPanel.getScene().getRoot().lookup("#button2")).fire();
                return null;
            });
            await(() -> components(visibleFrame(), JTable.class).get(0).isShowing());
            onEdt(() -> click("Notifications"));
            awaitFx("riverLevelField");
            onFx(() -> {
                assertFalse(((ListView<?>) fxPanel.getScene().getRoot().lookup("#alertListView"))
                        .getItems().isEmpty());
                return null;
            });
            onEdt(() -> click("Log out"));
            await(() -> hasLabel("Welcome Back"));

            SwingUtilities.invokeAndWait(controller::showResidentLogin);
            onEdt(() -> click("Admin login"));
            onEdt(() -> {
                fill("officer@example.com", "fixture-officer");
                return click("Sign in as admin");
            });
            await(() -> ((JFrame) visibleFrame()).getContentPane() instanceof DashboardView && hasLabel("Officer Demo (ADMIN)"));
            onEdt(() -> click("Evacuation centers"));
            awaitFx("centreListContainer");
            onFx(() -> {
                ((Button) fxPanel.getScene().getRoot().lookup("#button3")).fire();
                return null;
            });
            await(() -> hasLabel("Welcome Back"));
        } finally {
            SwingUtilities.invokeAndWait(() -> Arrays.stream(Frame.getFrames()).forEach(Frame::dispose));
            applicationWindow = null;
        }
    }

    private static JFXPanel fxPanel;

    private static void awaitFx(String id) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (System.nanoTime() < deadline) {
            fxPanel = onEdt(() -> components(visibleFrame(), JFXPanel.class).get(0));
            if (onFx(() -> fxPanel.getScene() != null
                    && fxPanel.getScene().getRoot().lookup("#" + id) != null)) {
                return;
            }
            Thread.sleep(30);
        }
        fail("Expected JavaFX page with " + id);
    }

    private static <T> T onFx(Supplier<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action::get);
        Platform.runLater(task);
        return task.get(15, TimeUnit.SECONDS);
    }

    private static void fireFxButton(Parent root, String text) {
        root.applyCss();
        root.lookupAll(".button").stream().filter(Button.class::isInstance).map(Button.class::cast)
                .filter(button -> text.equals(button.getText())).findFirst().orElseThrow().fire();
    }

    private static void fill(String... values) {
        List<JTextField> fields = components(visibleFrame(), JTextField.class);
        assertEquals(values.length, fields.size());
        for (int i = 0; i < values.length; i++) {
            fields.get(i).setText(values[i]);
        }
    }

    private static JButton click(String label) {
        JButton button = components(visibleFrame(), JButton.class).stream()
                .filter(candidate -> label.equals(candidate.getAccessibleContext().getAccessibleName()))
                .findFirst().orElseThrow(() -> new AssertionError("Button not found: " + label));
        assertTrue(button.isEnabled());
        button.doClick(0);
        return button;
    }

    private static boolean hasLabel(String text) {
        return components(visibleFrame(), JLabel.class).stream()
                .map(JLabel::getText).anyMatch(label -> label != null && label.contains(text));
    }

    private static Frame applicationWindow;

    private static Frame visibleFrame() {
        Frame[] windows = Arrays.stream(Frame.getFrames()).filter(Frame::isShowing).toArray(Frame[]::new);
        assertEquals(1, windows.length, "The app must display exactly one window");
        if (applicationWindow != null) {
            assertSame(applicationWindow, windows[0], "Navigation must reuse the same window");
        }
        return windows[0];
    }

    private static <T extends Component> List<T> components(Component component, Class<T> type) {
        List<T> result = new ArrayList<>();
        if (type.isInstance(component)) {
            result.add(type.cast(component));
        }
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                result.addAll(components(child, type));
            }
        }
        return result;
    }

    private static void await(Supplier<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (System.nanoTime() < deadline) {
            if (onEdt(condition)) {
                return;
            }
            Thread.sleep(30);
        }
        fail("The expected form or feedback did not appear.");
    }

    private static <T> T onEdt(Supplier<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action::get);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }
}
