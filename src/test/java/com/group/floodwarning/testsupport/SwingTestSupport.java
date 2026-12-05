package com.group.floodwarning.testsupport;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.Frame;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.fail;

/** Shared helpers for tests that drive real Swing windows on the event dispatch thread. */
public final class SwingTestSupport {
    private static final long TIMEOUT_NANOS = 5_000_000_000L;
    private static final long POLL_MILLIS = 30;

    private SwingTestSupport() {}

    public static <T> T onEdt(Supplier<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action::get);
        SwingUtilities.invokeAndWait(task);
        return task.get();
    }

    public static void await(Supplier<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TIMEOUT_NANOS;
        while (System.nanoTime() < deadline) {
            if (onEdt(condition)) {
                return;
            }
            Thread.sleep(POLL_MILLIS);
        }
        fail("The expected screen state did not appear in time.");
    }

    public static <T extends Component> List<T> components(Component root, Class<T> type) {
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

    public static Frame visibleFrame() {
        return Arrays.stream(Frame.getFrames()).filter(Frame::isShowing).findFirst().orElseThrow();
    }

    public static void fill(String... values) {
        List<JTextField> fields = components(visibleFrame(), JTextField.class);
        for (int i = 0; i < values.length; i++) {
            fields.get(i).setText(values[i]);
        }
    }

    public static boolean click(String label) {
        JButton button = components(visibleFrame(), JButton.class).stream()
                .filter(candidate -> label.equals(candidate.getAccessibleContext().getAccessibleName()))
                .findFirst().orElseThrow(() -> new AssertionError("Button not found: " + label));
        button.doClick(0);
        return true;
    }

    public static boolean hasLabel(String text) {
        return components(visibleFrame(), JLabel.class).stream()
                .map(JLabel::getText).anyMatch(label -> label != null && label.contains(text));
    }

    public static void closeAllFrames() throws Exception {
        SwingUtilities.invokeAndWait(() -> Arrays.stream(Frame.getFrames()).forEach(Frame::dispose));
    }
}