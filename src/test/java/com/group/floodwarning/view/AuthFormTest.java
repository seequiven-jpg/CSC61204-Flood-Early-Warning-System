package com.group.floodwarning.view;

import com.group.floodwarning.controller.authController;
import com.group.floodwarning.model.User.Role;
import com.group.floodwarning.repository.userRepository;
import com.group.floodwarning.service.authService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.Icon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.group.floodwarning.testsupport.SwingTestSupport.await;
import static com.group.floodwarning.testsupport.SwingTestSupport.click;
import static com.group.floodwarning.testsupport.SwingTestSupport.closeAllFrames;
import static com.group.floodwarning.testsupport.SwingTestSupport.components;
import static com.group.floodwarning.testsupport.SwingTestSupport.fill;
import static com.group.floodwarning.testsupport.SwingTestSupport.hasLabel;
import static com.group.floodwarning.testsupport.SwingTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

class AuthFormTest {

    private static final String HEADLESS_REASON = "Swing requires a graphical environment.";

    @TempDir
    Path projectDirectory;

    private authController controllerFor(Path usersFile) {
        return new authController(new authService(new userRepository(usersFile)));
    }

    private static boolean hasVisiblePixel(BufferedImage image) {
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                if ((image.getRGB(x, y) >>> 24) != 0) {
                    return true;
                }
            }
        }
        return false;
    }

    @Test
    void floodSymbol_paintedOffscreen_drawsVisiblePixels() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), HEADLESS_REASON);
        authController controller = controllerFor(projectDirectory.resolve("data/users.txt"));
        try {
            loginFrame frame = onEdt(() -> new loginFrame(controller, Role.RESIDENT, null));
            JLabel logoLabel = onEdt(() -> components(frame, JLabel.class).stream()
                    .filter(label -> "Flood Warning Community Alert logo"
                            .equals(label.getAccessibleContext().getAccessibleName()))
                    .findFirst()
                    .orElseThrow());

            Icon icon = onEdt(logoLabel::getIcon);
            assertNotNull(icon, "Expected logo JLabel to have an Icon.");

            int width = Math.max(1, icon.getIconWidth());
            int height = Math.max(1, icon.getIconHeight());
            BufferedImage canvas = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);

            onEdt(() -> {
                Graphics2D graphics = canvas.createGraphics();
                try {
                    icon.paintIcon(logoLabel, graphics, 0, 0);
                } finally {
                    graphics.dispose();
                }
                return null;
            });

            assertTrue(hasVisiblePixel(canvas));
        } finally {
            closeAllFrames();
        }
    }

    @Test
    void registerForm_corruptUsersFile_showsFriendlyMessageNotStackTrace() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), HEADLESS_REASON);
        Path usersFile = projectDirectory.resolve("data/users.txt");
        Files.createDirectories(usersFile.getParent());
        Files.writeString(usersFile, "corrupt-unparseable-line\n");

        authController controller = controllerFor(usersFile);
        try {
            onEdt(() -> {
                JFrame window = new JFrame("Register");
                window.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
                window.setContentPane(new registerFrame(controller));
                window.pack();
                window.setVisible(true);
                return window;
            });

            onEdt(() -> {
                fill("Aiman", "aiman@example.com", "StrongPass123", "StrongPass123");
                click("Register");
                return null;
            });

            await(() -> hasLabel("Could not read or save account data")
                    && !hasLabel("Exception")
                    && !hasLabel("Invalid account data on line"));
        } catch (IOException e) {
            throw new AssertionError("Failed setting up corrupt users file", e);
        } finally {
            closeAllFrames();
        }
    }
}