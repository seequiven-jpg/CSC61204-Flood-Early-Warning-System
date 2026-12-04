package com.group.floodwarning.view;

import com.group.floodwarning.evacuation.EvacuationController;
import com.group.floodwarning.notification.controller.NotificationController;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javax.swing.SwingUtilities;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/** Keeps JavaFX work on its application thread and Swing navigation on the EDT. */
final class FxModulePanel extends JFXPanel {
    private final Map<String, Parent> screens = new HashMap<>();
    private final Runnable water;
    private final Runnable evacuation;
    private final Runnable notification;
    private final Runnable logout;
    private NotificationController notificationController;
    private volatile boolean closed;

    FxModulePanel(Runnable water, Runnable evacuation, Runnable notification, Runnable logout) {
        this.water = water;
        this.evacuation = evacuation;
        this.notification = notification;
        this.logout = logout;
        Platform.setImplicitExit(false);
    }

    void showPage(String page) {
        Platform.runLater(() -> {
            if (closed) {
                return;
            }
            try {
                Parent root = screens.get(page);
                if (root == null) {
                    root = loadPage(page);
                    screens.put(page, root);
                }
                if (getScene() == null) {
                    setScene(new Scene(root));
                } else {
                    getScene().setRoot(root);
                }
            } catch (IOException | RuntimeException failure) {
                setScene(new Scene(new StackPane(new Label(
                        "Could not open this page. Please select it again to retry."))));
                failure.printStackTrace();
            }
        });
    }

    private Parent loadPage(String page) throws IOException {
        String resource = page.equals("evacuation") ? "/showevaccenter.fxml" : "/notification.fxml";
        FXMLLoader loader = new FXMLLoader(getClass().getResource(resource));
        Parent root = loader.load();
        if (loader.getController() instanceof EvacuationController controller) {
            controller.setNavigation(() -> onSwing(notification), () -> onSwing(water), () -> onSwing(logout));
        } else if (loader.getController() instanceof NotificationController controller) {
            notificationController = controller;
            controller.setEvacuationNavigation(() -> onSwing(evacuation));
        }
        return root;
    }

    void close() {
        closed = true;
        Platform.runLater(() -> {
            if (notificationController != null) {
                notificationController.dispose();
            }
            setScene(null);
            screens.clear();
        });
    }

    private static void onSwing(Runnable action) {
        SwingUtilities.invokeLater(action);
    }
}
